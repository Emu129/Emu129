package fr.emu129.network.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.junit.jupiter.api.Test;

import fr.emu129.protocol.outgoing.LoginResponse;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.TooLongFrameException;
import io.netty.handler.timeout.IdleStateEvent;

/** Le transport TCP sans réseau : découpage des messages, session d'une connexion, réglages du serveur. */
class TransportTest {

    private static final int MAX_LENGTH = 16;

    private static List<String> decoded(EmbeddedChannel channel) {
        List<String> messages = new ArrayList<>();
        for (Object message = channel.readInbound(); message != null; message = channel.readInbound()) {
            messages.add((String) message);
        }
        return messages;
    }

    private static void write(EmbeddedChannel channel, String text) {
        channel.writeInbound(Unpooled.copiedBuffer(text, StandardCharsets.UTF_8));
    }

    /** Session qui note tout ce qui lui arrive. */
    private static final class RecordingSession implements ConnectionSession {
        private final List<String> events = new ArrayList<>();

        @Override
        public void onConnected() {
            events.add("connected");
        }

        @Override
        public void onMessage(String rawMessage) {
            events.add(rawMessage);
            if (rawMessage.equals("boom")) {
                throw new IllegalStateException("boom");
            }
        }

        @Override
        public void onDisconnected() {
            events.add("disconnected");
        }
    }

    @Test
    void theClientEndsEachMessageWithALineFeedAndANullByte() {
        EmbeddedChannel channel = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH));

        write(channel, "1.29.1\n\u0000");

        assertThat(decoded(channel)).containsExactly("1.29.1");
    }

    @Test
    void severalMessagesSentAtOnceAreSplitAndEmptyOnesIgnored() {
        EmbeddedChannel channel = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH));

        write(channel, "compte\n#1mdp\n\u0000\r\n\u0000Af\u0000");

        assertThat(decoded(channel)).containsExactly("compte", "#1mdp", "Af");
    }

    @Test
    void aMessageCutInTwoIsKeptUntilItsEndArrives() {
        EmbeddedChannel channel = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH));

        write(channel, "Bonj");
        assertThat(decoded(channel)).isEmpty();
        write(channel, "our\u0000Ap");
        assertThat(decoded(channel)).containsExactly("Bonjour");
        write(channel, "\n");
        assertThat(decoded(channel)).containsExactly("Ap");
    }

    @Test
    void accentsAreReadAsUtf8() {
        EmbeddedChannel channel = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH));

        write(channel, "BM*|Élu\u0000");

        assertThat(decoded(channel)).containsExactly("BM*|Élu");
    }

    @Test
    void aMessageOfExactlyTheMaximumLengthPassesAndALongerOneIsRefused() {
        EmbeddedChannel exact = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH));
        write(exact, "a".repeat(MAX_LENGTH));
        write(exact, "\u0000");
        assertThat(decoded(exact)).containsExactly("a".repeat(MAX_LENGTH));

        EmbeddedChannel tooLong = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH));
        assertThatThrownBy(() -> write(tooLong, "a".repeat(MAX_LENGTH + 1)))
                .isInstanceOf(TooLongFrameException.class);
        write(tooLong, "ok\u0000");
        assertThat(decoded(tooLong)).as("the oversized bytes are dropped").containsExactly("ok");
    }

    @Test
    void aConnectionGetsItsOwnSessionWhichReceivesEachMessageUntilTheEnd() {
        RecordingSession session = new RecordingSession();
        List<MessageSink> sinks = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH),
                new SessionChannelHandler("game", TrustedRelays.NONE, new SlowMessages(), sink -> {
                    sinks.add(sink);
                    return session;
                }));

        write(channel, "AT1\u0000AV\u0000");
        channel.close();

        assertThat(sinks).hasSize(1);
        assertThat(session.events).containsExactly("connected", "AT1", "AV", "disconnected");
    }

    @Test
    void aMessageThatMakesTheSessionFailDoesNotCloseTheConnection() {
        RecordingSession session = new RecordingSession();
        EmbeddedChannel channel = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH),
                new SessionChannelHandler("game", TrustedRelays.NONE, new SlowMessages(), sink -> session));

        write(channel, "boom\u0000AV\u0000");

        assertThat(session.events).containsExactly("connected", "boom", "AV");
        assertThat(channel.isOpen()).isTrue();
    }

    @Test
    void anIdleConnectionOrAnOversizedMessageClosesTheConnection() {
        RecordingSession idle = new RecordingSession();
        EmbeddedChannel idleChannel = new EmbeddedChannel(
                new SessionChannelHandler("game", TrustedRelays.NONE, new SlowMessages(), sink -> idle));
        idleChannel.pipeline().fireUserEventTriggered("other event");
        assertThat(idleChannel.isOpen()).isTrue();
        idleChannel.pipeline().fireUserEventTriggered(IdleStateEvent.READER_IDLE_STATE_EVENT);
        assertThat(idleChannel.isOpen()).isFalse();
        assertThat(idle.events).containsExactly("connected", "disconnected");

        RecordingSession flooded = new RecordingSession();
        EmbeddedChannel floodedChannel = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH),
                new SessionChannelHandler("game", TrustedRelays.NONE, new SlowMessages(), sink -> flooded));
        write(floodedChannel, "a".repeat(MAX_LENGTH + 1));
        assertThat(floodedChannel.isOpen()).isFalse();
        assertThat(flooded.events).containsExactly("connected", "disconnected");
    }

    @Test
    void theEndOfAnIdentifiedConnectionSaysWhoClosedItAndWhatThePlayerDidLast() {
        assertThat(logsOf("Alice", (channel, sink) -> {
            write(channel, "GA903\u0000");
            channel.close();
        })).contains("[game] Alice disconnected from", "closed by the client or its relay; last message 'GA903'");
        assertThat(logsOf("Alice", (channel, sink) -> sink.close())).contains("closed by the server;");
        assertThat(logsOf("Alice",
                (channel, sink) -> sink.sendAndClose(new LoginResponse.GameServerDown()))).contains("closed by the server;");
        assertThat(logsOf("Alice", (channel, sink) -> channel.pipeline()
                .fireUserEventTriggered(IdleStateEvent.READER_IDLE_STATE_EVENT))).contains("s, idle for too long;");
        assertThat(logsOf("Alice", (channel, sink) -> channel.pipeline()
                .fireExceptionCaught(new IOException("Connection reset")))).contains("Connection reset; last message");
    }

    @Test
    void theEndOfAConnectionNeverShowsATicketNorCountsVisitorsWhoDidNotLogIn() {
        assertThat(logsOf("Alice", (channel, sink) -> {
            write(channel, "ATsecret\u0000");
            channel.close();
        })).contains("Alice disconnected").doesNotContain("secret");
        assertThat(logsOf(null, (channel, sink) -> channel.close())).doesNotContain("disconnected");
    }

    /** Ce que slf4j-simple écrit pendant la vie d'une connexion. */
    private static String logsOf(String player, BiConsumer<EmbeddedChannel, MessageSink> life) {
        PrintStream original = System.err;
        ByteArrayOutputStream logs = new ByteArrayOutputStream();
        System.setErr(new PrintStream(logs, true, StandardCharsets.UTF_8));
        try {
            List<MessageSink> sinks = new ArrayList<>();
            EmbeddedChannel channel = new EmbeddedChannel(new FrameDecoder(MAX_LENGTH),
                    new SessionChannelHandler("game", TrustedRelays.NONE, new SlowMessages(), sink -> {
                        sinks.add(sink);
                        return new ConnectionSession() {
                            @Override
                            public void onConnected() {
                            }

                            @Override
                            public void onMessage(String rawMessage) {
                            }

                            @Override
                            public Optional<String> player() {
                                return Optional.ofNullable(player);
                            }
                        };
                    }));
            life.accept(channel, sinks.getFirst());
            channel.runPendingTasks();
        } finally {
            System.setErr(original);
        }
        return logs.toString(StandardCharsets.UTF_8);
    }

    @Test
    void theServerSettingsRefuseAnImpossiblePortOrMessageLength() {
        Duration idle = Duration.ofMinutes(10);

        assertThat(new TcpServerSettings("login", "0.0.0.0", 0, 1, idle).port()).isZero();
        assertThat(new TcpServerSettings("login", "0.0.0.0", 65_535, 1, idle).port()).isEqualTo(65_535);
        assertThatThrownBy(() -> new TcpServerSettings("login", "0.0.0.0", -1, 1, idle))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TcpServerSettings("login", "0.0.0.0", 65_536, 1, idle))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TcpServerSettings("login", "0.0.0.0", 443, 0, idle))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
