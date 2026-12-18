package fr.emu129.infrastructure.lang.script;

import java.util.List;
import java.util.Objects;

/**
 * Valeur ou expression ActionScript 1 telle qu'on la trouve dans les fichiers lang :
 * littéraux, variables, membres, constructions d'objets et de tableaux, appels.
 */
public sealed interface Expression {

    /** Chaîne littérale. */
    record StringValue(String value) implements Expression {
        public StringValue {
            Objects.requireNonNull(value, "value");
            if (value.indexOf('\0') >= 0) {
                throw new IllegalArgumentException("A SWF string cannot contain NUL");
            }
        }
    }

    /** Entier 32 bits (Push de type 7). */
    record IntegerValue(int value) implements Expression {
    }

    /** Nombre à virgule (Push de type 6). */
    record DoubleValue(double value) implements Expression {
    }

    /** true ou false. */
    record BooleanValue(boolean value) implements Expression {
    }

    /** null. */
    record NullValue() implements Expression {
    }

    /** undefined. */
    record UndefinedValue() implements Expression {
    }

    /** Lecture d'une variable : {@code name}. */
    record Variable(String name) implements Expression {
        public Variable {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Lecture d'un membre : {@code target.key} ou {@code target[key]}. */
    record Member(Expression target, Expression key) implements Expression {
        public Member {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(key, "key");
        }
    }

    /** {@code new className(arguments)}. */
    record NewObject(String className, List<Expression> arguments) implements Expression {
        public NewObject {
            Objects.requireNonNull(className, "className");
            arguments = List.copyOf(arguments);
        }
    }

    /** {@code [elements]}, dans l'ordre des indices. */
    record ArrayLiteral(List<Expression> elements) implements Expression {
        public ArrayLiteral {
            elements = List.copyOf(elements);
        }
    }

    /** {@code {key: value, ...}}, dans l'ordre où le lecteur Flash crée les propriétés. */
    record ObjectLiteral(List<Property> properties) implements Expression {
        public ObjectLiteral {
            properties = List.copyOf(properties);
        }
    }

    /** Une propriété d'un {@link ObjectLiteral}. */
    record Property(Expression key, Expression value) {
        public Property {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(value, "value");
        }
    }

    /** {@code target.method(arguments)}. */
    record MethodCall(Expression target, Expression method, List<Expression> arguments) implements Expression {
        public MethodCall {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(method, "method");
            arguments = List.copyOf(arguments);
        }
    }

    /** {@code name(arguments)}. */
    record FunctionCall(String name, List<Expression> arguments) implements Expression {
        public FunctionCall {
            Objects.requireNonNull(name, "name");
            arguments = List.copyOf(arguments);
        }
    }
}
