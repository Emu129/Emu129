package fr.emu129.bootstrap.web.encyclopedia;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import fr.emu129.application.port.out.CombatDataRepository;

/** Le réglage emu.drops.all-items, sur l'application assemblée : l'encyclopédie du site et les combats le suivent. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "emu.login.port=0",
    "emu.game.port=0",
    "emu.drops.all-items=true",
})
class AllItemDropsApiTest {

    /** Lorsotheuses : aucun monstre ne les laisse en 1.29. */
    private static final int BOOTS = 6713;
    private static final int WARKO = 745;

    @TempDir
    static Path databaseDirectory;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + databaseDirectory.resolve("test.db") + "?foreign_keys=true");
        registry.add("emu.world.database.url", () -> "jdbc:sqlite:" + databaseDirectory.resolve("world.db"));
    }

    @LocalServerPort
    private int port;

    @Autowired
    private CombatDataRepository combatData;

    @Test
    void theSiteShowsTheAddedDropsAndTheFightsRollThem() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> boots = client.send(HttpRequest.newBuilder(
                    URI.create("http://127.0.0.1:" + port + "/api/encyclopedia/items/" + BOOTS)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());

            assertThat(boots.statusCode()).isEqualTo(200);
            assertThat(boots.body()).contains("\"droppedBy\":[{").contains("Warko Violet");
        }
        assertThat(combatData.findMonsterLoot(WARKO).drops()).anyMatch(drop -> drop.itemTemplateId() == BOOTS);
    }
}
