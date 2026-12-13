package fr.emu129.domain.character;

import java.util.Objects;

/** Règles de création de personnages, fixées par la configuration. */
public record CharacterRules(StartingConditions startingConditions, int maxCharactersPerAccount) {

    /** Au-delà de ce niveau, supprimer un personnage demande la réponse secrète. */
    public static final int SECRET_ANSWER_LEVEL = 20;

    public CharacterRules {
        Objects.requireNonNull(startingConditions, "startingConditions");
        if (maxCharactersPerAccount < 1) {
            throw new IllegalArgumentException("At least one character per account is required");
        }
    }
}
