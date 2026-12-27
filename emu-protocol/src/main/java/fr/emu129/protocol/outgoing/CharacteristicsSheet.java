package fr.emu129.protocol.outgoing;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Fiche de caractéristiques (As). Chaque ligne a une valeur de base et un bonus d'équipement ; les dons et
 * bonus temporaires valent 0 pour l'instant.
 *
 * @param experienceCeiling expérience du niveau suivant, -1 au niveau maximal
 * @param allegiance        son camp, son honneur et ses ailes
 * @param scrolled          part de la base gagnée par parchemin (« Additionnel » du client Retro)
 */
public record CharacteristicsSheet(long experience, long experienceFloor, long experienceCeiling, long kamas,
                                   int characteristicPoints, int spellPoints, int life, int maxLife, int energy,
                                   int maxEnergy, int initiative, int prospection, Map<Line, Integer> base,
                                   Map<Line, Integer> scrolled, Map<Line, Integer> equipment,
                                   AllegianceLine allegiance) {

    public CharacteristicsSheet {
        base = copy(base);
        scrolled = copy(scrolled);
        equipment = copy(equipment);
        Objects.requireNonNull(allegiance, "allegiance");
    }

    /** Neutre. */
    public CharacteristicsSheet(long experience, long experienceFloor, long experienceCeiling, long kamas,
                                int characteristicPoints, int spellPoints, int life, int maxLife, int energy,
                                int maxEnergy, int initiative, int prospection, Map<Line, Integer> base,
                                Map<Line, Integer> scrolled, Map<Line, Integer> equipment) {
        this(experience, experienceFloor, experienceCeiling, kamas, characteristicPoints, spellPoints, life, maxLife,
                energy, maxEnergy, initiative, prospection, base, scrolled, equipment, AllegianceLine.NEUTRAL);
    }

    /** Camp du personnage : « camp~camp affiché,niveau,grade,honneur,déshonneur,ailes déployées ». */
    public record AllegianceLine(int alignment, int level, int grade, int honour, int disgrace, boolean wingsShown) {

        public static final AllegianceLine NEUTRAL = new AllegianceLine(0, 0, 0, 0, 0, false);

        String encode() {
            return alignment + "~" + alignment + ',' + level + ',' + grade + ',' + honour + ',' + disgrace + ','
                    + (wingsShown ? '1' : '0');
        }
    }

    public int base(Line line) {
        return base.getOrDefault(line, 0);
    }

    public int scrolled(Line line) {
        return scrolled.getOrDefault(line, 0);
    }

    public int equipment(Line line) {
        return equipment.getOrDefault(line, 0);
    }

    private static Map<Line, Integer> copy(Map<Line, Integer> values) {
        return values.isEmpty() ? Map.of() : Map.copyOf(new EnumMap<>(values));
    }

    /** Lignes de la fiche, dans l'ordre exact attendu par le client 1.29.1 ; certaines ont un total. */
    public enum Line {
        ACTION_POINTS(true),
        MOVEMENT_POINTS(true),
        STRENGTH(false),
        VITALITY(false),
        WISDOM(false),
        CHANCE(false),
        AGILITY(false),
        INTELLIGENCE(false),
        RANGE(false),
        SUMMONS(false),
        DAMAGE(false),
        PHYSICAL_DAMAGE(false),
        DAMAGE_PERCENT(false),
        HEALS(false),
        TRAP_DAMAGE(false),
        TRAP_DAMAGE_PERCENT(false),
        DAMAGE_REFLECTION(false),
        CRITICAL_HITS(false),
        CRITICAL_FAILURES(false),
        ACTION_POINT_DODGE(true),
        MOVEMENT_POINT_DODGE(true),
        NEUTRAL_RESISTANCE(true),
        NEUTRAL_RESISTANCE_PERCENT(true),
        NEUTRAL_PVP_RESISTANCE(true),
        NEUTRAL_PVP_RESISTANCE_PERCENT(true),
        EARTH_RESISTANCE(true),
        EARTH_RESISTANCE_PERCENT(true),
        EARTH_PVP_RESISTANCE(true),
        EARTH_PVP_RESISTANCE_PERCENT(true),
        WATER_RESISTANCE(true),
        WATER_RESISTANCE_PERCENT(true),
        WATER_PVP_RESISTANCE(true),
        WATER_PVP_RESISTANCE_PERCENT(true),
        AIR_RESISTANCE(true),
        AIR_RESISTANCE_PERCENT(true),
        AIR_PVP_RESISTANCE(true),
        AIR_PVP_RESISTANCE_PERCENT(true),
        FIRE_RESISTANCE(true),
        FIRE_RESISTANCE_PERCENT(true),
        FIRE_PVP_RESISTANCE(true),
        FIRE_PVP_RESISTANCE_PERCENT(true);

        private final boolean withTotal;

        Line(boolean withTotal) {
            this.withTotal = withTotal;
        }

        boolean withTotal() {
            return withTotal;
        }
    }
}
