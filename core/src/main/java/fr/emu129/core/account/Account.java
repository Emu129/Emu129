package fr.emu129.core.account;

/**
 * Compte joueur.
 *
 * @param passwordHash empreinte BCrypt du mot de passe, jamais le mot de passe en clair
 * @param gmLevel      niveau d'administration (0 = joueur)
 */
public record Account(
        long id,
        String username,
        String passwordHash,
        String nickname,
        String secretQuestion,
        String secretAnswer,
        int gmLevel,
        boolean banned) {
}
