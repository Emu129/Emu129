package fr.emu129.domain.quest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ObjectiveTypeTest {

    @ParameterizedTest
    @EnumSource(ObjectiveType.class)
    void aTypeIsFoundAgainByItsCode(ObjectiveType type) {
        assertThat(ObjectiveType.fromCode(type.code())).contains(type);
    }

    @Test
    void theCodesAreThoseOfTheClient() {
        assertThat(ObjectiveType.TALK_TO_NPC.code()).isEqualTo(1);
        assertThat(ObjectiveType.ELIMINATE.code()).isEqualTo(13);
        assertThat(ObjectiveType.LOSE_FIGHT.code()).isEqualTo(100);
        assertThat(ObjectiveType.fromCode(14)).isEmpty();
    }

    @Test
    void eachFamilyOfObjectivesHasItsTypes() {
        assertThat(Arrays.stream(ObjectiveType.values()).filter(ObjectiveType::asksForItems))
                .containsExactly(ObjectiveType.SHOW_ITEM, ObjectiveType.BRING_ITEM);
        assertThat(Arrays.stream(ObjectiveType.values()).filter(ObjectiveType::asksForDiscovery))
                .containsExactly(ObjectiveType.DISCOVER_MAP, ObjectiveType.DISCOVER_AREA);
        assertThat(Arrays.stream(ObjectiveType.values()).filter(ObjectiveType::asksForVictory))
                .containsExactly(ObjectiveType.DEFEAT_IN_ONE_FIGHT, ObjectiveType.DEFEAT_MONSTER,
                        ObjectiveType.DUEL_PLAYER, ObjectiveType.ELIMINATE);
    }
}
