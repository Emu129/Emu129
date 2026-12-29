package fr.emu129.domain.character;

import java.util.Objects;

/** Règles de création et de progression des personnages, fixées par la configuration. */
public record CharacterRules(StartingConditions startingConditions, int maxCharactersPerAccount, LevelGains levelGains) {

    /** Au-delà de ce niveau, supprimer un personnage demande la réponse secrète. */
    public static final int SECRET_ANSWER_LEVEL = 20;

    public CharacterRules {
        Objects.requireNonNull(startingConditions, "startingConditions");
        Objects.requireNonNull(levelGains, "levelGains");
        if (maxCharactersPerAccount < 1) {
            throw new IllegalArgumentException("At least one character per account is required");
        }
    }
}
