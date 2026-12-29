package fr.emu129.domain.fight;

import fr.emu129.domain.monster.MonsterGradeStats;

/**
 * Ce qui compte pour lancer un sort et encaisser : caractéristiques, bonus et réductions fixes, équipement
 * compris.
 *
 * @param damage          dommages fixes ajoutés à chaque jet de dégâts
 * @param damagePercent   pourcentage de dommages, ajouté à celui de la caractéristique
 * @param heals           soins fixes ajoutés à chaque jet de soin
 * @param criticalHits    bonus aux coups critiques : réduit le n du « 1 chance sur n »
 * @param range           portée ajoutée aux sorts dont la portée est modifiable
 * @param neutralReduction réduction fixe des dégâts neutres (de même pour les autres éléments)
 * @param wisdom          sagesse : plus d'expérience en fin de combat
 * @param prospection     prospection : plus de kamas et d'objets en fin de combat
 */
public record FighterStats(int strength, int intelligence, int chance, int agility, int damage, int damagePercent,
                           int heals, int criticalHits, int range, int neutralReduction, int earthReduction,
                           int fireReduction, int waterReduction, int airReduction, int wisdom, int prospection) {

    public static final FighterStats NONE = new FighterStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

    /** Les mêmes, avec ces dommages fixes et ce pourcentage de dommages en plus. */
    FighterStats withMoreDamage(int fixed, int percent) {
        return new FighterStats(strength, intelligence, chance, agility, damage + fixed, damagePercent + percent, heals,
                criticalHits, range, neutralReduction, earthReduction, fireReduction, waterReduction, airReduction,
                wisdom, prospection);
    }

    /** Des caractéristiques seules, sans aucun bonus. */
    public static FighterStats ofCharacteristics(int strength, int intelligence, int chance, int agility) {
        return new FighterStats(strength, intelligence, chance, agility, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    /** Un monstre : ses caractéristiques, ses dommages et ses soins fixes. */
    public static FighterStats ofMonster(MonsterGradeStats.MonsterCharacteristics monster) {
        return new FighterStats(monster.strength(), monster.intelligence(), monster.chance(), monster.agility(),
                monster.damage(), monster.damagePercent(), monster.heals(), 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }
}
