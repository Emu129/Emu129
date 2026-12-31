package fr.emu129.network.transport;

import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.timeout.IdleStateHandler;

/** Serveur TCP générique : découpage des messages, encodage, inactivité, une session par connexion. */
public final class TcpServer {

    private static final Logger LOGGER = LoggerFactory.getLogger(TcpServer.class);
    private static final ServerMessageEncoder ENCODER = new ServerMessageEncoder();

    private final TcpServerSettings settings;
    private final Function<MessageSink, ConnectionSession> sessionFactory;
    private EventLoopGroup acceptorGroup;
    private EventLoopGroup workerGroup;
    private volatile Channel serverChannel;

    public TcpServer(TcpServerSettings settings, Function<MessageSink, ConnectionSession> sessionFactory) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.sessionFactory = Objects.requireNonNull(sessionFactory, "sessionFactory");
    }

    public synchronized void start() {
        if (isRunning()) {
            return;
        }
        acceptorGroup = new MultiThreadIoEventLoopGroup(1, NioIoHandler.newFactory());
        workerGroup = new MultiThreadIoEventLoopGroup(NioIoHandler.newFactory());
        SlowMessages slowMessages = new SlowMessages();
        // Le fil qui accepte les connexions ne traite aucun message : il voit les autres attendre
        acceptorGroup.scheduleAtFixedRate(slowMessages::inspect, 1, 1, TimeUnit.SECONDS);
        ServerBootstrap bootstrap = new ServerBootstrap()
                .group(acceptorGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel channel) {
                        channel.pipeline()
                                .addLast("idle", new IdleStateHandler(settings.idleTimeout().toSeconds(), 0, 0,
                                        TimeUnit.SECONDS))
                                .addLast("frames", new FrameDecoder(settings.maxFrameLength()))
                                .addLast("encoder", ENCODER)
                                .addLast("session", new SessionChannelHandler(settings.name(),
                                        settings.trustedRelays(), slowMessages, sessionFactory));
                    }
                });
        serverChannel = bootstrap.bind(settings.bindAddress(), settings.port()).syncUninterruptibly().channel();
        LOGGER.info("{} server listening on {}:{}", settings.name(), settings.bindAddress(), boundPort());
    }

    public synchronized void stop() {
        if (serverChannel != null) {
            serverChannel.close().syncUninterruptibly();
            serverChannel = null;
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully().syncUninterruptibly();
            acceptorGroup.shutdownGracefully().syncUninterruptibly();
            workerGroup = null;
            acceptorGroup = null;
        }
    }

    public boolean isRunning() {
        return serverChannel != null && serverChannel.isActive();
    }

    /** Port réellement ouvert, utile quand la configuration demande le port 0. */
    public int boundPort() {
        if (serverChannel == null) {
            throw new IllegalStateException(settings.name() + " server is not started");
        }
        return ((InetSocketAddress) serverChannel.localAddress()).getPort();
    }
}
