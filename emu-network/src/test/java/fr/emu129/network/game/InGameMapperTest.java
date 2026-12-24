package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.Keyring;
import fr.emu129.domain.item.SpellModifierEffect;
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
}
