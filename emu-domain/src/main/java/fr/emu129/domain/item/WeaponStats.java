package fr.emu129.domain.item;

/**
 * Ce qu'une arme demande et promet en combat, recopié du client 1.29.1.
 *
 * @param actionPoints        PA dépensés par coup
 * @param minRange            portée minimale
 * @param maxRange            portée maximale (non modifiable par les bonus de portée)
 * @param criticalHitRate     1 chance sur n de coup critique ; 0 : jamais
 * @param criticalFailureRate 1 chance sur n d'échec critique ; 0 : jamais
 * @param criticalHitBonus    dommages ajoutés à chaque effet de dégâts ou de soin sur un coup critique
 * @param lineOnly            seulement en ligne droite
 * @param lineOfSight         il faut voir la cible
 */
public record WeaponStats(int actionPoints, int minRange, int maxRange, int criticalHitRate,
                          int criticalFailureRate, int criticalHitBonus, boolean lineOnly, boolean lineOfSight) {

    public WeaponStats {
        if (actionPoints < 0 || minRange < 0 || maxRange < minRange || criticalHitRate < 0
                || criticalFailureRate < 0 || criticalHitBonus < 0) {
            throw new IllegalArgumentException("Invalid weapon stats");
        }
    }
}
