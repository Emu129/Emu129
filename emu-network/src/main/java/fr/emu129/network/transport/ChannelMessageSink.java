package fr.emu129.network.transport;

import java.net.InetSocketAddress;

import fr.emu129.protocol.outgoing.ServerMessage;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;

/** {@link MessageSink} branché sur un canal Netty, qui journalise chaque envoi. */
final class ChannelMessageSink implements MessageSink {

    private final Channel channel;
    private final String serverName;
    private final String remoteAddress;

    ChannelMessageSink(Channel channel, String serverName) {
        this.channel = channel;
        this.serverName = serverName;
        this.remoteAddress = channel.remoteAddress() instanceof InetSocketAddress address
                ? address.getAddress().getHostAddress() + ":" + address.getPort()
                : String.valueOf(channel.remoteAddress());
    }

    @Override
    public void send(ServerMessage message) {
        PacketLog.sent(serverName, remoteAddress, message.encode());
        channel.writeAndFlush(message);
    }

    @Override
    public void sendAndClose(ServerMessage message) {
        PacketLog.sent(serverName, remoteAddress, message.encode());
        channel.writeAndFlush(message).addListener(ChannelFutureListener.CLOSE);
    }

    @Override
    public void close() {
        channel.close();
    }

    @Override
    public String remoteAddress() {
        return remoteAddress;
    }
}
