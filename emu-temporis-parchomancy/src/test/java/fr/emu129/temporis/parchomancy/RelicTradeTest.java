package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.npc.AnswerAction;

/** EMU129-393 : une relique par gardien, payée une seule fois. */
class RelicTradeTest {

    private static final CharacterId ANNA = new CharacterId(1);
    private static final int PARCHOTON = 20504;

    private final Climber anna = new Climber();
    private final RelicTrade trade = RelicTrade.read();

    private void trade() {
        ((AnswerAction.Custom) trade.trade(anna)).effect().accept(ANNA);
    }

    @Test
    void everyGuardianHasItsRelic() {
        assertThat(trade.relics()).hasSize(46).allSatisfy(relic -> assertThat(relic.monsters()).isNotEmpty());
        assertThat(trade.relics().stream().flatMap(relic -> relic.monsters().stream())).doesNotHaveDuplicates();
        assertThat(trade.itemTexts()).contains("Relique du Bouftou Royal").contains("Relique d'Ilyzaelle");
    }

    @Test
    void theRelicsHeStillWantsAreTakenAndPaid() {
        RelicTrade.Relic known = trade.relics().get(0);
        RelicTrade.Relic wanted = trade.relics().get(6);
        anna.bag.put(known.item(), 1);
        anna.bag.put(wanted.item(), 2);
        anna.completed.add(known.objective());

        trade();

        assertThat(anna.completed).containsExactly(known.objective(), wanted.objective());
        assertThat(anna.bag).containsEntry(known.item(), 1).containsEntry(wanted.item(), 1)
                .containsEntry(PARCHOTON, wanted.tokens()).containsEntry(SeasonItems.TEMPOTON, wanted.tokens());
    }
}
