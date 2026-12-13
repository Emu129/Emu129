package fr.emu129.domain.account;

import java.util.Objects;

/** Compte prêt à être enregistré : tout sauf l'identifiant. */
public record AccountDraft(
        Username username,
        PasswordHash passwordHash,
        String nickname,
        SecretChallenge secretChallenge,
        int gameMasterLevel) {

    public AccountDraft {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(secretChallenge, "secretChallenge");
        if (nickname == null || nickname.isBlank()) {
            throw new IllegalArgumentException("Nickname is required");
        }
    }

    public Account withId(AccountId id) {
        return new Account(id, username, passwordHash, nickname, secretChallenge, gameMasterLevel, false);
    }
}
