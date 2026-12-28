package fr.emu129.bootstrap.config;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Pose les réglages du serveur déclaré que tient ce processus par-dessus les réglages généraux, avant que Spring
 * ne les lise : le reste du code ne connaît toujours qu'un serveur.
 */
public class DeclaredServerSettings implements EnvironmentPostProcessor {

    private static final Pattern LIST_INDEX = Pattern.compile("\\.(\\d+)(?=\\.|$)");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        DeclaredServers declared = DeclaredServers.read(environment);
        // Relue plus tard, la liste ne retrouverait pas la base principale sous celle de ce serveur.
        application.addInitializers(context ->
                context.getBeanFactory().registerSingleton("declaredServers", declared));
        if (declared.servers().isEmpty()) {
            return;
        }
        Map<String, Object> settings = switch (Binder.get(environment).bind(ServerRole.PROPERTY, ServerRole.class)
                .orElse(ServerRole.ALL)) {
            // Il garde la base principale, celle des comptes. Les textes du client portent le nom du premier serveur.
            case LOGIN -> identity(declared.servers().getFirst());
            case MIGRATION -> Map.of();
            case GAME, ALL -> declared.choose(environment.getProperty(DeclaredServers.CHOICE, Integer.class))
                    .map(server -> all(server, declared)).orElseThrow();
        };
        environment.getPropertySources().addFirst(new MapPropertySource("declared-server", settings));
    }

    private static Map<String, Object> identity(DeclaredServer server) {
        Map<String, Object> settings = new HashMap<>();
        settings.put("emu.login.server-id", server.id());
        putIfSet(settings, "emu.server.name", server.name());
        putIfSet(settings, "emu.server.description", server.description());
        putIfSet(settings, "emu.server.image", server.image());
        return settings;
    }

    private static Map<String, Object> all(DeclaredServer server, DeclaredServers declared) {
        Map<String, Object> settings = identity(server);
        settings.put("emu.game.port", server.port());
        server.rules().forEach((name, value) -> settings.put("emu." + indexed(name), value));
        SaveLocation main = declared.main();
        SaveLocation save = declared.saveOf(server);
        if (!save.isSameAs(main)) {
            settings.put("spring.datasource.url", save.url());
            settings.put("spring.datasource.username", save.username());
            settings.put("spring.datasource.password", save.password());
            if (!save.isPostgreSql()) {
                settings.put("spring.datasource.hikari.maximum-pool-size", 1);
            }
            settings.put("emu.login.database.url", main.url());
            settings.put("emu.login.database.username", main.username());
            settings.put("emu.login.database.password", main.password());
        }
        return settings;
    }

    /** Spring lit {@code plugins.enabled[0]} comme {@code plugins.enabled.0}, dont il ne referait pas une liste. */
    private static String indexed(String name) {
        return LIST_INDEX.matcher(name).replaceAll("[$1]");
    }

    private static void putIfSet(Map<String, Object> settings, String name, String value) {
        if (!value.isEmpty()) {
            settings.put(name, value);
        }
    }
}
