package fr.emu129.network.transport;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.protocol.outgoing.ServerMessage;

/** Faux canal : garde les messages envoyés en mémoire. */
public final class RecordingSink implements MessageSink {

    private final List<String> sent = new ArrayList<>();
    private boolean closed;

    @Override
    public void send(ServerMessage message) {
        sent.add(message.encode());
    }

    @Override
    public void sendAndClose(ServerMessage message) {
        send(message);
        closed = true;
    }

    @Override
    public void close() {
        closed = true;
    }

    @Override
    public String remoteAddress() {
        return "192.0.2.214:52344";
    }

    public List<String> sent() {
        return List.copyOf(sent);
    }

    public String last() {
        return sent.getLast();
    }

    public boolean isClosed() {
        return closed;
    }
}
