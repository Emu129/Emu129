package fr.emu129.bootstrap.endtoend;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;

/** Faux client 1.29 : envoie des lignes terminées par \n\0 et lit des messages terminés par \0. */
final class FakeClient implements AutoCloseable {

    private static final int TIMEOUT_MILLIS = 5000;
    private static final int RECENT_MESSAGES = 20;

    private final Socket socket;
    private final InputStream input;
    private final OutputStream output;
    /** Derniers messages échangés, pour comprendre un message attendu qui n'est pas venu. */
    private final Deque<String> recent = new ArrayDeque<>();

    FakeClient(int port) throws IOException {
        socket = new Socket("127.0.0.1", port);
        socket.setSoTimeout(TIMEOUT_MILLIS);
        input = socket.getInputStream();
        output = socket.getOutputStream();
    }

    void send(String... lines) throws IOException {
        StringBuilder frames = new StringBuilder();
        for (String line : lines) {
            remember("> " + line);
            frames.append(line).append('\n').append('\0');
        }
        output.write(frames.toString().getBytes(StandardCharsets.UTF_8));
        output.flush();
    }

    /** Message suivant. La progression des succès (jO), qui se glisse partout, est passée. */
    String read() throws IOException {
        String message = readNext();
        while (message.startsWith("jO")) {
            message = readNext();
        }
        return message;
    }

    private String readNext() throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int current;
        while ((current = nextByte()) != 0) {
            if (current < 0) {
                throw new IOException("Connection closed by the server");
            }
            buffer.write(current);
        }
        String message = buffer.toString(StandardCharsets.UTF_8);
        remember("< " + message);
        return message;
    }

    private int nextByte() throws IOException {
        try {
            return input.read();
        } catch (SocketTimeoutException silent) {
            SocketTimeoutException explained = new SocketTimeoutException(
                    "The server stayed silent after:\n" + String.join("\n", recent));
            explained.initCause(silent);
            throw explained;
        }
    }

    private void remember(String message) {
        recent.add(message);
        if (recent.size() > RECENT_MESSAGES) {
            recent.removeFirst();
        }
    }

    boolean isClosedByServer() throws IOException {
        return input.read() < 0;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
