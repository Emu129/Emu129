package fr.emu129.domain.monster;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.monster.MonsterGradeStats.MonsterCharacteristics;

/** Les grades des monstres et les archi-monstres d'une zone. */
class MonsterRecordsTest {

    private static final MonsterTemplate TOFU = new MonsterTemplate(98, "Tofu", 1, "-1,-1,-1", List.of(1, 2));
    private static final MonsterTemplate ARCH_TOFU = new MonsterTemplate(2298, "Tofoune", 1, "-1,-1,-1", List.of(2));
    private static final MonsterTemplate OTHER = new MonsterTemplate(31, "Larve", 1, "-1,-1,-1", List.of(2));

    private static MonsterGradeStats grade(int grade, int life, int actionPoints, int movementPoints) {
        return new MonsterGradeStats(98, grade, 1, life, actionPoints, movementPoints, 0, 0,
                new MonsterCharacteristics(1, 2, 3, 4, 5), Resistances.NONE, List.of());
    }

    @Test
    void aGradeStartsAtOneAndHasNoNegativePoint() {
        assertThat(grade(1, 0, 0, 0).grade()).isEqualTo(1);
        assertThatThrownBy(() -> grade(0, 10, 6, 3)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("grade 0").hasMessageContaining("98");
        assertThatThrownBy(() -> grade(1, -1, 6, 3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> grade(1, 10, -1, 3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> grade(1, 10, 6, -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void plainCharacteristicsCarryNoDamageBonus() {
        assertThat(new MonsterCharacteristics(1, 2, 3, 4, 5))
                .isEqualTo(new MonsterCharacteristics(1, 2, 3, 4, 5, 0, 0, 0));
    }

    @Test
    void anArchmonsterReplacesItsBaseOnlyAtALevelItHas() {
        ArchmonsterZone zone = new ArchmonsterZone(7, Map.of(98, List.of(ARCH_TOFU)));

        assertThat(zone.archmonstersOf(new MonsterGroup.Member(TOFU, 2))).containsExactly(ARCH_TOFU);
        assertThat(zone.archmonstersOf(new MonsterGroup.Member(TOFU, 1))).isEmpty();
        assertThat(zone.archmonstersOf(new MonsterGroup.Member(OTHER, 2))).isEmpty();
    }

    @Test
    void aZoneKnowsTheArchmonstersItHolds() {
        ArchmonsterZone zone = new ArchmonsterZone(7, Map.of(98, List.of(ARCH_TOFU)));

        assertThat(zone.holds(2298)).isTrue();
        assertThat(zone.holds(98)).isFalse();
        assertThat(ArchmonsterZone.NONE.holds(2298)).isFalse();
    }
}
