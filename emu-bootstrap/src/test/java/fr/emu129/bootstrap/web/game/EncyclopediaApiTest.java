package fr.emu129.bootstrap.web.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.ItemSummary;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.MonsterSummary;
import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** L'encyclopédie du site, sur l'application assemblée (vraie base monde, vrais fichiers lang) et en vrai HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "emu.login.port=0",
    "emu.game.port=0",
})
class EncyclopediaApiTest {

    @TempDir
    static Path databaseDirectory;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + databaseDirectory.resolve("test.db") + "?foreign_keys=true");
        registry.add("emu.world.database.url", () -> "jdbc:sqlite:" + databaseDirectory.resolve("world.db"));
    }

    @Autowired
    private BrowseEncyclopediaUseCase encyclopedia;
    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void anyoneBrowsesMonstersItemsAndSetsWithoutLoggingIn() throws Exception {
        HttpResponse<String> monsters = get("/api/encyclopedia/monsters?q=bouftou");
        assertThat(monsters.statusCode()).isEqualTo(200);
        assertThat(monsters.headers().firstValue("Cache-Control")).hasValueSatisfying(value ->
                assertThat(value).contains("public"));
        assertThat(monsters.body()).contains("\"name\":\"Bouftou\"").contains("\"family\":\"Bouftous\"");

        HttpResponse<String> gobball = get("/api/encyclopedia/monsters/101");
        assertThat(gobball.statusCode()).isEqualTo(200);
        assertThat(gobball.body()).contains("\"grades\":[").contains("\"drops\":[").contains("\"areas\":[");

        HttpResponse<String> hat = get("/api/encyclopedia/items/2411");
        assertThat(hat.statusCode()).isEqualTo(200);
        assertThat(hat.body()).contains("\"set\":{\"id\":1,\"name\":\"Panoplie du Bouftou\",\"image\":\"\"}")
                .contains("\"effects\":[\"");

        HttpResponse<String> set = get("/api/encyclopedia/sets/1");
        assertThat(set.statusCode()).isEqualTo(200);
        assertThat(set.body()).contains("\"bonuses\":[{\"itemCount\":2");

        assertThat(get("/api/encyclopedia/items?type=10&page=2").body()).contains("\"page\":2");
        assertThat(get("/api/encyclopedia/filters").body()).contains("\"monsterFamilies\":[")
                .contains("\"category\":\"Équipements\"");
        assertThat(get("/api/encyclopedia/monsters/999999").statusCode()).isEqualTo(404);
        assertThat(get("/api/encyclopedia/sets?q=").body()).contains("\"total\":");
    }

    /** Le site montre une icône neutre pour eux : leur liste ne doit pas s'allonger sans qu'on le voie. */
    @Test
    void onlyAFewItemsAndMonstersHaveNoImage() {
        assertThat(encyclopedia.monsters("", "", 1).results()).isNotEmpty();
        assertThat(withoutImage(page -> encyclopedia.items("", null, 0, 0, page), ItemSummary::image,
                ItemSummary::id)).containsExactlyInAnyOrder(8511, 7057, 10929, 9037, 6657);
        assertThat(withoutImage(page -> encyclopedia.monsters("", "", page), MonsterSummary::image,
                MonsterSummary::id)).containsExactly(151);
    }

    private static <T> List<Integer> withoutImage(IntFunction<Page<T>> pages, Function<T, String> image,
                                                  Function<T, Integer> id) {
        return IntStream.rangeClosed(1, pages.apply(1).pageCount()).mapToObj(pages)
                .flatMap(page -> page.results().stream()).filter(result -> image.apply(result).isEmpty())
                .map(id).toList();
    }
}
