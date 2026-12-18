package fr.emu129.infrastructure.lang.script;

import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_CALL_FUNCTION;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_CALL_METHOD;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_CONSTANT_POOL;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_END;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_GET_MEMBER;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_GET_VARIABLE;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_INIT_ARRAY;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_INIT_OBJECT;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_NEW_OBJECT;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_POP;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_PUSH;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_SET_MEMBER;
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_SET_VARIABLE;
import static fr.emu129.infrastructure.lang.script.SwfFormat.HEADER_LENGTH;
import static fr.emu129.infrastructure.lang.script.SwfFormat.LONG_TAG;
import static fr.emu129.infrastructure.lang.script.SwfFormat.MAX_ACTION_DATA;
import static fr.emu129.infrastructure.lang.script.SwfFormat.TAG_CODE_SHIFT;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Deflater;

import fr.emu129.infrastructure.lang.script.Expression.ArrayLiteral;
import fr.emu129.infrastructure.lang.script.Expression.BooleanValue;
import fr.emu129.infrastructure.lang.script.Expression.DoubleValue;
import fr.emu129.infrastructure.lang.script.Expression.FunctionCall;
import fr.emu129.infrastructure.lang.script.Expression.IntegerValue;
import fr.emu129.infrastructure.lang.script.Expression.Member;
import fr.emu129.infrastructure.lang.script.Expression.MethodCall;
import fr.emu129.infrastructure.lang.script.Expression.NewObject;
import fr.emu129.infrastructure.lang.script.Expression.NullValue;
import fr.emu129.infrastructure.lang.script.Expression.ObjectLiteral;
import fr.emu129.infrastructure.lang.script.Expression.Property;
import fr.emu129.infrastructure.lang.script.Expression.StringValue;
import fr.emu129.infrastructure.lang.script.Expression.UndefinedValue;
import fr.emu129.infrastructure.lang.script.Expression.Variable;
import fr.emu129.infrastructure.lang.script.Statement.Evaluate;
import fr.emu129.infrastructure.lang.script.Statement.SetMember;
import fr.emu129.infrastructure.lang.script.Statement.SetVariable;

/**
 * Compile des instructions en SWF lang : un SWF 6 compressé d'une image, dont les balises DoAction exécutent
 * les instructions dans l'ordre. Comme le compilateur d'Ankama, chaque balise a son propre ConstantPool
 * (limité à 64 Ko) : une nouvelle balise commence quand le pool de la précédente est plein.
 */
public final class SwfScriptWriter {

    /** Cadre 0..20x0..20 pixels, 20 images/s et une image : l'en-tête des fichiers lang d'Ankama. */
    private static final byte[] FRAME = {0x30, 0x0A, 0x00, (byte) 0xA0, 0x00, 0x14, 0x01, 0x00};
    private static final int BACKGROUND_COLOR_LENGTH = 3;
    private static final int MAX_POOL_ENTRIES = 0xFFFF;
    private static final int ONE_BYTE_INDEXES = 0x100;

    private SwfScriptWriter() {
    }

    /** Le SWF compressé (CWS) qui exécute ces instructions. */
    public static byte[] write(List<Statement> statements) {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.writeBytes(FRAME);
        tag(body, SwfFormat.TAG_SET_BACKGROUND_COLOR, new byte[BACKGROUND_COLOR_LENGTH]);
        Block block = new Block();
        for (Statement statement : statements) {
            List<Object> operations = new ArrayList<>();
            statement(operations, statement);
            if (!block.accepts(operations)) {
                tag(body, SwfFormat.TAG_DO_ACTION, block.encode());
                block = new Block();
            }
            block.add(operations);
        }
        if (!block.isEmpty()) {
            tag(body, SwfFormat.TAG_DO_ACTION, block.encode());
        }
        tag(body, SwfFormat.TAG_SHOW_FRAME, new byte[0]);
        tag(body, SwfFormat.TAG_END, new byte[0]);
        return compressed(body.toByteArray());
    }

    // --- Instructions vers opérations : un Integer est une action, tout autre objet une valeur empilée. ---

    private static void statement(List<Object> operations, Statement statement) {
        switch (statement) {
            case SetVariable set -> {
                operations.add(new StringValue(set.name()));
                expression(operations, set.value());
                operations.add(ACTION_SET_VARIABLE);
            }
            case SetMember set -> {
                expression(operations, set.target());
                expression(operations, set.key());
                expression(operations, set.value());
                operations.add(ACTION_SET_MEMBER);
            }
            case Evaluate evaluate -> {
                expression(operations, evaluate.expression());
                operations.add(ACTION_POP);
            }
        }
    }

    private static void expression(List<Object> operations, Expression expression) {
        switch (expression) {
            case StringValue value -> operations.add(value);
            case IntegerValue value -> operations.add(value);
            case DoubleValue value -> operations.add(value);
            case BooleanValue value -> operations.add(value);
            case NullValue value -> operations.add(value);
            case UndefinedValue value -> operations.add(value);
            case Variable variable -> {
                operations.add(new StringValue(variable.name()));
                operations.add(ACTION_GET_VARIABLE);
            }
            case Member member -> {
                expression(operations, member.target());
                expression(operations, member.key());
                operations.add(ACTION_GET_MEMBER);
            }
            case NewObject object -> {
                reversed(operations, object.arguments());
                operations.add(new StringValue(object.className()));
                operations.add(ACTION_NEW_OBJECT);
            }
            case ArrayLiteral array -> {
                reversed(operations, array.elements());
                operations.add(ACTION_INIT_ARRAY);
            }
            case ObjectLiteral object -> {
                List<Property> properties = object.properties();
                for (int i = properties.size() - 1; i >= 0; i--) {
                    expression(operations, properties.get(i).key());
                    expression(operations, properties.get(i).value());
                }
                operations.add(new IntegerValue(properties.size()));
                operations.add(ACTION_INIT_OBJECT);
            }
            case MethodCall call -> {
                reversed(operations, call.arguments());
                expression(operations, call.target());
                expression(operations, call.method());
                operations.add(ACTION_CALL_METHOD);
            }
            case FunctionCall call -> {
                reversed(operations, call.arguments());
                operations.add(new StringValue(call.name()));
                operations.add(ACTION_CALL_FUNCTION);
            }
        }
    }

    /** Les valeurs en ordre inverse puis leur nombre : le lecteur Flash dépile la première en premier. */
    private static void reversed(List<Object> operations, List<Expression> values) {
        for (int i = values.size() - 1; i >= 0; i--) {
            expression(operations, values.get(i));
        }
        operations.add(new IntegerValue(values.size()));
    }

    // --- Une balise DoAction : son ConstantPool et ses opérations. ---

    private static final class Block {

        private final Map<String, Integer> pool = new LinkedHashMap<>();
        private final List<Object> operations = new ArrayList<>();
        /** Taille des données de l'action ConstantPool : nombre d'entrées puis chaînes terminées par 0. */
        private int poolLength = 2;

        boolean isEmpty() {
            return operations.isEmpty();
        }

        /** Faux si les nouvelles chaînes ne tiennent plus dans le pool de cette balise. */
        boolean accepts(List<Object> statement) {
            if (isEmpty()) {
                return true;
            }
            int length = poolLength;
            int entries = pool.size();
            List<String> added = new ArrayList<>();
            for (Object operation : statement) {
                if (operation instanceof StringValue string && !pool.containsKey(string.value())
                        && !added.contains(string.value())) {
                    added.add(string.value());
                    length += utf8(string.value()).length + 1;
                    entries++;
                }
            }
            return length <= MAX_ACTION_DATA && entries <= MAX_POOL_ENTRIES;
        }

        /** Les chaînes qui ne tiennent plus dans le pool sont empilées telles quelles. */
        void add(List<Object> statement) {
            for (Object operation : statement) {
                if (operation instanceof StringValue string && !pool.containsKey(string.value())) {
                    int length = utf8(string.value()).length + 1;
                    if (poolLength + length <= MAX_ACTION_DATA && pool.size() < MAX_POOL_ENTRIES) {
                        pool.put(string.value(), pool.size());
                        poolLength += length;
                    }
                }
            }
            operations.addAll(statement);
        }

        byte[] encode() {
            ByteArrayOutputStream code = new ByteArrayOutputStream();
            ByteArrayOutputStream constants = new ByteArrayOutputStream();
            short16(constants, pool.size());
            pool.keySet().forEach(string -> {
                constants.writeBytes(utf8(string));
                constants.write(0);
            });
            action(code, ACTION_CONSTANT_POOL, constants.toByteArray());
            ByteArrayOutputStream values = new ByteArrayOutputStream();
            for (Object operation : operations) {
                if (operation instanceof Integer action) {
                    flush(code, values);
                    code.write(action);
                } else {
                    byte[] value = value((Expression) operation);
                    if (values.size() + value.length > MAX_ACTION_DATA) {
                        flush(code, values);
                    }
                    values.writeBytes(value);
                }
            }
            flush(code, values);
            code.write(ACTION_END);
            return code.toByteArray();
        }

        private byte[] value(Expression value) {
            ByteBuffer bytes = ByteBuffer.allocate(1 + Long.BYTES).order(ByteOrder.LITTLE_ENDIAN);
            switch (value) {
                case StringValue string -> {
                    Integer index = pool.get(string.value());
                    if (index == null) {
                        byte[] utf8 = utf8(string.value());
                        if (utf8.length + 2 > MAX_ACTION_DATA) {
                            throw new IllegalArgumentException("String too long for a SWF push");
                        }
                        ByteArrayOutputStream inline = new ByteArrayOutputStream(utf8.length + 2);
                        inline.write(SwfFormat.PUSH_STRING);
                        inline.writeBytes(utf8);
                        inline.write(0);
                        return inline.toByteArray();
                    }
                    if (index < ONE_BYTE_INDEXES) {
                        bytes.put((byte) SwfFormat.PUSH_CONSTANT8).put(index.byteValue());
                    } else {
                        bytes.put((byte) SwfFormat.PUSH_CONSTANT16).putShort(index.shortValue());
                    }
                }
                case IntegerValue integer -> bytes.put((byte) SwfFormat.PUSH_INTEGER).putInt(integer.value());
                case DoubleValue number -> {
                    long bits = Double.doubleToRawLongBits(number.value());
                    bytes.put((byte) SwfFormat.PUSH_DOUBLE).putInt((int) (bits >>> Integer.SIZE)).putInt((int) bits);
                }
                case BooleanValue bool -> bytes.put((byte) SwfFormat.PUSH_BOOLEAN).put((byte) (bool.value() ? 1 : 0));
                case NullValue ignored -> bytes.put((byte) SwfFormat.PUSH_NULL);
                case UndefinedValue ignored -> bytes.put((byte) SwfFormat.PUSH_UNDEFINED);
                default -> throw new IllegalStateException("Not a value: " + value);
            }
            byte[] result = new byte[bytes.position()];
            bytes.get(0, result);
            return result;
        }

        private static void flush(ByteArrayOutputStream code, ByteArrayOutputStream values) {
            if (values.size() > 0) {
                action(code, ACTION_PUSH, values.toByteArray());
                values.reset();
            }
        }
    }

    private static void action(ByteArrayOutputStream code, int action, byte[] data) {
        code.write(action);
        short16(code, data.length);
        code.writeBytes(data);
    }

    private static void tag(ByteArrayOutputStream body, int code, byte[] data) {
        if (data.length < LONG_TAG && code != SwfFormat.TAG_DO_ACTION) {
            short16(body, code << TAG_CODE_SHIFT | data.length);
        } else {
            short16(body, code << TAG_CODE_SHIFT | LONG_TAG);
            body.writeBytes(ByteBuffer.allocate(Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).putInt(data.length)
                    .array());
        }
        body.writeBytes(data);
    }

    private static void short16(ByteArrayOutputStream output, int value) {
        output.write(value & 0xFF);
        output.write(value >>> Byte.SIZE & 0xFF);
    }

    private static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] compressed(byte[] body) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        deflater.setInput(body);
        deflater.finish();
        ByteArrayOutputStream swf = new ByteArrayOutputStream(body.length / 2);
        swf.writeBytes(new byte[] {'C', 'W', 'S', SwfFormat.VERSION});
        swf.writeBytes(ByteBuffer.allocate(Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(HEADER_LENGTH + body.length).array());
        byte[] chunk = new byte[1 << 16];
        while (!deflater.finished()) {
            swf.write(chunk, 0, deflater.deflate(chunk));
        }
        deflater.end();
        return swf.toByteArray();
    }
}
