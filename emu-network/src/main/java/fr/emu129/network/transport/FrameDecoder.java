package fr.emu129.network.transport;

import java.nio.charset.StandardCharsets;
import java.util.List;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.TooLongFrameException;

/**
 * Découpe le flux du client en messages texte. Le client 1.29 termine chaque message par
 * {@code \n\0} et en envoie parfois plusieurs d'un coup (compte puis mot de passe) :
 * on coupe sur {@code \0}, {@code \n} et {@code \r}, et on ignore les messages vides (keep-alive).
 */
final class FrameDecoder extends ByteToMessageDecoder {

    private final int maxFrameLength;

    FrameDecoder(int maxFrameLength) {
        this.maxFrameLength = maxFrameLength;
    }

    @Override
    protected void decode(ChannelHandlerContext context, ByteBuf input, List<Object> output) {
        int separator;
        while ((separator = indexOfSeparator(input)) >= 0) {
            int length = separator - input.readerIndex();
            String message = input.toString(input.readerIndex(), length, StandardCharsets.UTF_8);
            input.skipBytes(length + 1);
            if (!message.isEmpty()) {
                output.add(message);
            }
        }
        if (input.readableBytes() > maxFrameLength) {
            input.skipBytes(input.readableBytes());
            throw new TooLongFrameException("Frame longer than " + maxFrameLength + " bytes");
        }
    }

    private static int indexOfSeparator(ByteBuf input) {
        for (int i = input.readerIndex(); i < input.writerIndex(); i++) {
            byte current = input.getByte(i);
            if (current == 0 || current == '\n' || current == '\r') {
                return i;
            }
        }
        return -1;
    }
}
