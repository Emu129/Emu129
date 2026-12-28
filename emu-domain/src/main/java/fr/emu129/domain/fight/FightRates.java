package fr.emu129.domain.fight;

/**
 * Ce que ce serveur multiplie dans le gain des combats contre les monstres (1 : comme en 1.29).
 *
 * @param experience expérience des vainqueurs
 * @param kamas      kamas laissés par les monstres
 * @param drops      chance de chaque objet, sans toucher à la prospection qu'il demande
 */
public record FightRates(double experience, double kamas, double drops) {

    public static final FightRates CLASSIC = new FightRates(1, 1, 1);

    public FightRates {
        if (experience < 0 || kamas < 0 || drops < 0) {
            throw new IllegalArgumentException("A fight rate cannot be negative");
        }
    }
}
