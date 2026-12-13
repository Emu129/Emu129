package fr.emu129.server.net;

import java.nio.charset.StandardCharsets;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

/** Chaque message envoyé au client se termine par {@code \0}. */
@ChannelHandler.Sharable
public class FrameEncoder extends MessageToByteEncoder<String> {

    @Override
    protected void encode(ChannelHandlerContext ctx, String msg, ByteBuf out) {
        out.writeCharSequence(msg, StandardCharsets.UTF_8);
        out.writeByte(0);
    }
}
