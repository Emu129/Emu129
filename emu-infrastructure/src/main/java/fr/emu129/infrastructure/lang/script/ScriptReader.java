package fr.emu129.infrastructure.lang.script;

import java.util.ArrayList;
import java.util.List;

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
 * Lit le texte ActionScript d'un fichier lang (celui qu'écrit {@link ScriptWriter}). Les lignes vides et
 * les commentaires {@code // ...} sont permis, pour annoter les fichiers à la main.
 */
public final class ScriptReader {

    private static final int HEX = 16;
    private static final int UNICODE_DIGITS = 4;

    private final String text;
    private int position;

    private ScriptReader(String text) {
        this.text = text;
    }

    /** Les instructions du texte ; {@link IllegalArgumentException} avec le numéro de ligne en cas d'erreur. */
    public static List<Statement> read(String text) {
        return new ScriptReader(text).statements();
    }

    private List<Statement> statements() {
        List<Statement> statements = new ArrayList<>();
        skipBlanks();
        while (position < text.length()) {
            statements.add(statement());
            skipBlanks();
        }
        return statements;
    }

    private Statement statement() {
        Expression left = expression();
        skipBlanks();
        Statement statement;
        if (peek() == '=') {
            position++;
            Expression value = expression();
            statement = switch (left) {
                case Variable variable -> new SetVariable(variable.name(), value);
                case Member member -> new SetMember(member.target(), member.key(), value);
                default -> throw error("Cannot assign to this expression");
            };
        } else {
            statement = new Evaluate(left);
        }
        expect(';');
        return statement;
    }

    private Expression expression() {
        Expression expression = primary();
        while (true) {
            skipBlanks();
            char next = peek();
            if (next == '.') {
                position++;
                skipBlanks();
                expression = new Member(expression, new StringValue(word()));
            } else if (next == '[') {
                position++;
                Expression key = expression();
                expect(']');
                expression = new Member(expression, key);
            } else if (next == '(' && expression instanceof Member member) {
                expression = new MethodCall(member.target(), member.key(), list('(', ')'));
            } else {
                return expression;
            }
        }
    }

    private Expression primary() {
        skipBlanks();
        char next = peek();
        if (next == '"') {
            return new StringValue(string());
        }
        if (next == '-' || Character.isDigit(next)) {
            return number();
        }
        if (next == '[') {
            return new ArrayLiteral(list('[', ']'));
        }
        if (next == '{') {
            return object();
        }
        if (!isWordStart(next)) {
            throw error("Unexpected character '" + next + "'");
        }
        String word = word();
        return switch (word) {
            case "true" -> new BooleanValue(true);
            case "false" -> new BooleanValue(false);
            case "null" -> new NullValue();
            case "undefined" -> new UndefinedValue();
            case "NaN" -> new DoubleValue(Double.NaN);
            case "Infinity" -> new DoubleValue(Double.POSITIVE_INFINITY);
            case "new" -> {
                skipBlanks();
                String className = word();
                yield new NewObject(className, list('(', ')'));
            }
            default -> {
                skipBlanks();
                yield peek() == '(' ? new FunctionCall(word, list('(', ')')) : new Variable(word);
            }
        };
    }

    private Expression object() {
        expect('{');
        List<Property> properties = new ArrayList<>();
        skipBlanks();
        if (peek() == '}') {
            position++;
            return new ObjectLiteral(properties);
        }
        do {
            skipBlanks();
            Expression key;
            if (isWordStart(peek())) {
                int start = position;
                String word = word();
                if (ScriptWriter.isIdentifier(word)) {
                    key = new StringValue(word);
                } else {
                    position = start;
                    key = primary();
                }
            } else {
                key = primary();
            }
            expect(':');
            properties.add(new Property(key, expression()));
            skipBlanks();
        } while (consume(','));
        expect('}');
        return new ObjectLiteral(properties);
    }

    private List<Expression> list(char open, char close) {
        expect(open);
        List<Expression> expressions = new ArrayList<>();
        skipBlanks();
        if (peek() == close) {
            position++;
            return expressions;
        }
        do {
            expressions.add(expression());
            skipBlanks();
        } while (consume(','));
        expect(close);
        return expressions;
    }

    private Expression number() {
        int start = position;
        if (peek() == '-') {
            position++;
            if (text.startsWith("Infinity", position)) {
                position += "Infinity".length();
                return new DoubleValue(Double.NEGATIVE_INFINITY);
            }
        }
        boolean decimal = false;
        while (position < text.length()) {
            char c = text.charAt(position);
            if (Character.isDigit(c)) {
                position++;
            } else if (c == '.' || c == 'e' || c == 'E' || (decimal && (c == '+' || c == '-')
                    && (text.charAt(position - 1) == 'e' || text.charAt(position - 1) == 'E'))) {
                decimal = true;
                position++;
            } else {
                break;
            }
        }
        String number = text.substring(start, position);
        try {
            return decimal ? new DoubleValue(Double.parseDouble(number)) : new IntegerValue(Integer.parseInt(number));
        } catch (NumberFormatException exception) {
            throw error("Invalid number " + number);
        }
    }

    private String string() {
        expect('"');
        StringBuilder value = new StringBuilder();
        while (true) {
            if (position >= text.length()) {
                throw error("Unterminated string");
            }
            char c = text.charAt(position++);
            if (c == '"') {
                return value.toString();
            }
            if (c == '\n') {
                position--;
                throw error("Line break inside a string: write \\n");
            }
            if (c != '\\') {
                value.append(c);
                continue;
            }
            if (position >= text.length()) {
                throw error("Unterminated string");
            }
            char escaped = text.charAt(position++);
            switch (escaped) {
                case '"', '\\', '/' -> value.append(escaped);
                case 'n' -> value.append('\n');
                case 'r' -> value.append('\r');
                case 't' -> value.append('\t');
                case 'u' -> {
                    if (position + UNICODE_DIGITS > text.length()) {
                        throw error("Incomplete \\u escape");
                    }
                    try {
                        value.append((char) Integer.parseInt(text.substring(position, position + UNICODE_DIGITS),
                                HEX));
                    } catch (NumberFormatException exception) {
                        throw error("Invalid \\u escape");
                    }
                    position += UNICODE_DIGITS;
                }
                default -> throw error("Unknown escape \\" + escaped);
            }
        }
    }

    private String word() {
        int start = position;
        if (!isWordStart(peek())) {
            throw error("Name expected");
        }
        while (position < text.length() && isWordPart(text.charAt(position))) {
            position++;
        }
        return text.substring(start, position);
    }

    private void skipBlanks() {
        while (position < text.length()) {
            char c = text.charAt(position);
            if (Character.isWhitespace(c) || c == '\uFEFF') {
                position++;
            } else if (text.startsWith("//", position)) {
                int end = text.indexOf('\n', position);
                position = end < 0 ? text.length() : end + 1;
            } else {
                return;
            }
        }
    }

    private boolean consume(char expected) {
        skipBlanks();
        if (peek() == expected) {
            position++;
            return true;
        }
        return false;
    }

    private void expect(char expected) {
        if (!consume(expected)) {
            throw error("'" + expected + "' expected");
        }
    }

    private char peek() {
        return position < text.length() ? text.charAt(position) : '\0';
    }

    private static boolean isWordStart(char c) {
        return Character.isLetter(c) && c < 0x80 || c == '_' || c == '$';
    }

    private static boolean isWordPart(char c) {
        return isWordStart(c) || Character.isDigit(c);
    }

    private IllegalArgumentException error(String message) {
        int line = 1;
        int lineStart = 0;
        for (int i = 0; i < Math.min(position, text.length()); i++) {
            if (text.charAt(i) == '\n') {
                line++;
                lineStart = i + 1;
            }
        }
        return new IllegalArgumentException(message + " (line " + line + ", column " + (position - lineStart + 1)
                + ")");
    }
}
