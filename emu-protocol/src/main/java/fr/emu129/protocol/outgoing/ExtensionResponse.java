package fr.emu129.protocol.outgoing;

import java.util.Objects;

/** Un message écrit par un module de gameplay, envoyé tel quel. */
public record ExtensionResponse(String packet) implements ServerMessage {

    public ExtensionResponse {
        Objects.requireNonNull(packet, "packet");
    }

    @Override
    public String encode() {
        return packet;
    }
}
