package fr.emu129.application.service.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterCountStore;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryDeletedCharacterStore;
import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.shop.CharacterRestorationUseCase.Restorable;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.application.port.in.shop.ShopReceipt.Outcome;
import fr.emu129.application.port.out.CharacterSlotStore;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.character.CharacterCounts;
import fr.emu129.application.service.character.DeletedCharacters;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;

class CharacterRestorationTest {

    private static final AccountId PLAYER = new AccountId(1);
    private static final AccountId OTHER = new AccountId(2);
    private static final CharacterSlotStore NO_SLOT_BOUGHT = new CharacterSlotStore() {
        @Override
        public int boughtBy(AccountId accountId) {
            return 0;
        }

        @Override
        public void addOne(AccountId accountId) {
            throw new UnsupportedOperationException();
        }
    };

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryCharacterCountStore counts = new InMemoryCharacterCountStore();
    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final TestClock clock = new TestClock();
    private final OgrineTill till = new OgrineTill(ledger, Runnable::run, clock);
    private final DeletedCharacters deleted = new DeletedCharacters(new InMemoryDeletedCharacterStore(characters),
            Runnable::run, clock, Duration.ofDays(30));
    private final CharacterRestoration restoration = selling(500);
    private final PlayerCharacter bob = create("Bob", PLAYER);

    CharacterRestorationTest() {
        ledger.record(PLAYER, new OgrineMovement(Instant.EPOCH, 1200, OgrineReason.WHEEL, ""));
    }

    /** Deux personnages par compte. */
    private CharacterRestoration selling(long price) {
        return new CharacterRestoration(characters, deleted, new CharacterSlots(NO_SLOT_BOUGHT, till, 2, 1000, 5),
                new CharacterCounts(4007, characters, counts), till, price);
    }

    private PlayerCharacter create(String name, AccountId account) {
        return characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(80), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311)));
    }

    private Outcome restore(AccountId account, Optional<String> newName) {
        return restoration.restore(account, bob.id(), newName).outcome();
    }

    @Test
    void aDeletedCharacterComesBackAsItWas() {
        deleted.delete(bob.id());
        assertThat(characters.findByAccount(PLAYER)).isEmpty();
        assertThat(restoration.offerTo(PLAYER).orElseThrow().price()).isEqualTo(500);
        assertThat(restoration.offerTo(PLAYER).orElseThrow().characters())
                .containsExactly(new Restorable(bob, clock.instant().plus(Duration.ofDays(30)), false));

        assertThat(restoration.restore(PLAYER, bob.id(), Optional.empty()))
                .isEqualTo(new ShopReceipt(Outcome.DONE, 700));

        assertThat(characters.findByAccount(PLAYER)).containsExactly(bob);
        assertThat(counts.findByAccount(PLAYER)).isEqualTo(Map.of(4007, 1));
        assertThat(ledger.latest(PLAYER, 1).getFirst().detail()).isEqualTo("Restauration, Bob");
        assertThat(restore(PLAYER, Optional.empty())).as("only once").isEqualTo(Outcome.CHARACTER_NOT_FOUND);
    }

    @Test
    void itTakesAnotherNameWhenItsOwnIsTaken() {
        deleted.delete(bob.id());
        create("Bob", OTHER);

        assertThat(restoration.offerTo(PLAYER).orElseThrow().characters().getFirst().nameTaken()).isTrue();
        assertThat(restore(PLAYER, Optional.empty())).isEqualTo(Outcome.NAME_TAKEN);
        assertThat(restore(PLAYER, Optional.of("x"))).isEqualTo(Outcome.INVALID_NAME);
        assertThat(ledger.balance(PLAYER)).isEqualTo(1200);
        assertThat(restore(PLAYER, Optional.of("carole"))).isEqualTo(Outcome.DONE);

        assertThat(characters.findById(bob.id())).contains(bob.renamed(new CharacterName("Carole")));
        assertThat(ledger.latest(PLAYER, 1).getFirst().detail()).isEqualTo("Restauration, Bob devient Carole");
    }

    @Test
    void afterThirtyDaysItIsGoneForGood() {
        deleted.delete(bob.id());
        clock.advance(Duration.ofDays(30));
        assertThat(restoration.offerTo(PLAYER).orElseThrow().characters()).as("the last moment").hasSize(1);

        clock.advance(Duration.ofSeconds(1));
        assertThat(restoration.offerTo(PLAYER).orElseThrow().characters()).isEmpty();
        assertThat(restore(PLAYER, Optional.empty())).isEqualTo(Outcome.CHARACTER_NOT_FOUND);
    }

    @Test
    void theAccountNeedsAFreeSlotAndEnoughOgrines() {
        deleted.delete(bob.id());
        assertThat(restore(OTHER, Optional.empty())).as("another account").isEqualTo(Outcome.CHARACTER_NOT_FOUND);
        create("Un", PLAYER);
        CharacterDraft second = new CharacterDraft(PLAYER, new CharacterName("Deux"), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311));
        PlayerCharacter full = characters.add(second);
        assertThat(restore(PLAYER, Optional.empty())).isEqualTo(Outcome.ACCOUNT_FULL);

        characters.remove(full.id());
        ledger.record(PLAYER, new OgrineMovement(Instant.EPOCH, -701, OgrineReason.VIP, ""));
        assertThat(restore(PLAYER, Optional.empty())).isEqualTo(Outcome.NOT_ENOUGH_OGRINES);
        assertThat(characters.findById(bob.id())).isEmpty();
    }

    @Test
    void aServerMayNotSellIt() {
        deleted.delete(bob.id());
        assertThat(selling(0).offerTo(PLAYER)).isEmpty();
        assertThat(selling(0).restore(PLAYER, bob.id(), Optional.empty()).outcome()).isEqualTo(Outcome.NOT_FOR_SALE);
    }
}
