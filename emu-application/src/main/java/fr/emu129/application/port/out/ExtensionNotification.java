package fr.emu129.application.port.out;

import java.util.Objects;

/** Un message d'un module de gameplay, que le serveur transmet au client sans le connaître. */
public record ExtensionNotification(String packet) implements GameNotification {

    public ExtensionNotification {
        Objects.requireNonNull(packet, "packet");
        if (packet.isBlank() || packet.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Not a single packet: " + packet);
        }
    }
}
