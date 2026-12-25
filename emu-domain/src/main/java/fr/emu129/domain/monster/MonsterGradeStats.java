package fr.emu129.domain.monster;

import java.util.List;
import java.util.Objects;

/**
 * Ce que vaut un grade de monstre au combat.
 *
 * @param grade      grade, de 1 au plus fort
 * @param experience expérience que le grade rapporte
 * @param spells     ses sorts, dans l'ordre, avec le niveau auquel il les lance
 */
public record MonsterGradeStats(int monsterId, int grade, int level, int life, int actionPoints, int movementPoints,
                                int initiative, int experience, MonsterCharacteristics characteristics,
                                Resistances resistances, List<MonsterSpell> spells) {

    public MonsterGradeStats {
        Objects.requireNonNull(characteristics, "characteristics");
        Objects.requireNonNull(resistances, "resistances");
        spells = List.copyOf(spells);
        if (grade < 1 || life < 0 || actionPoints < 0 || movementPoints < 0) {
            throw new IllegalArgumentException("Invalid grade " + grade + " of monster " + monsterId);
        }
    }

    /**
     * Caractéristiques d'un grade : les monstres n'ont pas de vitalité, leur vie est donnée telle quelle.
     *
     * @param damage        dommages fixes ajoutés à chaque jet de dégâts
     * @param damagePercent pourcentage de dommages, ajouté à celui de la caractéristique
     * @param heals         soins fixes ajoutés à chaque jet de soin
     */
    public record MonsterCharacteristics(int strength, int wisdom, int intelligence, int chance, int agility,
                                         int damage, int damagePercent, int heals) {

        /** Sans bonus fixe. */
        public MonsterCharacteristics(int strength, int wisdom, int intelligence, int chance, int agility) {
            this(strength, wisdom, intelligence, chance, agility, 0, 0, 0);
        }
    }

    /** Un sort du monstre et le niveau auquel il le lance. */
    public record MonsterSpell(int spellId, int level) {
    }
}
