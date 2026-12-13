package fr.emu129.domain.account;

/** Empreinte d'un mot de passe. Le mot de passe en clair n'est jamais conservé. */
public record PasswordHash(String value) {

    public PasswordHash {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Password hash is required");
        }
    }

    @Override
    public String toString() {
        return "PasswordHash[***]";
    }
}
