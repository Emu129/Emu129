package fr.emu129.domain.character;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.world.MapPosition;

/**
 * Règles de création et de progression des personnages, fixées par la configuration.
 *
 * @param sameStart départ commun à toutes les classes ; vide : chacune à sa statue d'Incarnam
 */
public record CharacterRules(Optional<MapPosition> sameStart, Level startLevel, Kamas startKamas,
                             int maxCharactersPerAccount, LevelGains levelGains) {

    /** Au-delà de ce niveau, supprimer un personnage demande la réponse secrète. */
    public static final int SECRET_ANSWER_LEVEL = 20;

    public CharacterRules {
        Objects.requireNonNull(sameStart, "sameStart");
        Objects.requireNonNull(startLevel, "startLevel");
        Objects.requireNonNull(startKamas, "startKamas");
        Objects.requireNonNull(levelGains, "levelGains");
        if (maxCharactersPerAccount < 1) {
            throw new IllegalArgumentException("At least one character per account is required");
        }
    }
}
