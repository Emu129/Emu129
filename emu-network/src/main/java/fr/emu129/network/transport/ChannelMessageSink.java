package fr.emu129.network.transport;

import java.net.InetAddress;
import java.net.InetSocketAddress;

import fr.emu129.protocol.outgoing.ServerMessage;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;

/** {@link MessageSink} branché sur un canal Netty, qui journalise chaque envoi. */
final class ChannelMessageSink implements MessageSink {

    private final Channel channel;
    private final String serverName;
    /** Lue aussi par les autres joueurs, dans leurs propres fils. */
    private volatile String remoteAddress;
    private volatile boolean closedHere;

    ChannelMessageSink(Channel channel, String serverName) {
        this.channel = channel;
        this.serverName = serverName;
        this.remoteAddress = channel.remoteAddress() instanceof InetSocketAddress address
                ? describe(address.getAddress(), address)
                : String.valueOf(channel.remoteAddress());
    }

    boolean comesFrom(TrustedRelays relays) {
        return channel.remoteAddress() instanceof InetSocketAddress address && relays.contains(address.getAddress());
    }

    /** Le joueur derrière le relais ; le port reste celui du relais, qui distingue deux connexions d'un même foyer. */
    void relayedFor(InetAddress player) {
        if (channel.remoteAddress() instanceof InetSocketAddress relay) {
            remoteAddress = describe(player, relay);
        }
    }

    private static String describe(InetAddress host, InetSocketAddress connection) {
        return host.getHostAddress() + ":" + connection.getPort();
    }

    @Override
    public void send(ServerMessage message) {
        PacketLog.sent(serverName, remoteAddress, message.encode());
        channel.writeAndFlush(message);
    }

    @Override
    public void sendAndClose(ServerMessage message) {
        closedHere = true;
        PacketLog.sent(serverName, remoteAddress, message.encode());
        channel.writeAndFlush(message).addListener(ChannelFutureListener.CLOSE);
    }

    @Override
    public void close() {
        closedHere = true;
        channel.close();
    }

    /** Vrai si c'est la session qui a mis fin à la connexion. */
    boolean closedHere() {
        return closedHere;
    }

    @Override
    public String remoteAddress() {
        return remoteAddress;
    }
}
