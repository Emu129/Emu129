package fr.emu129.bootstrap.launcher;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.bootstrap.config.GameAddress;

/**
 * Ce qui distingue le processus d'un serveur de jeu de celui des autres.
 *
 * @param serverId identifiant du serveur déclaré ; vide quand les réglages généraux décrivent le seul serveur
 * @param own      réglages que l'utilisateur n'a pas à donner
 */
record GameProcess(String serverId, List<String> own) {

    /** À côté du serveur de connexion : rien ne sort du conteneur. */
    static GameProcess beside(String serverId, GameAddress address) {
        return new GameProcess(serverId, List.of(
                "--emu.game.link-port=" + address.linkPort(),
                "--emu.game.link-address=" + address.host(),
                "--server.address=" + address.host(),
                "--server.port=" + address.webPort()));
    }

    /** Seul dans son conteneur : le serveur de connexion l'atteint par le réseau interne de Docker. */
    static GameProcess alone(String serverId) {
        return new GameProcess(serverId, List.of("--emu.game.link-address=0.0.0.0"));
    }

    String name() {
        return serverId.isEmpty() ? "game" : "game-" + serverId;
    }

    List<String> settings() {
        List<String> settings = new ArrayList<>(own);
        if (!serverId.isEmpty()) {
            settings.add("--emu.server-id=" + serverId);
        }
        return settings;
    }

    /** Deux processus ne peuvent pas faire tourner le même journal des paquets. */
    Map<String, String> environment(Map<String, String> shared) {
        Map<String, String> environment = new HashMap<>(shared);
        if (!serverId.isEmpty()) {
            environment.put("EMU_PACKETS_LOG", "packets-" + serverId);
        }
        return environment;
    }
}
