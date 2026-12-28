package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.domain.item.GroundItem;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.Kennel;
import fr.emu129.domain.item.LivingItem;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.outgoing.InGameResponse;
import fr.emu129.protocol.outgoing.ItemView;

/** Les effets particuliers d'un objet, les panoplies et les objets au sol, tels que le client les lit. */
class ItemTranslationTest {

    private static final ItemTemplate WHEAT = new ItemTemplate(289, "Blé", 34, ItemSuperType.RESOURCE, 1, 1, 1,
            List.of());

    private final RecordingSink sink = new RecordingSink();
    private final SessionPlayerConnection connection = new SessionPlayerConnection(sink, () -> { });

    @Test
    void aSoulStoneShowsItsChanceAndItsPowerThenTheSoulsItHolds() {
        ItemEffect capture = new ItemEffect(SoulStone.CAPTURE_EFFECT, 25, 150);

        assertThat(InGameMapper.toEffect(capture)).isEqualTo(ItemView.Effect.raw(SoulStone.CAPTURE_EFFECT,
                SoulStone.chanceOf(capture), 0, SoulStone.powerOf(capture)));
        assertThat(InGameMapper.toEffect(ItemEffect.fixed(SoulStone.SOUL_EFFECT, 31)))
                .isEqualTo(ItemView.Effect.raw(SoulStone.SOUL_EFFECT, 0, 0, 31));
    }

    @Test
    void aDateTravelsAsYearThenMonthAndDayThenHourAndMinute() {
        ZonedDateTime date = ZonedDateTime.of(2026, 3, 9, 14, 5, 0, 0, ZoneId.systemDefault());
        int minutes = (int) (date.toEpochSecond() / 60);

        assertThat(InGameMapper.toEffect(ItemEffect.fixed(LivingItem.LAST_MEAL_EFFECT, minutes)))
                .isEqualTo(ItemView.Effect.raw(LivingItem.LAST_MEAL_EFFECT, 2026, 209, 1405));
        assertThat(InGameMapper.toEffect(ItemEffect.fixed(Kennel.RECEIVED_EFFECT, minutes)))
                .isEqualTo(ItemView.Effect.raw(Kennel.RECEIVED_EFFECT, 2026, 209, 1405));
    }

    @Test
    void theDurabilityShowsWhatIsLeftOverTheMaximum() {
        assertThat(InGameMapper.toEffect(new ItemEffect(BreedingItem.DURABILITY_EFFECT, 12, 40)))
                .isEqualTo(ItemView.Effect.raw(BreedingItem.DURABILITY_EFFECT, 0, 12, 40));
    }

    @Test
    void aSetSendsWhatIsWornAndItsBonus() {
        GameNotification.ItemSetChanged changed = new GameNotification.ItemSetChanged(5, List.of(2411, 2414),
                List.of(new ItemEffect(118, 10, 20), ItemEffect.fixed(125, 30)));
        InGameResponse.ItemSetChanged expected = new InGameResponse.ItemSetChanged(5, List.of(2411, 2414),
                List.of(new ItemView.Effect(118, 10, 20), new ItemView.Effect(125, 30, 30)));

        connection.notify(changed);

        assertThat(InGameMapper.toItemSet(changed)).isEqualTo(expected);
        assertThat(sink.sent()).containsExactly(expected.encode());
    }

    @Test
    void itemsOnTheGroundAreSentByCell() {
        InGameResponse.GroundItemsShown expected = new InGameResponse.GroundItemsShown(List.of(
                new InGameResponse.GroundItemsShown.GroundItemView(210, 289),
                new InGameResponse.GroundItemsShown.GroundItemView(211, 289)));

        connection.notify(new GameNotification.GroundItemsShown(List.of(new GroundItem(210, WHEAT, 3, List.of()),
                new GroundItem(211, WHEAT, 1, List.of()))));

        assertThat(sink.sent()).containsExactly(expected.encode());
    }
}
