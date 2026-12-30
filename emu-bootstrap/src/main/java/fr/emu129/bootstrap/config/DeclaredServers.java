package fr.emu129.bootstrap.config;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.BindHandler;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.handler.NoUnboundElementsBindHandler;
import org.springframework.boot.context.properties.source.UnboundElementsSourceFilter;
import org.springframework.core.env.Environment;

/**
 * Les serveurs de jeu de {@code emu.servers}, vérifiés. Sans liste, les réglages généraux décrivent le seul serveur.
 *
 * @param main  base des réglages généraux : les comptes, et la sauvegarde du serveur qui n'en déclare pas
 * @param saves schémas de {@code emu.saves}, par identifiant ; sans effet hors de PostgreSQL
 */
record DeclaredServers(List<DeclaredServer> servers, SaveLocation main, Map<Integer, SavedSchema> saves) {

    static final String PROPERTY = "emu.servers";
    static final String SAVES = "emu.saves";
    static final String COMMON_SCHEMA = "emu.login.database.schema";
    /** Le serveur que tient ce processus ; le lanceur le donne à chacun. */
    static final String CHOICE = "emu.server-id";

    private static final Pattern SCHEMA = Pattern.compile("[a-z_][a-z0-9_]{0,62}");
    private static final int LAST_PORT = 65_535;

    static DeclaredServers read(Environment environment) {
        Binder binder = Binder.get(environment);
        List<DeclaredServer> servers = binder.bind(PROPERTY, Bindable.listOf(DeclaredServer.class), strict())
                .orElse(List.of());
        for (int index = 0; index < servers.size(); index++) {
            binder.bind(PROPERTY + "[" + index + "].rules", Bindable.of(DeclaredServer.Rules.class), strict());
        }
        DeclaredServers declared = new DeclaredServers(
                servers.stream().map(server -> server.announcedLike(environment)).toList(), SaveLocation.main(environment),
                binder.bind(SAVES, Bindable.mapOf(Integer.class, SavedSchema.class), strict()).orElse(Map.of()));
        declared.checkSaves(environment.getProperty(COMMON_SCHEMA, "common"));
        declared.check(environment.getProperty("emu.login.port", Integer.class, 0));
        return declared;
    }

    /** Refuse un nom inconnu, qui serait ignoré sans rien dire. Il retient les noms lus : un neuf à chaque lecture. */
    private static BindHandler strict() {
        return new NoUnboundElementsBindHandler(BindHandler.DEFAULT, new UnboundElementsSourceFilter());
    }

    /** Le serveur demandé, ou le seul de la liste. */
    Optional<DeclaredServer> choose(Integer id) {
        if (id != null) {
            return Optional.of(servers.stream().filter(server -> server.id().equals(id)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("No server " + id + " in " + PROPERTY)));
        }
        if (servers.size() > 1) {
            throw new IllegalStateException(PROPERTY + " declares several servers: start them with "
                    + "\"java -jar emu129.jar launch\", or choose one with " + CHOICE);
        }
        return servers.stream().findFirst();
    }

    SaveLocation saveOf(DeclaredServer server) {
        return saveOf(server.id()).orElseGet(() -> server.save().locate(main));
    }

    /** Le schéma réglé dans {@code emu.saves} : il l'emporte sur celui de la liste des serveurs. */
    Optional<SaveLocation> saveOf(int serverId) {
        return saved(serverId).map(save -> main.inSchema(save.schema()));
    }

    /** D'où viennent ses personnages, tant que son schéma n'existe pas. */
    Optional<SaveLocation> formerSaveOf(int serverId) {
        return saved(serverId).filter(save -> !save.copyFrom().isEmpty()).map(save -> save.copiedLocation(main));
    }

    private Optional<SavedSchema> saved(int serverId) {
        return main.isPostgreSql() ? Optional.ofNullable(saves.get(serverId)) : Optional.empty();
    }

    private void checkSaves(String commonSchema) {
        Set<String> schemas = new HashSet<>(Set.of(commonSchema));
        saves.forEach((id, save) -> {
            if (!SCHEMA.matcher(save.schema()).matches() || !schemas.add(save.schema())
                    || !save.copyFrom().isEmpty() && !SCHEMA.matcher(save.copyFrom()).matches()) {
                throw new IllegalStateException(SAVES + "." + id + " needs a schema of its own, in lower case: " + save);
            }
        });
        servers.forEach(server -> require(!server.save().schema().equals(commonSchema), server,
                "cannot use " + commonSchema + ", the schema of the accounts"));
    }

    private void check(int loginPort) {
        Set<Integer> ids = new HashSet<>();
        Set<Integer> ports = new HashSet<>(Set.of(loginPort));
        List<SaveLocation> saves = new ArrayList<>();
        for (DeclaredServer server : servers) {
            require(server.id() != null && server.id() > 0, server, "needs an id above 0");
            require(ids.add(server.id()), server, "has the id of another server");
            require(server.port() != null, server, "needs a port");
            require(server.port() >= 0 && server.port() <= LAST_PORT, server, "has an invalid port " + server.port());
            // 0 : un port libre, choisi au démarrage.
            require(server.port() == 0 || ports.add(server.port()), server,
                    "uses port " + server.port() + ", already taken");
            String schema = server.save().schema();
            require(schema.isEmpty() || server.save().url().isEmpty(), server, "has both a save url and a save schema");
            require(schema.isEmpty() || SCHEMA.matcher(schema).matches(), server, "has an invalid schema " + schema);
            SaveLocation save = saveOf(server);
            require(saves.stream().noneMatch(save::isSameAs), server, "has the save of another server: " + save);
            saves.add(save);
        }
    }

    private static void require(boolean condition, DeclaredServer server, String problem) {
        if (!condition) {
            throw new IllegalStateException("Server " + server.id() + " of " + PROPERTY + " " + problem);
        }
    }
}
