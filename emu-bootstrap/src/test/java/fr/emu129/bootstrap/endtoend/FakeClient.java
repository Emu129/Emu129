package fr.emu129.bootstrap.endtoend;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Faux client 1.29 : envoie des lignes terminées par \n\0 et lit des messages terminés par \0. */
final class FakeClient implements AutoCloseable {

    private static final int TIMEOUT_MILLIS = 5000;

    private final Socket socket;
    private final InputStream input;
    private final OutputStream output;

    FakeClient(int port) throws IOException {
        socket = new Socket("127.0.0.1", port);
        socket.setSoTimeout(TIMEOUT_MILLIS);
        input = socket.getInputStream();
        output = socket.getOutputStream();
    }

    void send(String... lines) throws IOException {
        StringBuilder frames = new StringBuilder();
        for (String line : lines) {
            frames.append(line).append('\n').append('\0');
        }
        output.write(frames.toString().getBytes(StandardCharsets.UTF_8));
        output.flush();
    }

    String read() throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int current;
        while ((current = input.read()) != 0) {
            if (current < 0) {
                throw new IOException("Connection closed by the server");
            }
            buffer.write(current);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    boolean isClosedByServer() throws IOException {
        return input.read() < 0;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
