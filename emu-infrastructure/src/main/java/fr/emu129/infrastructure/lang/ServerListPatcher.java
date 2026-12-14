package fr.emu129.infrastructure.lang;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Ajoute notre serveur au fichier lang « servers » du client (servers_fr_&lt;version&gt;.swf).
 *
 * <p>Ce fichier est un SWF dont le code ActionScript remplit {@code SR[id] = {n: nom, d: description, …}}.
 * On lui ajoute un bloc de code qui écrit notre entrée après les autres, et on lui donne un numéro de
 * version propre à notre nom pour que le client, qui garde les lang en cache, le recharge.
 */
public final class ServerListPatcher {

    private static final int TAG_SHOW_FRAME = 1;
    private static final int TAG_DO_ACTION = 12;
    private static final int LONG_TAG = 0x3F;
    private static final int SWF_HEADER = 8;
    private static final int RECT_BITS_SHIFT = 3;
    private static final int RECT_FIELDS = 4;
    private static final int RECT_NBITS_SIZE = 5;
    private static final int FRAME_HEADER = 4;
    /** Plage des versions générées : au-dessus de celles d'Ankama, qui restent sous 1000. */
    private static final int VERSION_BASE = 10_000;
    private static final int VERSION_RANGE = 80_000;

    private static final int ACTION_PUSH = 0x96;
    private static final int ACTION_GET_VARIABLE = 0x1C;
    private static final int ACTION_SET_VARIABLE = 0x1D;
    private static final int ACTION_INIT_ARRAY = 0x42;
    private static final int ACTION_INIT_OBJECT = 0x43;
    private static final int ACTION_SET_MEMBER = 0x4F;
    private static final int PUSH_STRING = 0;
    private static final int PUSH_INTEGER = 7;
    private static final int OBJECT_FIELDS = 8;
    /** Date d'ouverture montrée par le client : 1er janvier 2010. */
    private static final String OPENING_DATE = "1262300400000";

    private final ServerIdentity server;

    public ServerListPatcher(ServerIdentity server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    /** Version annoncée au client pour le fichier modifié : change avec le nom et la description. */
    public int version() {
        CRC32 crc = new CRC32();
        crc.update((server.id() + "|" + server.name() + "|" + server.description()).getBytes(StandardCharsets.UTF_8));
        return VERSION_BASE + (int) (crc.getValue() % VERSION_RANGE);
    }

    /** Le SWF d'origine (compressé ou non) avec notre serveur ajouté, non compressé. */
    public byte[] patch(byte[] original) {
        byte[] swf = uncompressed(original);
        int tagsStart = SWF_HEADER + rectLength(swf[SWF_HEADER]) + FRAME_HEADER;
        int insertAt = firstShowFrame(swf, tagsStart);
        byte[] tag = doActionTag(entryCode());
        ByteArrayOutputStream patched = new ByteArrayOutputStream(swf.length + tag.length);
        patched.write(swf, 0, insertAt);
        patched.writeBytes(tag);
        patched.write(swf, insertAt, swf.length - insertAt);
        byte[] result = patched.toByteArray();
        result[0] = 'F';
        ByteBuffer.wrap(result, 4, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(result.length);
        return result;
    }

    /** SR[id] = {n, d, l, p, t, c, date, rlng: []}, comme les entrées d'Ankama, puis VERSION. */
    private byte[] entryCode() {
        ByteArrayOutputStream code = new ByteArrayOutputStream();
        push(code, "SR");
        code.write(ACTION_GET_VARIABLE);
        ByteArrayOutputStream values = new ByteArrayOutputStream();
        integer(values, server.id());
        string(values, "n");
        string(values, server.name());
        string(values, "d");
        string(values, server.description());
        string(values, "l");
        string(values, "fr");
        string(values, "p");
        string(values, "4");
        string(values, "t");
        integer(values, 0);
        string(values, "c");
        string(values, "0");
        string(values, "date");
        string(values, OPENING_DATE);
        string(values, "rlng");
        integer(values, 0);
        action(code, ACTION_PUSH, values.toByteArray());
        code.write(ACTION_INIT_ARRAY);
        ByteArrayOutputStream count = new ByteArrayOutputStream();
        integer(count, OBJECT_FIELDS);
        action(code, ACTION_PUSH, count.toByteArray());
        code.write(ACTION_INIT_OBJECT);
        code.write(ACTION_SET_MEMBER);
        // VERSION = notre version : le client la garde en cache et ne retélécharge plus le fichier.
        ByteArrayOutputStream version = new ByteArrayOutputStream();
        string(version, "VERSION");
        integer(version, version());
        action(code, ACTION_PUSH, version.toByteArray());
        code.write(ACTION_SET_VARIABLE);
        code.write(0);
        return code.toByteArray();
    }

    private static void push(ByteArrayOutputStream code, String value) {
        ByteArrayOutputStream values = new ByteArrayOutputStream();
        string(values, value);
        action(code, ACTION_PUSH, values.toByteArray());
    }

    private static void string(ByteArrayOutputStream values, String value) {
        values.write(PUSH_STRING);
        values.writeBytes(value.getBytes(StandardCharsets.UTF_8));
        values.write(0);
    }

    private static void integer(ByteArrayOutputStream values, int value) {
        values.write(PUSH_INTEGER);
        values.writeBytes(ByteBuffer.allocate(Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array());
    }

    private static void action(ByteArrayOutputStream code, int action, byte[] data) {
        code.write(action);
        code.write(data.length & 0xFF);
        code.write(data.length >>> Byte.SIZE);
        code.writeBytes(data);
    }

    private static byte[] doActionTag(byte[] code) {
        ByteBuffer tag = ByteBuffer.allocate(2 + Integer.BYTES + code.length).order(ByteOrder.LITTLE_ENDIAN);
        tag.putShort((short) (TAG_DO_ACTION << 6 | LONG_TAG));
        tag.putInt(code.length);
        tag.put(code);
        return tag.array();
    }

    private static int rectLength(byte first) {
        int bits = (first & 0xFF) >>> RECT_BITS_SHIFT;
        return (RECT_NBITS_SIZE + RECT_FIELDS * bits + Byte.SIZE - 1) / Byte.SIZE;
    }

    private static int firstShowFrame(byte[] swf, int start) {
        ByteBuffer buffer = ByteBuffer.wrap(swf).order(ByteOrder.LITTLE_ENDIAN);
        int position = start;
        while (position + 2 <= swf.length) {
            int header = buffer.getShort(position) & 0xFFFF;
            int code = header >>> 6;
            int length = header & LONG_TAG;
            int headerLength = 2;
            if (length == LONG_TAG) {
                length = buffer.getInt(position + 2);
                headerLength += Integer.BYTES;
            }
            if (code == TAG_SHOW_FRAME || code == 0) {
                return position;
            }
            position += headerLength + length;
        }
        throw new IllegalArgumentException("SWF without frame");
    }

    private static byte[] uncompressed(byte[] swf) {
        if (swf.length < SWF_HEADER || swf[1] != 'W' || swf[2] != 'S') {
            throw new IllegalArgumentException("Not a SWF file");
        }
        if (swf[0] == 'F') {
            return swf.clone();
        }
        if (swf[0] != 'C') {
            throw new IllegalArgumentException("Unsupported SWF compression");
        }
        Inflater inflater = new Inflater();
        inflater.setInput(swf, SWF_HEADER, swf.length - SWF_HEADER);
        ByteArrayOutputStream output = new ByteArrayOutputStream(swf.length * 3);
        output.write(swf, 0, SWF_HEADER);
        byte[] buffer = new byte[1 << 16];
        try {
            while (!inflater.finished()) {
                int read = inflater.inflate(buffer);
                if (read == 0 && inflater.needsInput()) {
                    break;
                }
                output.write(buffer, 0, read);
            }
        } catch (DataFormatException exception) {
            throw new IllegalArgumentException("Corrupted SWF", exception);
        } finally {
            inflater.end();
        }
        return output.toByteArray();
    }
}
