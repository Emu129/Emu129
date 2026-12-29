package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;

class StatisticTest {

    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    /** Toutes les valeurs diffèrent : une valeur rangée dans la mauvaise case se voit. */
    private static final Fighter FIGHTER = new Fighter(-1, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2,
            10, 40, 50, 6, 3, 100, new Resistances(1, 2, 3, 4, 5, 6, 7),
            new FighterStats(10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 110, 120, 130, 140, 150, 160), Map.of(), true,
            false);

    private static final Map<Statistic, ToIntFunction<Fighter>> READERS = readers();

    private static Map<Statistic, ToIntFunction<Fighter>> readers() {
        Map<Statistic, ToIntFunction<Fighter>> readers = new EnumMap<>(Statistic.class);
        readers.put(Statistic.ACTION_POINTS, Fighter::actionPoints);
        readers.put(Statistic.MOVEMENT_POINTS, Fighter::movementPoints);
        readers.put(Statistic.VITALITY, Fighter::maxLife);
        readers.put(Statistic.RANGE, fighter -> fighter.stats().range());
        readers.put(Statistic.DAMAGE, fighter -> fighter.stats().damage());
        readers.put(Statistic.DAMAGE_PERCENT, fighter -> fighter.stats().damagePercent());
        readers.put(Statistic.HEALS, fighter -> fighter.stats().heals());
        readers.put(Statistic.CRITICAL_HITS, fighter -> fighter.stats().criticalHits());
        readers.put(Statistic.STRENGTH, fighter -> fighter.stats().strength());
        readers.put(Statistic.INTELLIGENCE, fighter -> fighter.stats().intelligence());
        readers.put(Statistic.CHANCE, fighter -> fighter.stats().chance());
        readers.put(Statistic.AGILITY, fighter -> fighter.stats().agility());
        readers.put(Statistic.WISDOM, fighter -> fighter.stats().wisdom());
        readers.put(Statistic.PROSPECTION, fighter -> fighter.stats().prospection());
        readers.put(Statistic.ACTION_POINT_DODGE, fighter -> fighter.resistances().dodgeActionPoints());
        readers.put(Statistic.MOVEMENT_POINT_DODGE, fighter -> fighter.resistances().dodgeMovementPoints());
        readers.put(Statistic.NEUTRAL_RESISTANCE_PERCENT, fighter -> fighter.resistances().neutral());
        readers.put(Statistic.EARTH_RESISTANCE_PERCENT, fighter -> fighter.resistances().earth());
        readers.put(Statistic.FIRE_RESISTANCE_PERCENT, fighter -> fighter.resistances().fire());
        readers.put(Statistic.WATER_RESISTANCE_PERCENT, fighter -> fighter.resistances().water());
        readers.put(Statistic.AIR_RESISTANCE_PERCENT, fighter -> fighter.resistances().air());
        readers.put(Statistic.NEUTRAL_REDUCTION, fighter -> fighter.stats().neutralReduction());
        readers.put(Statistic.EARTH_REDUCTION, fighter -> fighter.stats().earthReduction());
        readers.put(Statistic.FIRE_REDUCTION, fighter -> fighter.stats().fireReduction());
        readers.put(Statistic.WATER_REDUCTION, fighter -> fighter.stats().waterReduction());
        readers.put(Statistic.AIR_REDUCTION, fighter -> fighter.stats().airReduction());
        return readers;
    }

    @ParameterizedTest
    @EnumSource(value = Statistic.class, mode = EnumSource.Mode.EXCLUDE,
            names = {"SUMMONS", "CRITICAL_FAILURES", "PHYSICAL_DAMAGE", "PHYSICAL_REDUCTION", "MAGIC_REDUCTION",
                    "TRAP_DAMAGE_PERCENT"})
    void aBonusChangesItsOwnValueAndNoOther(Statistic statistic) {
        Fighter boosted = statistic.apply(FIGHTER, 7);

        READERS.forEach((read, reader) -> assertThat(reader.applyAsInt(boosted)).as(read.name())
                .isEqualTo(reader.applyAsInt(FIGHTER) + (read == statistic ? 7 : 0)));
        assertThat(statistic.countedFromBuffs()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = Statistic.class, mode = EnumSource.Mode.EXCLUDE,
            names = {"SUMMONS", "CRITICAL_FAILURES", "PHYSICAL_DAMAGE", "PHYSICAL_REDUCTION", "MAGIC_REDUCTION",
                    "TRAP_DAMAGE_PERCENT"})
    void aPenaltyTakesTheValueBack(Statistic statistic) {
        Fighter weakened = statistic.apply(FIGHTER, -3);

        assertThat(READERS.get(statistic).applyAsInt(weakened))
                .isEqualTo(READERS.get(statistic).applyAsInt(FIGHTER) - 3);
        assertThat(statistic.apply(weakened, 3)).isEqualTo(FIGHTER);
    }

    @ParameterizedTest
    @EnumSource(value = Statistic.class,
            names = {"SUMMONS", "CRITICAL_FAILURES", "PHYSICAL_DAMAGE", "PHYSICAL_REDUCTION", "MAGIC_REDUCTION",
                    "TRAP_DAMAGE_PERCENT"})
    void aValueCountedFromTheEffectsLeavesTheFighterUntouched(Statistic statistic) {
        assertThat(statistic.countedFromBuffs()).isTrue();
        assertThat(statistic.apply(FIGHTER, 7)).isEqualTo(FIGHTER);
    }

    @Test
    void vitalityMovesLifeAndMaximumLifeTogether() {
        Fighter boosted = Statistic.VITALITY.apply(FIGHTER, 7);

        assertThat(boosted.life()).isEqualTo(47);
        assertThat(boosted.maxLife()).isEqualTo(57);
    }

    @Test
    void everyStatisticIsCoveredByTheseTests() {
        assertThat(READERS.keySet()).containsExactlyInAnyOrderElementsOf(
                java.util.Arrays.stream(Statistic.values()).filter(statistic -> !statistic.countedFromBuffs())
                        .toList());
    }
}
