package fr.emu129.infrastructure.lang.script;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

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
 * Écrit des instructions en texte ActionScript, une par ligne : c'est la forme versionnée des fichiers lang,
 * que {@link ScriptReader} relit à l'identique.
 */
public final class ScriptWriter {

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");
    private static final Set<String> KEYWORDS = Set.of("true", "false", "null", "undefined", "new", "NaN",
            "Infinity");
    private static final int FIRST_PRINTABLE = 0x20;

    private ScriptWriter() {
    }

    /** Le texte des instructions, chacune sur sa ligne, terminé par un saut de ligne. */
    public static String write(List<Statement> statements) {
        StringBuilder text = new StringBuilder();
        for (Statement statement : statements) {
            statement(text, statement);
            text.append(";\n");
        }
        return text.toString();
    }

    /** Vrai si le nom s'écrit tel quel (variable, membre après un point, clé d'objet). */
    static boolean isIdentifier(String name) {
        return IDENTIFIER.matcher(name).matches() && !KEYWORDS.contains(name);
    }

    private static void statement(StringBuilder text, Statement statement) {
        switch (statement) {
            case SetVariable set -> {
                text.append(identifier(set.name())).append(" = ");
                expression(text, set.value());
            }
            case SetMember set -> {
                member(text, set.target(), set.key());
                text.append(" = ");
                expression(text, set.value());
            }
            case Evaluate evaluate -> expression(text, evaluate.expression());
        }
    }

    private static void expression(StringBuilder text, Expression expression) {
        switch (expression) {
            case StringValue value -> string(text, value.value());
            case IntegerValue value -> text.append(value.value());
            case DoubleValue value -> text.append(doubleText(value.value()));
            case BooleanValue value -> text.append(value.value());
            case NullValue ignored -> text.append("null");
            case UndefinedValue ignored -> text.append("undefined");
            case Variable variable -> text.append(identifier(variable.name()));
            case Member member -> member(text, member.target(), member.key());
            case NewObject object -> {
                text.append("new ").append(identifier(object.className()));
                arguments(text, object.arguments());
            }
            case ArrayLiteral array -> {
                text.append('[');
                list(text, array.elements());
                text.append(']');
            }
            case ObjectLiteral object -> object(text, object.properties());
            case MethodCall call -> {
                member(text, call.target(), call.method());
                arguments(text, call.arguments());
            }
            case FunctionCall call -> {
                text.append(identifier(call.name()));
                arguments(text, call.arguments());
            }
        }
    }

    private static void member(StringBuilder text, Expression target, Expression key) {
        expression(text, target);
        if (key instanceof StringValue name && isIdentifier(name.value())) {
            text.append('.').append(name.value());
        } else {
            text.append('[');
            expression(text, key);
            text.append(']');
        }
    }

    private static void object(StringBuilder text, List<Property> properties) {
        text.append('{');
        for (int i = 0; i < properties.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            Property property = properties.get(i);
            if (property.key() instanceof StringValue name && isIdentifier(name.value())) {
                text.append(name.value());
            } else {
                expression(text, property.key());
            }
            text.append(": ");
            expression(text, property.value());
        }
        text.append('}');
    }

    private static void arguments(StringBuilder text, List<Expression> arguments) {
        text.append('(');
        list(text, arguments);
        text.append(')');
    }

    private static void list(StringBuilder text, List<Expression> expressions) {
        for (int i = 0; i < expressions.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            expression(text, expressions.get(i));
        }
    }

    private static String identifier(String name) {
        if (!isIdentifier(name)) {
            throw new IllegalArgumentException("Not a valid identifier: \"" + name + "\"");
        }
        return name;
    }

    /** Toujours avec un point ou un exposant, pour ne pas être relu comme un entier. */
    private static String doubleText(double value) {
        if (Double.isNaN(value)) {
            return "NaN";
        }
        if (Double.isInfinite(value)) {
            return value > 0 ? "Infinity" : "-Infinity";
        }
        return Double.toString(value);
    }

    private static void string(StringBuilder text, String value) {
        text.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> text.append("\\\"");
                case '\\' -> text.append("\\\\");
                case '\n' -> text.append("\\n");
                case '\r' -> text.append("\\r");
                case '\t' -> text.append("\\t");
                default -> {
                    if (c < FIRST_PRINTABLE) {
                        text.append(String.format("\\u%04x", (int) c));
                    } else {
                        text.append(c);
                    }
                }
            }
        }
        text.append('"');
    }
}
