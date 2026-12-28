package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.Keyring;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.SoulVessel;
import fr.emu129.domain.item.SpellModifierEffect;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.protocol.outgoing.ItemView;

class InGameMapperTest {

    @Test
    void keysOfAKeyringTravelAsTheThirdParameter() {
        assertThat(InGameMapper.toEffect(ItemEffect.fixed(Keyring.KEY_EFFECT, 1568)))
                .isEqualTo(ItemView.Effect.raw(814, 0, 0, 1568));
    }

    @Test
    void aSpellBonusOfAClassItemSendsTheSpellThenTheValue() {
        // « +25 aux CC sur le sort 145 » : le sort en premier paramètre, la valeur en troisième
        assertThat(InGameMapper.toEffect(SpellModifierEffect.of(287, 145, 25)))
                .isEqualTo(ItemView.Effect.raw(287, 145, 0, 25));
        assertThat(InGameMapper.toEffect(ItemEffect.fixed(118, 10))).isEqualTo(new ItemView.Effect(118, 10, 10));
    }

    @Test
    void theStateOfAPetIsSentTheWayTheClientReadsIt() {
        assertThat(InGameMapper.toEffect(ItemEffect.fixed(Pets.LIFE_EFFECT, 9)))
                .isEqualTo(ItemView.Effect.raw(800, 9, 0, 9));
        assertThat(InGameMapper.toEffect(ItemEffect.fixed(Pets.CORPULENCE_EFFECT, Pets.Corpulence.FAT.ordinal())))
                .isEqualTo(ItemView.Effect.raw(806, 7, 7, 7));
        assertThat(InGameMapper.toEffect(ItemEffect.fixed(Pets.CORPULENCE_EFFECT, Pets.Corpulence.LEAN.ordinal())))
                .isEqualTo(ItemView.Effect.raw(806, 7, 0, 7));
        assertThat(InGameMapper.toEffect(new ItemEffect(Pets.DEVOURED_EFFECT, 101, 152)))
                .isEqualTo(ItemView.Effect.raw(717, 101, 0, 51));
    }

    @Test
    void theEfficiencyAndTheDurabilityOfAnEnclosureObjectAreSentLikeTheRetroDoes() {
        assertThat(InGameMapper.toEffect(ItemEffect.fixed(BreedingItem.EFFICIENCY_EFFECT, 90)))
                .isEqualTo(ItemView.Effect.raw(448, 0, 0, 90));
        assertThat(InGameMapper.toEffect(new ItemEffect(BreedingItem.DURABILITY_EFFECT, 12, 7000)))
                .isEqualTo(ItemView.Effect.raw(812, 0, 12, 7000));
    }

    @Test
    void theChargeOfADofusFragmentIsSentAsAPercentage() {
        assertThat(InGameMapper.toEffect(new ItemEffect(SoulVessel.PROGRESS_EFFECT, 0, 0)))
                .isEqualTo(ItemView.Effect.raw(2146, 0, 0, 0));
        assertThat(InGameMapper.toEffect(new ItemEffect(SoulVessel.PROGRESS_EFFECT, 755, 6000)))
                .isEqualTo(ItemView.Effect.raw(2146, 0, 12, 5));
        assertThat(InGameMapper.toEffect(new ItemEffect(SoulVessel.PROGRESS_EFFECT, 6000, 6000)))
                .isEqualTo(ItemView.Effect.raw(2146, 0, 100, 0));
    }
}
