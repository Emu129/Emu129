package fr.emu129.network.transport;

import java.nio.charset.StandardCharsets;

import fr.emu129.protocol.outgoing.ServerMessage;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

/** Chaque message envoyé au client se termine par {@code \0}. */
@ChannelHandler.Sharable
final class ServerMessageEncoder extends MessageToByteEncoder<ServerMessage> {

    @Override
    protected void encode(ChannelHandlerContext context, ServerMessage message, ByteBuf output) {
        output.writeCharSequence(message.encode(), StandardCharsets.UTF_8);
        output.writeByte(0);
    }
}
