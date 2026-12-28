package fr.emu129.application.port.out;

/**
 * Jeton délivré au joueur connecté sur le site, que le client envoie au serveur de connexion à la place du mot de
 * passe. Il fait entrer une fois en jeu, puis ne sert plus qu'à ce client pour se reconnecter. Le préfixe le
 * distingue d'un mot de passe ; il tient dans la clé de connexion (32 caractères), comme un mot de passe.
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
