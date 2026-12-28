package fr.emu129.bootstrap.launcher;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ce qui distingue le processus d'un serveur de jeu de celui des autres.
 *
 * @param serverId identifiant du serveur déclaré ; vide quand les réglages généraux décrivent le seul serveur
 * @param linkPort port local où le serveur de connexion lui parle
 * @param webPort  port local de ses pages du site
 */
record GameProcess(String serverId, int linkPort, int webPort) {

    String name() {
        return serverId.isEmpty() ? "game" : "game-" + serverId;
    }

    List<String> settings() {
        List<String> settings = new ArrayList<>(List.of(
                "--emu.game.link-port=" + linkPort,
                "--server.address=" + InetAddress.getLoopbackAddress().getHostAddress(),
                "--server.port=" + webPort));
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
