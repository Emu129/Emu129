package fr.emu129.domain.account;

import java.util.Objects;

/** Compte joueur. */
public record Account(
        AccountId id,
        Username username,
        PasswordHash passwordHash,
        String nickname,
        SecretChallenge secretChallenge,
        int gameMasterLevel,
        boolean banned) {

    public Account {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(secretChallenge, "secretChallenge");
        if (nickname == null || nickname.isBlank()) {
            throw new IllegalArgumentException("Nickname is required");
        }
        if (gameMasterLevel < 0) {
            throw new IllegalArgumentException("Game master level cannot be negative");
        }
    }

    public boolean isGameMaster() {
        return gameMasterLevel > 0;
    }
}
