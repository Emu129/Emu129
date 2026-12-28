package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.mount.MountBag;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.incoming.GameRequest.MountRequest;

/** Les demandes sur les dragodindes : ce qui part à l'élevage, et ce que le client apprend d'un refus. */
class MountHandlerTest {

    private static final String ACKNOWLEDGED = "BN";

    private final RecordingSink sink = new RecordingSink();
    private final FakeMountUseCase mounts = new FakeMountUseCase();
    private final FakeMountBags bags = new FakeMountBags();
    private final FakeGuildParks parks = new FakeGuildParks();
    private final MountHandler handler = new MountHandler(sink, mounts, bags, parks, new CharacterId(7));

    @Test
    void anAcceptedRequestInAPlaceStaysSilent() {
        handler.handle(new MountRequest.RenameIn(1, 12, "Eclair"));
        handler.handle(new MountRequest.FreeIn(2, 12));
        handler.handle(new MountRequest.FeedIn(3, 12, 44, 5));
        handler.handle(new MountRequest.CastrateIn(0, 12));
        handler.handle(new MountRequest.Castrate());

        assertThat(mounts.calls).containsExactly("rename in STABLE 12 Eclair", "free in PARK 12",
                "feed in EQUIPPED 12 44 x5", "castrate in CERTIFICATE 12", "castrate");
        assertThat(sink.sent()).isEmpty();
    }

    @Test
    void aRefusedRequestFreesTheClient() {
        mounts.accepts = false;

        for (MountRequest refused : List.of(new MountRequest.RenameIn(1, 12, "Eclair"), new MountRequest.FreeIn(2, 12),
                new MountRequest.FeedIn(3, 12, 44, 5), new MountRequest.CastrateIn(0, 12),
                new MountRequest.Castrate())) {
            int before = sink.sent().size();
            handler.handle(refused);
            assertThat(sink.sent().subList(before, sink.sent().size())).as(refused.toString())
                    .containsExactly(ACKNOWLEDGED);
        }
        assertThat(mounts.calls).hasSize(5);
    }

    @Test
    void anUnknownPlaceOrMountIsRefusedWithoutAskingTheBreeding() {
        for (MountRequest refused : List.of(new MountRequest.RenameIn(4, 12, "Eclair"),
                new MountRequest.RenameIn(-1, 12, "Eclair"), new MountRequest.FreeIn(1, 0),
                new MountRequest.FeedIn(1, -3, 44, 5), new MountRequest.CastrateIn(9, 12),
                new MountRequest.Move(1, 9, 12), new MountRequest.Move(9, 1, 12),
                new MountRequest.Move(1, 2, 0))) {
            int before = sink.sent().size();
            handler.handle(refused);
            assertThat(sink.sent().subList(before, sink.sent().size())).as(refused.toString())
                    .containsExactly(ACKNOWLEDGED);
        }
        assertThat(mounts.calls).isEmpty();
    }

    @Test
    void theFirstMountIdIsAccepted() {
        handler.handle(new MountRequest.FreeIn(1, 1));
        handler.handle(new MountRequest.Move(1, 2, 1));

        assertThat(mounts.calls).containsExactly("free in STABLE 1", "STABLE > PARK 1");
        assertThat(sink.sent()).isEmpty();
    }

    @Test
    void aMoveSaysWhenAMountIsAlreadyEquippedOrRefused() {
        mounts.move = MountUseCase.MoveResult.ALREADY_EQUIPPED;
        handler.handle(new MountRequest.Move(1, 3, 12));
        assertThat(sink.sent()).containsExactly("ReE+");

        mounts.move = MountUseCase.MoveResult.REFUSED;
        handler.handle(new MountRequest.Move(1, 3, 12));
        assertThat(sink.sent()).containsExactly("ReE+", ACKNOWLEDGED);
    }

    @Test
    void theEquippedMountIsDrivenDirectly() {
        handler.handle(new MountRequest.Rename("Eclair"));
        handler.handle(new MountRequest.Ride());
        handler.handle(new MountRequest.ExperienceShare(40));
        handler.handle(new MountRequest.Free());
        handler.handle(new MountRequest.LaidObjectRemoval(250));
        handler.handle(new MountRequest.Description(0));
        handler.emote(8);
        handler.leavePark();

        assertThat(mounts.calls).containsExactly("rename Eclair", "ride", "share 40", "free", "remove 250", "call 8",
                "leave");
        assertThat(sink.sent()).as("the fake refuses the ride").containsExactly("ReEr");

        mounts.ride = MountUseCase.RideResult.MOUNTED;
        handler.handle(new MountRequest.Ride());
        assertThat(sink.sent()).hasSize(1);
    }

    @Test
    void theParkOfTheGuildIsBoughtAndPriced() {
        handler.handle(new MountRequest.ParkPurchase(5000));

        assertThat(parks.calls).contains("buy 5000");
    }

    @Test
    void foodOnTheEquippedMountIsAcknowledgedOnlyWhenRefused() {
        handler.feed(new GameRequest.ItemMove(44, 16, 5));
        assertThat(sink.sent()).isEmpty();

        mounts.accepts = false;
        handler.feed(new GameRequest.ItemMove(44, 16, 5));
        assertThat(sink.sent()).containsExactly(ACKNOWLEDGED);
        assertThat(mounts.calls).containsExactly("feed 44 x5", "feed 44 x5");
    }

    @Test
    void theHandlerRelaysWhatTheBreedingAnswers() {
        GameRequest.ItemUse use = new GameRequest.ItemUse(44, OptionalLong.empty(), OptionalInt.of(250), 1);
        assertThat(handler.inPark()).isFalse();
        assertThat(handler.useItem(use)).isFalse();

        mounts.inPark = true;
        mounts.breedingItem = true;
        assertThat(handler.inPark()).isTrue();
        assertThat(handler.useItem(use)).isTrue();
    }

    @Test
    void aClosedParkClosesTheWindow() {
        handler.openPark();

        assertThat(sink.sent()).containsExactly("EV");
    }

    @Test
    void itemsGoToTheBagOnlyWhenItIsOpen() {
        GameRequest.ExchangeItemMove deposit = new GameRequest.ExchangeItemMove(true, 31, 2);
        GameRequest.ExchangeItemMove withdrawal = new GameRequest.ExchangeItemMove(false, 32, 1);
        GameRequest.TransferAll all = new GameRequest.TransferAll(false, Set.of(31L, 32L));
        assertThat(handler.moveItem(deposit)).isFalse();
        assertThat(handler.loadAll(all)).isFalse();
        assertThat(handler.openBag()).isFalse();
        assertThat(bags.calls).isEmpty();

        bags.bag = Optional.of(new MountBag(Inventory.EMPTY, 1000));
        assertThat(handler.moveItem(deposit)).isTrue();
        assertThat(handler.moveItem(withdrawal)).isTrue();
        assertThat(handler.loadAll(all)).isTrue();
        assertThat(handler.openBag()).isTrue();
        assertThat(bags.calls).containsExactly("deposit 31 x2", "withdraw 32 x1", "deposit all [31, 32]");
        assertThat(sink.sent()).hasSize(3);
    }
}
