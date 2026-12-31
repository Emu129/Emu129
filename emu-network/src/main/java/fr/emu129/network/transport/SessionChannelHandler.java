package fr.emu129.network.transport;

import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.TooLongFrameException;
import io.netty.handler.timeout.IdleStateEvent;

/** Relie un canal Netty à sa {@link ConnectionSession}, et gère les incidents de connexion. */
final class SessionChannelHandler extends SimpleChannelInboundHandler<String> {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionChannelHandler.class);

    private final String serverName;
    private final Function<MessageSink, ConnectionSession> sessionFactory;
    private final TrustedRelays trustedRelays;
    private final SlowMessages slowMessages;
    private ChannelMessageSink sink;
    private boolean firstMessage = true;
    private ConnectionSession session;
    private long connectedAt;
    private long lastMessageAt;
    private String lastMessage = "";
    /** Incident qui a mis fin à la connexion ; vide si l'un des deux bouts l'a fermée normalement. */
    private String incident = "";

    SessionChannelHandler(String serverName, TrustedRelays trustedRelays, SlowMessages slowMessages,
                          Function<MessageSink, ConnectionSession> sessionFactory) {
        this.serverName = serverName;
        this.trustedRelays = trustedRelays;
        this.slowMessages = slowMessages;
        this.sessionFactory = sessionFactory;
    }

    @Override
    public void channelActive(ChannelHandlerContext context) {
        connectedAt = System.nanoTime();
        lastMessageAt = connectedAt;
        sink = new ChannelMessageSink(context.channel(), serverName);
        session = sessionFactory.apply(sink);
        session.onConnected();
    }

    @Override
    protected void channelRead0(ChannelHandlerContext context, String message) {
        boolean mayAnnounce = firstMessage;
        firstMessage = false;
        if (mayAnnounce && RelayAnnouncement.matches(message)) {
            readAnnouncement(message);
            return;
        }
        lastMessageAt = System.nanoTime();
        lastMessage = message;
        PacketLog.received(serverName, sink.remoteAddress(), message);
        try {
            slowMessages.time(serverName, sink.remoteAddress(), message, () -> session.onMessage(message));
        } catch (RuntimeException failure) {
            LOGGER.error("[{}] {} failed to handle '{}'", serverName, sink.remoteAddress(),
                    PacketSecrets.maskReceived(message), failure);
        }
    }

    /** Ignorée si elle ne vient pas d'un de nos relais ; la connexion continue, sous sa propre adresse. */
    private void readAnnouncement(String announcement) {
        if (sink.comesFrom(trustedRelays)) {
            RelayAnnouncement.playerAddress(announcement).ifPresent(sink::relayedFor);
        } else {
            LOGGER.warn("[{}] {} announced a player address but is not a trusted relay, ignored", serverName,
                    sink.remoteAddress());
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext context) {
        if (session != null) {
            // Avant la sortie, qui peut oublier le joueur
            session.player().ifPresent(this::logEnd);
            session.onDisconnected();
        }
    }

    /** Qui a fermé, et ce que le joueur faisait juste avant : sans cette ligne, une déconnexion ne laisse pas de trace. */
    private void logEnd(String player) {
        long now = System.nanoTime();
        LOGGER.info("[{}] {} disconnected from {} after {} s, {}; last message '{}' {} ms before", serverName, player,
                sink.remoteAddress(), TimeUnit.NANOSECONDS.toSeconds(now - connectedAt), endReason(),
                PacketSecrets.maskReceived(lastMessage), TimeUnit.NANOSECONDS.toMillis(now - lastMessageAt));
    }

    private String endReason() {
        if (!incident.isEmpty()) {
            return incident;
        }
        return sink.closedHere() ? "closed by the server" : "closed by the client or its relay";
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext context, Object event) {
        if (event instanceof IdleStateEvent) {
            incident = "idle for too long";
            LOGGER.info("[{}] {} idle for too long, closing", serverName, sink.remoteAddress());
            context.close();
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext context, Throwable cause) {
        incident = "connection error: " + cause;
        if (cause instanceof TooLongFrameException) {
            LOGGER.warn("[{}] {} sent an oversized message, closing", serverName, sink.remoteAddress());
        } else {
            LOGGER.warn("[{}] connection error: {}", serverName, cause.toString());
        }
        context.close();
    }
}
