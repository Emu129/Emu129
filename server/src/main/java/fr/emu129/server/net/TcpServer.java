package fr.emu129.server.net;

import java.net.InetSocketAddress;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;

/** Serveur TCP Netty démarré et arrêté avec l'application Spring. */
public abstract class TcpServer implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(TcpServer.class);
    private static final FrameEncoder ENCODER = new FrameEncoder();

    private final String name;
    private final String bindAddress;
    private final int port;
    private EventLoopGroup boss;
    private EventLoopGroup workers;
    private volatile Channel serverChannel;

    protected TcpServer(String name, String bindAddress, int port) {
        this.name = name;
        this.bindAddress = bindAddress;
        this.port = port;
    }

    /** Un nouveau gestionnaire par connexion. */
    protected abstract Supplier<ChannelHandler> connectionHandler();

    @Override
    public void start() {
        boss = new MultiThreadIoEventLoopGroup(1, NioIoHandler.newFactory());
        workers = new MultiThreadIoEventLoopGroup(NioIoHandler.newFactory());
        Supplier<ChannelHandler> handler = connectionHandler();
        try {
            serverChannel = new ServerBootstrap()
                    .group(boss, workers)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline()
                                    .addLast("frames", new FrameDecoder(8192))
                                    .addLast("encoder", ENCODER)
                                    .addLast("handler", handler.get());
                        }
                    })
                    .bind(bindAddress, port).sync().channel();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Démarrage interrompu : " + name, e);
        }
        log.info("Serveur {} à l'écoute sur {}:{}", name, bindAddress, boundPort());
    }

    @Override
    public void stop() {
        if (serverChannel != null) {
            serverChannel.close().syncUninterruptibly();
            serverChannel = null;
        }
        if (workers != null) {
            workers.shutdownGracefully();
            boss.shutdownGracefully();
        }
    }

    @Override
    public boolean isRunning() {
        return serverChannel != null && serverChannel.isActive();
    }

    /** Le port réellement ouvert (utile quand on demande le port 0 dans les tests). */
    public int boundPort() {
        return ((InetSocketAddress) serverChannel.localAddress()).getPort();
    }
}
