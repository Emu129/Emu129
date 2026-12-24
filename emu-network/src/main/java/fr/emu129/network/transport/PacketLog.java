package fr.emu129.network.transport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Journal de tous les paquets échangés, sans leurs secrets (logger "packets", écrit dans logs/packets.log). */
final class PacketLog {

    private static final Logger PACKETS = LoggerFactory.getLogger("packets");

    private PacketLog() {
    }

    static void received(String server, String remote, String message) {
        PACKETS.info("[{}] {} << {}", server, remote, PacketSecrets.maskReceived(message));
    }

    static void sent(String server, String remote, String message) {
        PACKETS.info("[{}] {} >> {}", server, remote, PacketSecrets.maskSent(message));
    }
}
