package fr.emu129.network.transport;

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
    private ChannelMessageSink sink;
    private boolean firstMessage = true;
    private ConnectionSession session;

    SessionChannelHandler(String serverName, TrustedRelays trustedRelays,
                          Function<MessageSink, ConnectionSession> sessionFactory) {
        this.serverName = serverName;
        this.trustedRelays = trustedRelays;
        this.sessionFactory = sessionFactory;
    }

    @Override
    public void channelActive(ChannelHandlerContext context) {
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
        PacketLog.received(serverName, sink.remoteAddress(), message);
        try {
            session.onMessage(message);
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
            session.onDisconnected();
        }
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext context, Object event) {
        if (event instanceof IdleStateEvent) {
            LOGGER.info("[{}] {} idle for too long, closing", serverName, sink.remoteAddress());
            context.close();
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext context, Throwable cause) {
        if (cause instanceof TooLongFrameException) {
            LOGGER.warn("[{}] {} sent an oversized message, closing", serverName, sink.remoteAddress());
        } else {
            LOGGER.warn("[{}] connection error: {}", serverName, cause.toString());
        }
        context.close();
    }
}
