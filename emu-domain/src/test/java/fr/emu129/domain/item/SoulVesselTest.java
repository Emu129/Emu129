package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Stats;
import fr.emu129.domain.item.SoulStone.Soul;

class SoulVesselTest {

    private static final int FRAGMENT = 13081;
    private static final int EMERALD_DOFUS = 737;
    private static final int BOUFTOU = 101;
    private static final int TOFU = 43;
    private static final SoulVessel AERAFAL = new SoulVessel(FRAGMENT, 1000, Set.of(EMERALD_DOFUS), Set.of(BOUFTOU),
            List.of(3998, 3990));

    private static Item dofus(boolean worn) {
        return new Item(new ItemId(2), new ItemTemplate(EMERALD_DOFUS, "Dofus Emeraude", 23, ItemSuperType.DOFUS, 1, 1, 1,
                List.of()), 1, worn ? Optional.of(EquipmentSlot.DOFUS_2) : Optional.empty(), List.of());
    }

    private static Item fragment(boolean worn, int charge) {
        ItemEffect progress = new ItemEffect(SoulVessel.PROGRESS_EFFECT, charge, charge == 0 ? 0 : 1000);
        return new Item(new ItemId(1), new ItemTemplate(FRAGMENT, "Fragment d'Aerafal", 130, ItemSuperType.DOFUS, 1, 1, 1,
                List.of()), 1, worn ? Optional.of(EquipmentSlot.DOFUS_1) : Optional.empty(), List.of(progress));
    }

    private static Optional<ItemEffect> absorbed(Item fragment, Item dofus, Soul... souls) {
        return AERAFAL.absorb(new Inventory(List.of(fragment, dofus)), List.of(souls))
                .map(change -> change.effects().getFirst());
    }

    @Test
    void eachMatchingSoulCountsForItsLevel() {
        assertThat(absorbed(fragment(true, 0), dofus(true), new Soul(BOUFTOU, 30), new Soul(BOUFTOU, 25),
                new Soul(TOFU, 9))).hasValue(new ItemEffect(SoulVessel.PROGRESS_EFFECT, 55, 1000));
        assertThat(absorbed(fragment(true, 100), dofus(true), new Soul(BOUFTOU, 30)))
                .hasValue(new ItemEffect(SoulVessel.PROGRESS_EFFECT, 130, 1000));
    }

    @Test
    void itStopsWhenFull() {
        assertThat(absorbed(fragment(true, 990), dofus(true), new Soul(BOUFTOU, 30)))
                .hasValue(new ItemEffect(SoulVessel.PROGRESS_EFFECT, 1000, 1000));
        assertThat(absorbed(fragment(true, 1000), dofus(true), new Soul(BOUFTOU, 30))).isEmpty();
    }

    @Test
    void theFragmentAndItsDofusMustBothBeWorn() {
        Soul soul = new Soul(BOUFTOU, 30);

        assertThat(absorbed(fragment(false, 0), dofus(true), soul)).isEmpty();
        assertThat(absorbed(fragment(true, 0), dofus(false), soul)).isEmpty();
        assertThat(absorbed(fragment(true, 0), dofus(true), new Soul(TOFU, 9))).as("not its species").isEmpty();
    }

    @Test
    void dialogsSeeFullFragmentsOnly() {
        ItemConditions full = ItemConditions.parse("SF=" + FRAGMENT);

        assertThat(full.isMetBy(subject(fragment(true, 1000)))).isTrue();
        assertThat(full.isMetBy(subject(fragment(false, 1000)))).isTrue();
        assertThat(full.isMetBy(subject(fragment(true, 999)))).isFalse();
        assertThat(full.isMetBy(subject(fragment(true, 0)))).as("a new fragment").isFalse();
    }

    @Test
    void aFragmentCannotBeHandedToAnotherPlayer() {
        assertThat(fragment(false, 0).canLeaveBag()).isFalse();
        assertThat(dofus(false).canLeaveBag()).isTrue();
    }

    private static ConditionSubject subject(Item fragment) {
        return Wearer.atLevel(new Level(60)).with(Stats.NONE, Map.of(FRAGMENT, 1),
                Map.of(), SoulVessel.fullAmong(List.of(fragment)));
    }
}
