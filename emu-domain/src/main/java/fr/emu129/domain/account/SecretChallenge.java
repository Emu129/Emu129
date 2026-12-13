package fr.emu129.domain.account;

import java.util.Locale;

/** Question secrète demandée pour supprimer un personnage de haut niveau. */
public record SecretChallenge(String question, String answer) {

    public SecretChallenge {
        question = question == null ? "" : question.trim();
        answer = answer == null ? "" : answer.trim();
    }

    public boolean isAnsweredBy(String candidate) {
        return candidate != null
                && answer.toLowerCase(Locale.ROOT).equals(candidate.trim().toLowerCase(Locale.ROOT));
    }
}
