package fr.emu129.network.login;

import java.util.Objects;

/**
 * @param publicAddress    adresse IPv4 du serveur de jeu annoncée au client
 * @param encryptedAddress vrai pour annoncer l'adresse chiffrée (AXK), faux pour l'adresse en clair (AYK)
 */
public record LoginSettings(ClientVersionPolicy clientVersions, long subscriptionMillis,
                            String publicAddress, boolean encryptedAddress) {

    public LoginSettings {
        Objects.requireNonNull(clientVersions, "clientVersions");
        Objects.requireNonNull(publicAddress, "publicAddress");
    }
}
