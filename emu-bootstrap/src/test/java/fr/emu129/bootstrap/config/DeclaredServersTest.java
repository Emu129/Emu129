package fr.emu129.bootstrap.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import fr.emu129.infrastructure.lang.ServerType;

class DeclaredServersTest {

    private static final String MAIN = "jdbc:postgresql://db:5432/emu129";

    private final Map<String, Object> settings = new HashMap<>(Map.of(
            "spring.datasource.url", MAIN,
            "spring.datasource.username", "emu129",
            "spring.datasource.password", "hush",
            "emu.login.port", "450",
            "emu.servers[0].id", "4007",
            "emu.servers[0].name", "Classic",
            "emu.servers[0].port", "5555",
            "emu.servers[1].id", "22",
            "emu.servers[1].port", "5556",
            "emu.servers[1].save.schema", "heroic"));

    private StandardEnvironment environment(String role) {
        settings.put("emu.role", role);
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", settings));
        new DeclaredServerSettings().postProcessEnvironment(environment, new SpringApplication());
        return environment;
    }

    @Test
    void withoutAListTheGeneralSettingsStay() {
        settings.keySet().removeIf(name -> name.startsWith("emu.servers"));
        assertThat(environment("all").getPropertySources().contains("declared-server")).isFalse();
    }

    @Test
    void aServerHasItsOwnIdentitySaveAndRules() {
        settings.put("emu.server-id", "22");
        settings.put("emu.server.name", "Emu 1.29");
        settings.put("emu.servers[1].rules.fights.drop-rate", "3");
        settings.put("emu.servers[1].rules.plugins.enabled[0]", "start-boost");
        settings.put("emu.servers[1].rules.game.welcome-message", "Bonjour");

        assertThat(environment("game")).satisfies(server -> {
            assertThat(server.getProperty("emu.login.server-id")).isEqualTo("22");
            assertThat(server.getProperty("emu.server.name")).isEqualTo("Emu 1.29");
            assertThat(server.getProperty("emu.game.port")).isEqualTo("5556");
            assertThat(server.getProperty("emu.fights.drop-rate")).isEqualTo("3");
            assertThat(server.getProperty("emu.plugins.enabled[0]")).isEqualTo("start-boost");
            assertThat(server.getProperty("emu.game.welcome-message")).isEqualTo("Bonjour");
            assertThat(server.getProperty("spring.datasource.url")).isEqualTo(MAIN + "?currentSchema=heroic");
            assertThat(server.getProperty("spring.datasource.username")).isEqualTo("emu129");
            assertThat(server.getProperty("emu.login.database.url")).isEqualTo(MAIN);
            assertThat(server.getProperty("emu.login.database.password")).isEqualTo("hush");
        });
    }

    /** EMU129-295 : en ligne, un serveur se règle par les variables d'environnement de son conteneur. */
    @Test
    void theRulesOfAServerCanComeFromEnvironmentVariables() {
        Map<String, Object> variables = Map.of(
                "EMU_ROLE", "game",
                "EMU_SERVERID", "643",
                "EMU_SERVERS_0_ID", "643",
                "EMU_SERVERS_0_PORT", "5556",
                "EMU_SERVERS_0_RULES_PLUGINS_ENABLED_0", "parchomancy",
                "EMU_SERVERS_0_RULES_CHARACTERS_SPELLPOINTSPERLEVEL", "0",
                "EMU_SERVERS_0_RULES_FIGHTS_EXPERIENCERATE", "3",
                "EMU_SERVERS_0_RULES_JOBS_CRUSHINGRATE", "3",
                "EMU_SERVERS_0_RULES_DUTYFREE_ENABLED", "false");
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().replace(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new SystemEnvironmentPropertySource(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                        variables));
        new DeclaredServerSettings().postProcessEnvironment(environment, new SpringApplication());

        EmuProperties server = Binder.get(environment).bind("emu", EmuProperties.class).get();
        assertThat(server.plugins().enabled()).containsExactly("parchomancy");
        assertThat(server.characters().spellPointsPerLevel()).isZero();
        assertThat(server.fights().experienceRate()).isEqualTo(3);
        assertThat(server.jobs().crushingRate()).isEqualTo(3);
        assertThat(server.dutyFree().enabled()).isFalse();
    }

    @Test
    void theServerWithoutSaveKeepsTheMainDatabase() {
        settings.put("emu.server-id", "4007");
        assertThat(environment("game")).satisfies(server -> {
            assertThat(server.getProperty("spring.datasource.url")).isEqualTo(MAIN);
            assertThat(server.getProperty("emu.login.database.url")).isNull();
            assertThat(server.getProperty("emu.server.name")).isEqualTo("Classic");
        });
    }

    @Test
    void anSqliteSaveChecksItsForeignKeysAndHasOneWriter() {
        settings.put("emu.server-id", "22");
        settings.remove("emu.servers[1].save.schema");
        settings.put("emu.servers[1].save.url", "jdbc:sqlite:./data/heroic.db");
        assertThat(environment("game")).satisfies(server -> {
            assertThat(server.getProperty("spring.datasource.url"))
                    .startsWith("jdbc:sqlite:./data/heroic.db?").contains("foreign_keys=true");
            assertThat(server.getProperty("spring.datasource.hikari.maximum-pool-size")).isEqualTo("1");
        });
    }

    @Test
    void theLoginServerKeepsTheAccountsAndTheCommonName() {
        settings.put("emu.server.name", "Kingdom");
        assertThat(environment("login")).satisfies(server -> {
            assertThat(server.getProperty("emu.login.server-id")).isEqualTo("4007");
            assertThat(server.getProperty("emu.server.name")).isEqualTo("Kingdom");
            assertThat(server.getProperty("spring.datasource.url")).isEqualTo(MAIN + "?currentSchema=common");
            assertThat(server.getProperty("emu.login.database.url")).isEqualTo(MAIN);
        });
    }

    /** EMU129-408 : l'image connaît les schémas ; un ancien réglage oublié dans un conteneur ne compte plus. */
    @Test
    void theSchemasSetByIdWinOverTheOnesOfTheList() {
        settings.put("emu.saves[22].schema", "season");
        settings.put("emu.saves[22].copy-from", "heroic");
        settings.put("emu.saves[4007].schema", "first");
        settings.put("emu.saves[4007].copy-from", "main");
        settings.put("emu.server-id", "22");
        assertThat(environment("game").getProperty("spring.datasource.url")).isEqualTo(MAIN + "?currentSchema=season");

        DeclaredServers declared = DeclaredServers.read(environment("migration"));
        assertThat(declared.formerSaveOf(22)).map(SaveLocation::schema).contains("heroic");
        assertThat(declared.formerSaveOf(4007)).map(SaveLocation::url).contains(MAIN);
        assertThat(declared.formerSaveOf(1)).isEmpty();
    }

    @Test
    void theOnlyServerAlsoHasItsSchema() {
        settings.keySet().removeIf(name -> name.startsWith("emu.servers"));
        settings.put("emu.saves[4007].schema", "first");
        assertThat(environment("game")).satisfies(server -> {
            assertThat(server.getProperty("spring.datasource.url")).isEqualTo(MAIN + "?currentSchema=first");
            assertThat(server.getProperty("emu.login.database.url")).isEqualTo(MAIN);
        });
        settings.put("spring.datasource.url", "jdbc:sqlite:./data/save.db");
        assertThat(environment("game").getProperty("spring.datasource.url")).isEqualTo("jdbc:sqlite:./data/save.db");
    }

    @ParameterizedTest
    @CsvSource({"common", "Bad-Name", "''"})
    void aServerCannotTakeTheSchemaOfTheAccounts(String schema) {
        settings.put("emu.saves[4007].schema", schema);
        assertThatThrownBy(() -> environment("migration")).hasMessageContaining("emu.saves.4007");
    }

    @Test
    void aServerIsClassicUnlessItSaysOtherwise() {
        settings.put("emu.servers[1].type", "temporis");
        assertThat(DeclaredServers.read(environment("migration")).servers()).extracting(DeclaredServer::type)
                .containsExactly(ServerType.CLASSIC, ServerType.TEMPORIS);
    }

    @Test
    void severalServersDoNotFitInOneProcess() {
        assertThatThrownBy(() -> environment("all")).hasMessageContaining("launch");
        settings.put("emu.server-id", "3");
        assertThatThrownBy(() -> environment("game")).hasMessageContaining("No server 3");
    }

    @ParameterizedTest
    @CsvSource({
        "id, 4007, has the id of another server",
        "id, 0, needs an id above 0",
        "port, 5555, already taken",
        "port, 450, already taken",
        "port, 70000, invalid port",
        "save.schema, '', has the save of another server",
        "save.schema, Bad-Name, invalid schema",
        "save.schema, common, the schema of the accounts",
        "save.url, jdbc:sqlite:x.db, both a save url and a save schema",
    })
    void aConflictIsRefusedAtStartup(String name, String value, String problem) {
        settings.put("emu.servers[1]." + name, value);
        assertThatThrownBy(() -> environment("migration")).hasMessageContaining(problem);
    }

    @Test
    void theIdAndThePortAreRequired() {
        settings.remove("emu.servers[1].port");
        assertThatThrownBy(() -> environment("migration")).hasMessageContaining("Server 22")
                .hasMessageContaining("needs a port");
        settings.remove("emu.servers[1].id");
        assertThatThrownBy(() -> environment("migration")).hasMessageContaining("needs an id");
    }

    @Test
    void aMisspelledSettingOfAServerIsRefusedAtStartup() {
        settings.put("emu.servers[1].nmae", "Rapide");
        assertThatThrownBy(() -> environment("migration")).hasMessageContaining("emu.servers");
    }

    @ParameterizedTest
    @CsvSource({"fights.drop-rates, 2", "world.client-maps, x", "fights.drop-rate, many"})
    void aMisspelledRuleIsRefusedAtStartup(String rule, String value) {
        settings.put("emu.servers[1].rules." + rule, value);
        assertThatThrownBy(() -> environment("migration")).rootCause().message().isNotBlank();
        assertThatThrownBy(() -> environment("migration")).hasMessageContaining("emu.servers[1].rules");
    }

    @Test
    void aSchemaNeedsPostgresql() {
        settings.put("spring.datasource.url", "jdbc:sqlite:./data/save.db");
        assertThatThrownBy(() -> environment("migration")).hasMessageContaining("needs PostgreSQL");
    }
}
