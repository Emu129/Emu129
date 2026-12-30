package fr.emu129.application.service.admin;

import java.util.Objects;

import fr.emu129.application.port.out.SeasonResetStore;

/**
 * Remise à zéro de ce serveur de jeu, faite à son prochain démarrage.
 *
 * @param supported vrai s'il a un schéma à lui, que l'on peut archiver
 */
public record SeasonResets(int serverId, String serverName, boolean supported, SeasonResetStore store) {

    public SeasonResets {
        Objects.requireNonNull(serverName, "serverName");
        Objects.requireNonNull(store, "store");
    }

    void request() {
        store.request(serverId);
    }

    void cancel() {
        store.cancel(serverId);
    }
}
