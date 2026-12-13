package fr.emu129.server.net;

import java.nio.charset.StandardCharsets;
import java.util.List;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.TooLongFrameException;

/**
 * Découpe le flux du client en messages. Le client 1.29 termine chaque message par {@code \n\0},
 * et envoie parfois plusieurs lignes d'un coup (compte puis mot de passe) : on coupe donc sur
 * {@code \0}, {@code \n} et {@code \r}, et on ignore les messages vides (keep-alive).
 */
public class FrameDecoder extends ByteToMessageDecoder {

    private final int maxLength;

    public FrameDecoder(int maxLength) {
        this.maxLength = maxLength;
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        while (true) {
            int end = -1;
            for (int i = in.readerIndex(); i < in.writerIndex(); i++) {
                byte b = in.getByte(i);
                if (b == 0 || b == '\n' || b == '\r') {
                    end = i;
                    break;
                }
            }
            if (end < 0) {
                if (in.readableBytes() > maxLength) {
                    in.skipBytes(in.readableBytes());
                    throw new TooLongFrameException("Message de plus de " + maxLength + " octets");
                }
                return;
            }
            int length = end - in.readerIndex();
            String message = in.toString(in.readerIndex(), length, StandardCharsets.UTF_8);
            in.skipBytes(length + 1);
            if (!message.isEmpty()) {
                out.add(message);
            }
        }
    }
}
