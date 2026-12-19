package fr.emu129.application.port.out;

/**
 * Jeton à usage unique, délivré au joueur connecté sur le site, que le client navigateur envoie au serveur de
 * connexion à la place du mot de passe. Le préfixe le distingue d'un mot de passe ; il tient dans la clé de
 * connexion (32 caractères), comme un mot de passe.
 */
public record LoginToken(String value) {

    public static final String PREFIX = "~";

    public LoginToken {
        if (!looksLike(value)) {
            throw new IllegalArgumentException("A login token starts with " + PREFIX);
        }
    }

    /** Vrai si ce texte, reçu à la place d'un mot de passe, a la forme d'un jeton. */
    public static boolean looksLike(String value) {
        return value != null && value.length() > PREFIX.length() && value.startsWith(PREFIX);
    }
}
