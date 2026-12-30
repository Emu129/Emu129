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

    /** Celui de {@code emu.login.server-id} quand rien ne le règle. */
    private static final int DEFAULT_ID = 4007;
    private static final Pattern LIST_INDEX = Pattern.compile("\\.(\\d+)(?=\\.|$)");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        DeclaredServers declared = DeclaredServers.read(environment);
        // Relue plus tard, la liste ne retrouverait pas la base principale sous celle de ce serveur.
        application.addInitializers(context ->
                context.getBeanFactory().registerSingleton("declaredServers", declared));
        Map<String, Object> settings = new HashMap<>();
        ServerRole role = Binder.get(environment).bind(ServerRole.PROPERTY, ServerRole.class).orElse(ServerRole.ALL);
        if (role.hasGame()) {
            declared.choose(environment.getProperty(DeclaredServers.CHOICE, Integer.class)).ifPresentOrElse(
                    server -> describeGame(server, declared, settings),
                    // Le seul serveur, décrit par les réglages généraux.
                    () -> declared.saveOf(environment.getProperty("emu.login.server-id", Integer.class, DEFAULT_ID))
                            .ifPresent(save -> keepIn(save, declared.main(), settings)));
        } else if (role.hasLogin()) {
            describeLogin(environment, declared, settings);
        }
        if (!settings.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("declared-server", settings));
        }
    }

    /** Il garde le nom général, car il parle pour tous les serveurs, et ne lit que les tables communes. */
    private static void describeLogin(ConfigurableEnvironment environment, DeclaredServers declared,
                                      Map<String, Object> settings) {
        if (!declared.servers().isEmpty()) {
            settings.put("emu.login.server-id", declared.servers().getFirst().id());
        }
        if (declared.main().isPostgreSql() && environment.getProperty("emu.login.database.url", "").isBlank()) {
            keepIn(declared.main().common(environment.getProperty(DeclaredServers.COMMON_SCHEMA, "common")),
                    declared.main(), settings);
        }
    }

    private static void describeGame(DeclaredServer server, DeclaredServers declared, Map<String, Object> settings) {
        settings.put("emu.login.server-id", server.id());
        putIfSet(settings, "emu.server.name", server.name());
        putIfSet(settings, "emu.server.description", server.description());
        putIfSet(settings, "emu.server.image", server.image());
        settings.put("emu.game.port", server.port());
        server.rules().forEach((name, value) -> settings.put("emu." + indexed(name), value));
        keepIn(declared.saveOf(server), declared.main(), settings);
    }

    private static void keepIn(SaveLocation save, SaveLocation main, Map<String, Object> settings) {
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
    }

    /** Spring lit {@code plugins.enabled[0]} comme {@code plugins.enabled.0}, dont il ne referait pas une liste. */
    static String indexed(String name) {
        return LIST_INDEX.matcher(name).replaceAll("[$1]");
    }

    private static void putIfSet(Map<String, Object> settings, String name, String value) {
        if (!value.isEmpty()) {
            settings.put(name, value);
        }
    }
}
