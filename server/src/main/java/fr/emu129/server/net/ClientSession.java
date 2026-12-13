package fr.emu129.server.net;

import java.net.InetSocketAddress;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;

/** Une connexion client. Tous les envois passent par ici pour être journalisés. */
public class ClientSession {

    /** Journal des paquets : logs/packets.log (voir logback-spring.xml). */
    private static final Logger packets = LoggerFactory.getLogger("packets");

    private final Channel channel;
    private final String server;

    public ClientSession(Channel channel, String server) {
        this.channel = channel;
        this.server = server;
    }

    public void send(String packet) {
        packets.info("[{}] {} >> {}", server, remote(), packet);
        channel.writeAndFlush(packet);
    }

    /** Envoie un dernier paquet puis ferme la connexion. */
    public void sendAndClose(String packet) {
        packets.info("[{}] {} >> {}", server, remote(), packet);
        channel.writeAndFlush(packet).addListener(ChannelFutureListener.CLOSE);
    }

    public void logReceived(String packet) {
        packets.info("[{}] {} << {}", server, remote(), packet);
    }

    public void close() {
        channel.close();
    }

    public String remote() {
        return channel.remoteAddress() instanceof InetSocketAddress a
                ? a.getAddress().getHostAddress() + ":" + a.getPort()
                : String.valueOf(channel.remoteAddress());
    }
}
