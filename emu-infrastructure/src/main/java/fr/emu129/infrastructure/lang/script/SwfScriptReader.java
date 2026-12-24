package fr.emu129.infrastructure.lang.script;

import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_ADD;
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
import static fr.emu129.infrastructure.lang.script.SwfFormat.ACTION_WITH_DATA;
import static fr.emu129.infrastructure.lang.script.SwfFormat.HEADER_LENGTH;
import static fr.emu129.infrastructure.lang.script.SwfFormat.LONG_TAG;
import static fr.emu129.infrastructure.lang.script.SwfFormat.TAG_CODE_SHIFT;
import static fr.emu129.infrastructure.lang.script.SwfFormat.TAG_DO_ACTION;
import static fr.emu129.infrastructure.lang.script.SwfFormat.TAG_END;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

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
 * Décompile le code ActionScript d'un SWF lang en instructions. Les fichiers lang ne contiennent que des
 * affectations : chaque instruction doit laisser la pile vide, sans quoi le fichier est refusé plutôt que
 * traduit approximativement.
 */
public final class SwfScriptReader {

    private static final int RECT_BITS_SHIFT = 3;
    private static final int RECT_FIELDS = 4;
    private static final int RECT_NBITS_SIZE = 5;
    private static final int FRAME_HEADER = 4;
    private static final int UNSIGNED_BYTE = 0xFF;
    private static final int UNSIGNED_SHORT = 0xFFFF;

    private SwfScriptReader() {
    }

    /** Les instructions de toutes les balises DoAction du SWF (compressé ou non), dans l'ordre. */
    public static List<Statement> read(byte[] swf) {
        byte[] data = uncompressed(swf);
        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int bits = (data[HEADER_LENGTH] & UNSIGNED_BYTE) >>> RECT_BITS_SHIFT;
        int position = HEADER_LENGTH + (RECT_NBITS_SIZE + RECT_FIELDS * bits + Byte.SIZE - 1) / Byte.SIZE
                + FRAME_HEADER;
        List<Statement> statements = new ArrayList<>();
        while (position + 2 <= data.length) {
            int header = buffer.getShort(position) & UNSIGNED_SHORT;
            position += 2;
            int code = header >>> TAG_CODE_SHIFT;
            int length = header & LONG_TAG;
            if (length == LONG_TAG) {
                length = buffer.getInt(position);
                position += Integer.BYTES;
            }
            if (code == TAG_DO_ACTION) {
                new ActionBlock(buffer, position, position + length, statements).run();
            } else if (code == TAG_END) {
                break;
            }
            position += length;
        }
        return statements;
    }

    /** Exécution symbolique d'une balise DoAction : la pile contient des expressions. */
    private static final class ActionBlock {

        private final ByteBuffer buffer;
        private final int end;
        private final List<Statement> statements;
        private final Deque<Expression> stack = new ArrayDeque<>();
        private List<String> pool = List.of();
        private int position;

        ActionBlock(ByteBuffer buffer, int start, int end, List<Statement> statements) {
            this.buffer = buffer;
            this.position = start;
            this.end = end;
            this.statements = statements;
        }

        void run() {
            while (position < end) {
                int code = buffer.get(position++) & UNSIGNED_BYTE;
                if (code == ACTION_END) {
                    break;
                }
                if (code >= ACTION_WITH_DATA) {
                    int length = buffer.getShort(position) & UNSIGNED_SHORT;
                    int dataStart = position + 2;
                    position = dataStart + length;
                    data(code, dataStart, length);
                } else {
                    action(code);
                }
            }
            if (!stack.isEmpty()) {
                throw new IllegalArgumentException("Values left on the stack at the end of a DoAction: " + stack);
            }
        }

        private void data(int code, int start, int length) {
            if (code == ACTION_CONSTANT_POOL) {
                int count = buffer.getShort(start) & UNSIGNED_SHORT;
                List<String> strings = new ArrayList<>(count);
                int cursor = start + 2;
                for (int i = 0; i < count; i++) {
                    int stop = cursor;
                    while (buffer.get(stop) != 0) {
                        stop++;
                    }
                    strings.add(utf8(cursor, stop));
                    cursor = stop + 1;
                }
                pool = strings;
            } else if (code == ACTION_PUSH) {
                push(start, start + length);
            } else {
                throw unsupported(code);
            }
        }

        private void push(int start, int stop) {
            int cursor = start;
            while (cursor < stop) {
                int type = buffer.get(cursor++) & UNSIGNED_BYTE;
                switch (type) {
                    case SwfFormat.PUSH_STRING -> {
                        int zero = cursor;
                        while (buffer.get(zero) != 0) {
                            zero++;
                        }
                        stack.push(new StringValue(utf8(cursor, zero)));
                        cursor = zero + 1;
                    }
                    case SwfFormat.PUSH_NULL -> stack.push(new NullValue());
                    case SwfFormat.PUSH_UNDEFINED -> stack.push(new UndefinedValue());
                    case SwfFormat.PUSH_BOOLEAN -> stack.push(new BooleanValue(buffer.get(cursor++) != 0));
                    case SwfFormat.PUSH_DOUBLE -> {
                        long high = buffer.getInt(cursor) & 0xFFFF_FFFFL;
                        long low = buffer.getInt(cursor + Integer.BYTES) & 0xFFFF_FFFFL;
                        stack.push(new DoubleValue(Double.longBitsToDouble(high << Integer.SIZE | low)));
                        cursor += Long.BYTES;
                    }
                    case SwfFormat.PUSH_INTEGER -> {
                        stack.push(new IntegerValue(buffer.getInt(cursor)));
                        cursor += Integer.BYTES;
                    }
                    case SwfFormat.PUSH_CONSTANT8 -> stack.push(constant(buffer.get(cursor++) & UNSIGNED_BYTE));
                    case SwfFormat.PUSH_CONSTANT16 -> {
                        stack.push(constant(buffer.getShort(cursor) & UNSIGNED_SHORT));
                        cursor += 2;
                    }
                    default -> throw new IllegalArgumentException("Unsupported push type " + type);
                }
            }
        }

        private void action(int code) {
            switch (code) {
                case ACTION_POP -> statement(new Evaluate(pop()));
                case ACTION_ADD -> {
                    // Dofus Retro coupe ses longs textes en morceaux ajoutés les uns aux autres : on les recolle.
                    Expression right = pop();
                    Expression left = pop();
                    if (!(left instanceof StringValue start && right instanceof StringValue rest)) {
                        throw new IllegalArgumentException("Only texts can be added, found " + left + " + " + right);
                    }
                    stack.push(new StringValue(start.value() + rest.value()));
                }
                case ACTION_GET_VARIABLE -> stack.push(new Variable(name(pop())));
                case ACTION_SET_VARIABLE -> {
                    Expression value = pop();
                    statement(new SetVariable(name(pop()), value));
                }
                case ACTION_GET_MEMBER -> {
                    Expression key = pop();
                    stack.push(new Member(pop(), key));
                }
                case ACTION_SET_MEMBER -> {
                    Expression value = pop();
                    Expression key = pop();
                    statement(new SetMember(pop(), key, value));
                }
                case ACTION_NEW_OBJECT -> {
                    String className = name(pop());
                    stack.push(new NewObject(className, values(count())));
                }
                case ACTION_INIT_ARRAY -> stack.push(new ArrayLiteral(values(count())));
                case ACTION_INIT_OBJECT -> {
                    int count = count();
                    List<Property> properties = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        Expression value = pop();
                        properties.add(new Property(pop(), value));
                    }
                    stack.push(new ObjectLiteral(properties));
                }
                case ACTION_CALL_METHOD -> {
                    Expression method = pop();
                    Expression target = pop();
                    stack.push(new MethodCall(target, method, values(count())));
                }
                case ACTION_CALL_FUNCTION -> {
                    String name = name(pop());
                    stack.push(new FunctionCall(name, values(count())));
                }
                default -> throw unsupported(code);
            }
        }

        /** Une instruction complète : rien ne doit rester dessous, sinon l'ordre d'évaluation changerait. */
        private void statement(Statement statement) {
            if (!stack.isEmpty()) {
                throw new IllegalArgumentException("Values left on the stack before " + statement);
            }
            statements.add(statement);
        }

        private List<Expression> values(int count) {
            List<Expression> values = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                values.add(pop());
            }
            return values;
        }

        private int count() {
            if (pop() instanceof IntegerValue count && count.value() >= 0) {
                return count.value();
            }
            throw new IllegalArgumentException("Count expected on the stack");
        }

        private Expression pop() {
            Expression value = stack.poll();
            if (value == null) {
                throw new IllegalArgumentException("Stack underflow");
            }
            return value;
        }

        private static String name(Expression expression) {
            if (expression instanceof StringValue name) {
                return name.value();
            }
            throw new IllegalArgumentException("Name expected, found " + expression);
        }

        private StringValue constant(int index) {
            if (index >= pool.size()) {
                throw new IllegalArgumentException("Constant " + index + " outside the pool");
            }
            return new StringValue(pool.get(index));
        }

        private String utf8(int start, int stop) {
            byte[] bytes = new byte[stop - start];
            buffer.get(start, bytes);
            try {
                return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
            } catch (CharacterCodingException exception) {
                throw new IllegalArgumentException("String is not valid UTF-8", exception);
            }
        }

        private static IllegalArgumentException unsupported(int code) {
            return new IllegalArgumentException("Unsupported action 0x" + Integer.toHexString(code));
        }
    }

    private static byte[] uncompressed(byte[] swf) {
        if (swf.length < HEADER_LENGTH || swf[1] != 'W' || swf[2] != 'S') {
            throw new IllegalArgumentException("Not a SWF file");
        }
        if (swf[0] == 'F') {
            return swf;
        }
        if (swf[0] != 'C') {
            throw new IllegalArgumentException("Unsupported SWF compression");
        }
        Inflater inflater = new Inflater();
        inflater.setInput(swf, HEADER_LENGTH, swf.length - HEADER_LENGTH);
        ByteArrayOutputStream output = new ByteArrayOutputStream(swf.length * 4);
        output.write(swf, 0, HEADER_LENGTH);
        byte[] chunk = new byte[1 << 16];
        try {
            while (!inflater.finished()) {
                int read = inflater.inflate(chunk);
                if (read == 0 && inflater.needsInput()) {
                    break;
                }
                output.write(chunk, 0, read);
            }
        } catch (DataFormatException exception) {
            throw new IllegalArgumentException("Corrupted SWF", exception);
        } finally {
            inflater.end();
        }
        return output.toByteArray();
    }
}
