package fr.emu129.network.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Un vrai serveur TCP sur un port libre : il écoute, crée une session par connexion, répond, puis s'arrête. */
class TcpServerTest {

    private static final int TIMEOUT_SECONDS = 10;

    private final BlockingQueue<String> events = new LinkedBlockingQueue<>();
    private final TcpServer server = new TcpServer(
            new TcpServerSettings("test", "127.0.0.1", 0, 1024, Duration.ofSeconds(30)), sink -> new ConnectionSession() {
                @Override
                public void onConnected() {
                    events.add("connected");
                    sink.send(text("HC"));
                }

                @Override
                public void onMessage(String rawMessage) {
                    events.add("message " + rawMessage);
                    sink.send(text("echo " + rawMessage));
                }

                @Override
                public void onDisconnected() {
                    events.add("disconnected");
                }
            });

    private final BlockingQueue<MessageSink> sinks = new LinkedBlockingQueue<>();

    /** Un serveur qui note ce que chaque connexion lui envoie, et sous quelle adresse. */
    private TcpServer serverTrusting(TrustedRelays relays) {
        return new TcpServer(new TcpServerSettings("relayed", "127.0.0.1", 0, 1024, Duration.ofSeconds(30), relays),
                sink -> new ConnectionSession() {
                    @Override
                    public void onConnected() {
                        sinks.add(sink);
                    }

                    @Override
                    public void onMessage(String rawMessage) {
                        events.add(rawMessage);
                    }
                });
    }

    /** L'adresse que le serveur retient pour une connexion qui envoie ces lignes, et les messages reçus. */
    private String addressAfter(TrustedRelays relays, String lines, String... expected) throws Exception {
        TcpServer relayed = serverTrusting(relays);
        relayed.start();
        try (Socket client = new Socket("127.0.0.1", relayed.boundPort())) {
            client.getOutputStream().write(lines.getBytes(StandardCharsets.UTF_8));
            for (String message : expected) {
                assertThat(nextEvent()).isEqualTo(message);
            }
            String address = sinks.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS).remoteAddress();
            assertThat(address).endsWith(":" + client.getLocalPort());
            return address.substring(0, address.lastIndexOf(':'));
        } finally {
            relayed.stop();
        }
    }

    @Test
    void aTrustedRelayAnnouncesTheAddressOfThePlayer() throws Exception {
        TrustedRelays relays = TrustedRelays.of(List.of("127.0.0.0/8"));

        assertThat(addressAfter(relays, "PROXY TCP4 192.0.2.214 0.0.0.0 0 450\r\nAV\n\0", "AV"))
                .isEqualTo("192.0.2.214");
        assertThat(addressAfter(relays, "PROXY TCP6 2001:db8::7a :: 0 450\r\nAV\n\0", "AV"))
                .isEqualTo("2001:db8:0:0:0:0:0:7a");
        assertThat(addressAfter(relays, "AV\n\0", "AV")).isEqualTo("127.0.0.1");
    }

    @Test
    void anUnreadableAnnouncementLeavesTheAddressOfTheRelay() throws Exception {
        TrustedRelays relays = TrustedRelays.of(List.of("127.0.0.1"));

        assertThat(addressAfter(relays, "PROXY UNKNOWN\r\nAV\n\0", "AV")).isEqualTo("127.0.0.1");
        assertThat(addressAfter(relays, "PROXY TCP4 localhost\r\nAV\n\0", "AV")).isEqualTo("127.0.0.1");
    }

    @Test
    void theServerSaysWhereAMessageIsStuckBeforeItEnds() throws Exception {
        PrintStream original = System.err;
        ByteArrayOutputStream logs = new ByteArrayOutputStream();
        CountDownLatch end = new CountDownLatch(1);
        TcpServer stuck = new TcpServer(new TcpServerSettings("stuck", "127.0.0.1", 0, 1024, Duration.ofSeconds(30)),
                sink -> new ConnectionSession() {
                    @Override
                    public void onConnected() {
                    }

                    @Override
                    public void onMessage(String rawMessage) {
                        try {
                            end.await();
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                        }
                    }
                });
        System.setErr(new PrintStream(logs, true, StandardCharsets.UTF_8));
        stuck.start();
        try (Socket client = new Socket("127.0.0.1", stuck.boundPort())) {
            client.getOutputStream().write("DR1|2\n\0".getBytes(StandardCharsets.UTF_8));
            for (int i = 0; i < TIMEOUT_SECONDS * 20 && !logs.toString(StandardCharsets.UTF_8).contains("CountDownLatch"); i++) {
                Thread.sleep(50);
            }
            assertThat(logs.toString(StandardCharsets.UTF_8)).contains("is still waiting for 'DR1|2'", "CountDownLatch");
        } finally {
            end.countDown();
            stuck.stop();
            System.setErr(original);
        }
    }

    @Test
    void aPlayerCannotChooseTheirAddress() throws Exception {
        String announcement = "PROXY TCP4 192.0.2.214 0.0.0.0 0 450\r\n";

        assertThat(addressAfter(TrustedRelays.NONE, announcement + "AV\n\0", "AV")).isEqualTo("127.0.0.1");
        assertThat(addressAfter(TrustedRelays.of(List.of("127.0.0.1")), "AV\n\0" + announcement, "AV",
                announcement.trim())).as("only the first line, sent by the relay itself, counts").isEqualTo("127.0.0.1");
    }

    private static ServerMessage text(String value) {
        return new ChatResponse.InfoMessage(value, "");
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private String nextEvent() throws InterruptedException {
        return events.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    /** Lit un message du serveur, terminé par l'octet nul. */
    private static String read(InputStream input) throws IOException {
        StringBuilder message = new StringBuilder();
        for (int read = input.read(); read > 0; read = input.read()) {
            message.append((char) read);
        }
        return message.toString();
    }

    @Test
    void aStoppedServerHasNoPort() {
        assertThat(server.isRunning()).isFalse();
        assertThatThrownBy(server::boundPort).isInstanceOf(IllegalStateException.class)
                .hasMessage("test server is not started");
        server.stop();
        assertThat(server.isRunning()).isFalse();
    }

    @Test
    void eachConnectionGetsASessionThatReadsAndAnswers() throws Exception {
        server.start();
        int port = server.boundPort();
        assertThat(server.isRunning()).isTrue();
        assertThat(port).isPositive();
        server.start();
        assertThat(server.boundPort()).as("starting twice keeps the same socket").isEqualTo(port);

        try (Socket client = new Socket()) {
            client.connect(new InetSocketAddress("127.0.0.1", port), TIMEOUT_SECONDS * 1000);
            client.setSoTimeout(TIMEOUT_SECONDS * 1000);

            assertThat(nextEvent()).isEqualTo("connected");
            assertThat(read(client.getInputStream())).isEqualTo(text("HC").encode());

            client.getOutputStream().write("AV\n\0".getBytes(StandardCharsets.UTF_8));
            client.getOutputStream().flush();

            assertThat(nextEvent()).isEqualTo("message AV");
            assertThat(read(client.getInputStream())).isEqualTo(text("echo AV").encode());
        }
        assertThat(nextEvent()).isEqualTo("disconnected");
    }

    @Test
    void aStoppedServerRefusesConnectionsAndCanStartAgain() throws Exception {
        server.start();
        int port = server.boundPort();

        server.stop();

        assertThat(server.isRunning()).isFalse();
        assertThatThrownBy(() -> {
            try (Socket client = new Socket()) {
                client.connect(new InetSocketAddress("127.0.0.1", port), 2000);
            }
        }).isInstanceOf(IOException.class);

        server.start();
        assertThat(server.isRunning()).isTrue();
        try (Socket client = new Socket()) {
            client.connect(new InetSocketAddress("127.0.0.1", server.boundPort()), TIMEOUT_SECONDS * 1000);
            assertThat(nextEvent()).isEqualTo("connected");
        }
    }
}
