package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.domain.character.BoostCosts;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Level;

class ExtensionRulesTest {

    private final ExtensionRules rules = new ExtensionRules();
    private final BreedRepository breeds = rules.over(breed -> new BreedProgression(List.of(), BoostCosts.of(Map.of(
            Characteristic.STRENGTH, List.of(new BoostCosts.Tier(50, 3, 1), new BoostCosts.Tier(0, 2, 1)))), true));

    @Test
    void withoutAModuleTheRulesAreThoseOfTheGame() {
        assertThat(rules.podsAt(new Level(200))).isZero();
        assertThat(rules.monsterFightTeam()).isEqualTo(Integer.MAX_VALUE);
        assertThat(costOfStrengthAt(60)).isEqualTo(3);
    }

    @Test
    void aCharacteristicKeepsItsFirstPriceWithoutTiers() {
        rules.removeCharacteristicTiers();

        assertThat(costOfStrengthAt(0)).isEqualTo(2);
        assertThat(costOfStrengthAt(300)).isEqualTo(2);
        assertThat(breeds.progressionOf(Breed.IOP).automaticRanks()).isTrue();
    }

    @Test
    void theStrictestTeamWinsAndPodsAddUp() {
        rules.limitMonsterFightTeams(4);
        rules.limitMonsterFightTeams(6);
        rules.addPodsPerLevel(10);
        rules.addPodsPerLevel(5);

        assertThat(rules.monsterFightTeam()).isEqualTo(4);
        assertThat(rules.podsAt(new Level(20))).isEqualTo(300);
        assertThatThrownBy(() -> rules.limitMonsterFightTeams(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> rules.addPodsPerLevel(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aModuleKeepsSomeMapsOfTheDutyFreeOpen() {
        rules.openDutyFreeMap(10114);

        assertThat(rules.opensDutyFreeMap(10114)).isTrue();
        assertThat(rules.opensDutyFreeMap(10117)).isFalse();
    }

    private int costOfStrengthAt(int value) {
        return breeds.progressionOf(Breed.IOP).costs().tierFor(Characteristic.STRENGTH, value).cost();
    }
}
