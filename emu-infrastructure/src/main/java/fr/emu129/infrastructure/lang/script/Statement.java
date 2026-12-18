package fr.emu129.infrastructure.lang.script;

import java.util.Objects;

/** Une instruction d'un fichier lang : une affectation, ou une expression dont le résultat est ignoré. */
public sealed interface Statement {

    /** {@code name = value;} */
    record SetVariable(String name, Expression value) implements Statement {
        public SetVariable {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(value, "value");
        }
    }

    /** {@code target.key = value;} ou {@code target[key] = value;} */
    record SetMember(Expression target, Expression key, Expression value) implements Statement {
        public SetMember {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(value, "value");
        }
    }

    /** {@code expression;} (un appel, le plus souvent). */
    record Evaluate(Expression expression) implements Statement {
        public Evaluate {
            Objects.requireNonNull(expression, "expression");
        }
    }
}
