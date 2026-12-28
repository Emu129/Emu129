package fr.emu129.bootstrap.role;

import java.util.function.Predicate;

import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

import fr.emu129.bootstrap.config.ServerRole;

/** Retient des paquets entiers selon le rôle du processus. */
abstract class OnRole implements Condition {

    private final Predicate<ServerRole> wanted;

    private OnRole(Predicate<ServerRole> wanted) {
        this.wanted = wanted;
    }

    @Override
    public final boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        return wanted.test(Binder.get(context.getEnvironment()).bind(ServerRole.PROPERTY, ServerRole.class)
                .orElse(ServerRole.ALL));
    }

    static final class Login extends OnRole {

        Login() {
            super(ServerRole::hasLogin);
        }
    }

    static final class Game extends OnRole {

        Game() {
            super(ServerRole::hasGame);
        }
    }
}
