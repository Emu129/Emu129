package fr.emu129.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Tous les réglages de l'émulateur, préfixe {@code emu} dans application.yml. */
@ConfigurationProperties(prefix = "emu")
public record EmuProperties(
        @DefaultValue("127.0.0.1") String bindAddress,
        @DefaultValue("127.0.0.1") String publicAddress,
        @DefaultValue("1.29.1") String clientVersion,
        @DefaultValue("31536000000") long subscriptionMillis,
        @DefaultValue Login login,
        @DefaultValue Game game,
        @DefaultValue Start start,
        @DefaultValue DefaultAccount defaultAccount,
        @DefaultValue Lang lang) {

    /** Serveur de connexion. {@code encryptedAddress} : envoyer AXK (IP chiffrée) plutôt que AYK. */
    public record Login(@DefaultValue("450") int port,
                        @DefaultValue("1") int serverId,
                        @DefaultValue("true") boolean encryptedAddress) {
    }

    public record Game(@DefaultValue("5555") int port) {
    }

    public record Start(@DefaultValue("7411") int mapId,
                        @DefaultValue("311") int cellId,
                        @DefaultValue("1") int level,
                        @DefaultValue("0") long kamas,
                        @DefaultValue("5") int maxCharactersPerAccount) {
    }

    /** Compte créé au premier lancement quand la base est vide. */
    public record DefaultAccount(@DefaultValue("admin") String username,
                                 @DefaultValue("admin") String password,
                                 @DefaultValue("Admin") String nickname,
                                 @DefaultValue("Quelle est la réponse ?") String secretQuestion,
                                 @DefaultValue("admin") String secretAnswer,
                                 @DefaultValue("0") int gmLevel) {
    }

    /** Dossier des fichiers de langue servis au client en HTTP (sous /dofus/). */
    public record Lang(@DefaultValue("../lang") String directory) {
    }
}
