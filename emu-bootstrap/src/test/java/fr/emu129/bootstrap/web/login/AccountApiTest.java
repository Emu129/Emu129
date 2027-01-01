package fr.emu129.bootstrap.web.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import fr.emu129.application.port.in.guild.AdministerGuildsUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.application.service.character.DeletedCharacters;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;

/** L'API des comptes du site, sur l'application assemblée et en vrai HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "emu.login.port=0",
    "emu.game.port=0",
})
class AccountApiTest {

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
    private AdministerGuildsUseCase administration;

    @Autowired
    private DeletedCharacters deletedCharacters;

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private CharacterRepository characters;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private OgrineLedger ogrines;

    private HttpClient browser() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
    }

    private HttpResponse<String> send(HttpClient client, String method, String path, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (json == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void aGameMasterCreatesAnAccountThatCanThenManageItself() throws Exception {
        HttpClient admin = browser();
        assertThat(send(admin, "GET", "/api/admin/accounts", null).statusCode()).isEqualTo(401);

        HttpResponse<String> wrong = send(admin, "POST", "/api/session",
                "{\"username\":\"admin\",\"password\":\"nope\"}");
        assertThat(wrong.statusCode()).isEqualTo(401);

        HttpResponse<String> login = send(admin, "POST", "/api/session",
                "{\"username\":\"admin\",\"password\":\"admin\"}");
        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(login.body()).contains("\"gameMaster\":true");
        assertThat(login.headers().firstValue("Set-Cookie")).hasValueSatisfying(cookie ->
                assertThat(cookie).contains("HttpOnly").contains("SameSite=Strict").contains("Path=/;"));

        assertThat(send(admin, "GET", "/api/session/game-master", null).statusCode()).isEqualTo(204);
        // chaque visite fait repartir le cookie pour trente jours
        assertThat(send(admin, "GET", "/api/session", null).headers().firstValue("Set-Cookie")).hasValueSatisfying(
                cookie -> assertThat(cookie).startsWith("emu129_session=").contains("Max-Age=2592000"));

        HttpResponse<String> created = send(admin, "POST", "/api/admin/accounts",
                "{\"username\":\"Nouveau\",\"password\":\"motdepasse\",\"nickname\":\"Nouveau\",\"gameMasterLevel\":0}");
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(send(admin, "POST", "/api/admin/accounts",
                "{\"username\":\"nouveau\",\"password\":\"motdepasse\",\"nickname\":\"Autre\"}").body())
                .contains("username_taken");
        assertThat(send(admin, "GET", "/api/admin/accounts", null).body()).contains("\"username\":\"nouveau\"");

        HttpClient player = browser();
        assertThat(send(player, "POST", "/api/session",
                "{\"username\":\"nouveau\",\"password\":\"motdepasse\"}").statusCode()).isEqualTo(200);
        assertThat(send(player, "GET", "/api/account", null).body())
                .contains("\"nickname\":\"Nouveau\"").contains("\"characters\":[]");
        assertThat(send(player, "GET", "/api/admin/accounts", null).statusCode()).isEqualTo(403);
        assertThat(send(player, "GET", "/api/session/game-master", null).statusCode()).isEqualTo(403);
        assertThat(send(browser(), "GET", "/api/session/game-master", null).statusCode()).isEqualTo(401);
        assertThat(send(player, "POST", "/api/account/password",
                "{\"currentPassword\":\"motdepasse\",\"newPassword\":\"autremot\"}").statusCode()).isEqualTo(204);
        assertThat(passwordHasher.matches("autremot",
                accounts.findByUsername(new Username("nouveau")).orElseThrow().passwordHash())).isTrue();

        long id = accounts.findByUsername(new Username("nouveau")).orElseThrow().id().value();
        assertThat(send(admin, "POST", "/api/admin/accounts/" + id + "/banned", "{\"banned\":true}").statusCode())
                .isEqualTo(204);
        // banni : la session du joueur ne vaut plus rien, et il ne peut plus se reconnecter
        assertThat(send(player, "GET", "/api/account", null).statusCode()).isEqualTo(401);
        assertThat(send(player, "POST", "/api/session",
                "{\"username\":\"nouveau\",\"password\":\"autremot\"}").body()).contains("banned");

        // un ancien cookie sur /api, envoyé avant le bon, ne fait pas perdre la session
        String token = login.headers().allValues("Set-Cookie").get(0).replaceAll("^emu129_session=([^;]+);.*$", "$1");
        HttpResponse<String> withLegacyCookie = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + "/api/session/game-master"))
                .header("Cookie", "emu129_session=stale; emu129_session=" + token).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(withLegacyCookie.statusCode()).isEqualTo(204);

        assertThat(send(admin, "DELETE", "/api/session", null).statusCode()).isEqualTo(204);
        assertThat(send(admin, "GET", "/api/session", null).statusCode()).isEqualTo(401);
    }

    @Test
    void aSignedInPlayerGetsASingleUseTokenForTheBrowserGame() throws Exception {
        assertThat(send(browser(), "POST", "/api/session/play-token", null).statusCode()).isEqualTo(401);

        HttpClient player = browser();
        assertThat(send(player, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}")
                .statusCode()).isEqualTo(200);
        HttpResponse<String> first = send(player, "POST", "/api/session/play-token", null);
        assertThat(first.statusCode()).isEqualTo(200);
        assertThat(first.body()).contains("\"username\":\"admin\"").containsPattern("\"token\":\"~[a-z0-9]{24}\"");
        // chaque appel donne un nouveau jeton
        assertThat(send(player, "POST", "/api/session/play-token", null).body()).isNotEqualTo(first.body());
    }

    @Test
    void aPlayerBuysTheVipSubscriptionWithOgrines() throws Exception {
        assertThat(send(browser(), "GET", "/api/shop", null).body())
                .startsWith("{\"vip\":[{\"id\":\"week\",\"label\":\"1 semaine\",\"price\":300}")
                .contains("{\"id\":\"half-year\",\"label\":\"6 mois\",\"price\":5000}");
        assertThat(send(browser(), "GET", "/api/account/ogrines", null).statusCode()).isEqualTo(401);
        assertThat(send(browser(), "POST", "/api/shop/vip/week", null).statusCode()).isEqualTo(401);

        AccountId id = accounts.add(new AccountDraft(new Username("abonnee"), passwordHasher.hash("abonnee"), "Abonnee",
                new SecretChallenge("", ""), 0)).id();
        HttpClient player = browser();
        send(player, "POST", "/api/session", "{\"username\":\"abonnee\",\"password\":\"abonnee\"}");
        assertThat(send(player, "GET", "/api/account/ogrines", null).body()).isEqualTo(
                "{\"balance\":0,\"vip\":{\"active\":false,\"remainingMillis\":0},\"movements\":[]}");
        assertThat(send(player, "POST", "/api/shop/vip/week", null).body()).contains("not_enough_ogrines");

        ogrines.record(id, new OgrineMovement(Instant.now(), 350, OgrineReason.VIP, "Départ"));
        assertThat(send(player, "POST", "/api/shop/vip/decade", null).body()).contains("not_for_sale");
        assertThat(send(player, "POST", "/api/shop/vip/week", null).body()).startsWith("{\"balance\":50,\"expiresAt\":\"");
        assertThat(send(player, "GET", "/api/account/ogrines", null).body()).contains("\"balance\":50")
                .contains("\"active\":true").contains("\"amount\":-300,\"reason\":\"VIP\",\"detail\":\"1 semaine\"");

        HttpClient admin = browser();
        send(admin, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        assertThat(send(admin, "POST", "/api/shop/vip/week", null).body()).contains("already_unlimited");
    }

    @Test
    void theUplauncherStaysLoggedInWithItsKey() throws Exception {
        HttpClient admin = browser();
        send(admin, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        String playToken = send(admin, "POST", "/api/session/play-token", null).body();

        assertThat(send(browser(), "POST", "/api/launcher/login", "{\"username\":\"admin\",\"token\":\"~no\"}")
                .statusCode()).isEqualTo(401);
        HttpResponse<String> login = send(browser(), "POST", "/api/launcher/login", playToken);
        assertThat(login.statusCode()).isEqualTo(200);
        String key = login.body().replaceAll("^.*\"key\":\"([^\"]+)\".*$", "$1");

        HttpResponse<String> access = sendWithKey("POST", "/api/launcher/play-token", key);
        assertThat(access.statusCode()).isEqualTo(200);
        assertThat(access.body()).contains("\"username\":\"admin\"")
                .containsPattern("\"token\":\"~[a-z0-9]{24}\"");
        assertThat(send(browser(), "POST", "/api/launcher/play-token", null).statusCode()).isEqualTo(401);

        assertThat(sendWithKey("DELETE", "/api/launcher/login", key).statusCode()).isEqualTo(204);
        assertThat(sendWithKey("POST", "/api/launcher/play-token", key).statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> sendWithKey(String method, String path, String key) throws Exception {
        return browser().send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Authorization", "Bearer " + key)
                .method(method, HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
    }

    private long character(String name) {
        return characters.add(new CharacterDraft(accounts.findByUsername(new Username("admin")).orElseThrow().id(),
                new CharacterName(name), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT,
                Kamas.ZERO, new MapPosition(7411, 311))).id().value();
    }

    @Test
    void aGameMasterGivesAndWithdrawsOgrines() throws Exception {
        HttpClient admin = browser();
        send(admin, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        send(admin, "POST", "/api/admin/accounts",
                "{\"username\":\"laureat\",\"password\":\"motdepasse\",\"nickname\":\"Laureat\",\"gameMasterLevel\":0}");
        HttpClient player = browser();
        send(player, "POST", "/api/session", "{\"username\":\"laureat\",\"password\":\"motdepasse\"}");
        String path = "/api/admin/accounts/" + accounts.findByUsername(new Username("laureat")).orElseThrow().id()
                .value() + "/ogrines";
        String gift = "{\"amount\":500,\"motive\":\"Concours\"}";

        assertThat(send(browser(), "POST", path, gift).statusCode()).isEqualTo(401);
        assertThat(send(player, "POST", path, gift).statusCode()).isEqualTo(403);
        assertThat(send(player, "GET", path, null).statusCode()).isEqualTo(403);

        assertThat(send(admin, "POST", path, gift).body()).isEqualTo("{\"balance\":500}");
        assertThat(send(admin, "POST", path, "{\"amount\":-501,\"motive\":\"Erreur\"}"))
                .satisfies(refused -> assertThat(refused.statusCode()).isEqualTo(409))
                .satisfies(refused -> assertThat(refused.body()).contains("balance_too_low"));
        assertThat(send(admin, "POST", path, "{\"motive\":\"Erreur\"}").body()).contains("invalid_ogrine_amount");
        assertThat(send(admin, "POST", path, "{\"amount\":1}").body()).contains("invalid_motive");
        assertThat(send(admin, "POST", "/api/admin/accounts/999999/ogrines", gift).statusCode()).isEqualTo(404);
        assertThat(send(admin, "GET", "/api/admin/accounts/999999/ogrines", null).statusCode()).isEqualTo(404);

        assertThat(send(admin, "GET", path, null).body()).startsWith("{\"balance\":500,")
                .contains("\"amount\":500,\"reason\":\"ADMINISTRATION\",\"detail\":\"Concours\",\"author\":\"admin\"");
        // le joueur voit le don, pas qui l'a fait
        assertThat(send(player, "GET", "/api/account/ogrines", null).body()).contains("Concours")
                .doesNotContain("author").doesNotContain("admin\"");
    }

    @Test
    void aPlayerBuysANewLifeForItsCharacter() throws Exception {
        character("Chrysalide");
        HttpClient player = browser();
        String services = "/api/account/characters/services";
        String purchase = "/api/account/characters/chrysalide/services/";
        assertThat(send(player, "GET", services, null).statusCode()).isEqualTo(401);
        assertThat(send(player, "POST", purchase + "gender", "{}").statusCode()).isEqualTo(401);
        send(player, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        assertThat(send(player, "GET", services, null).body())
                .contains("\"prices\":{\"name\":500,\"gender\":500,\"colors\":300,\"new-life\":1000,\"breed\":2000}")
                .contains("{\"name\":\"Chrysalide\",\"breed\":8,\"gender\":0,\"colors\":[-1,-1,-1]}");

        ogrines.record(accounts.findByUsername(new Username("admin")).orElseThrow().id(),
                new OgrineMovement(Instant.now(), 5000, OgrineReason.WHEEL, ""));
        assertThat(send(player, "POST", purchase + "wings", "{}").body()).contains("not_for_sale");
        assertThat(send(player, "POST", purchase + "colors", "{\"colors\":[1,2]}").body()).contains("invalid_colors");
        assertThat(send(player, "POST", purchase + "name", "{\"newName\":\"x\"}").body()).contains("invalid_name");
        assertThat(send(player, "POST", purchase + "name", "{\"newName\":\"chrysalide\"}").body())
                .contains("name_taken");
        assertThat(send(player, "POST", "/api/account/characters/personne/services/gender", "{}").statusCode())
                .isEqualTo(404);

        assertThat(send(player, "POST", purchase + "breed", "{\"breed\":8}").body()).contains("invalid_breed");
        assertThat(send(player, "POST", purchase + "breed", "{\"breed\":9}").body())
                .startsWith("{\"name\":\"Chrysalide\",\"balance\":");

        assertThat(send(player, "POST", purchase + "new-life",
                "{\"newName\":\"papillon\",\"colors\":[16711680,-1,255]}").body())
                .startsWith("{\"name\":\"Papillon\",\"balance\":");
        assertThat(send(player, "GET", services, null).body())
                .contains("{\"name\":\"Papillon\",\"breed\":9,\"gender\":1,\"colors\":[16711680,-1,255]}")
                .doesNotContain("Chrysalide");
    }

    @Test
    void aPlayerBuysAnotherCharacterSlot() throws Exception {
        String slots = "/api/account/characters/slots";
        HttpClient player = browser();
        assertThat(send(player, "GET", slots, null).statusCode()).isEqualTo(401);
        assertThat(send(player, "POST", slots, null).statusCode()).isEqualTo(401);
        send(player, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        ogrines.record(accounts.findByUsername(new Username("admin")).orElseThrow().id(),
                new OgrineMovement(Instant.now(), 6000, OgrineReason.WHEEL, ""));

        assertThat(send(player, "GET", slots, null).body())
                .isEqualTo("{\"price\":1000,\"slots\":5,\"bought\":0,\"most\":5}");
        for (int slot = 1; slot <= 5; slot++) {
            assertThat(send(player, "POST", slots, null).body()).startsWith("{\"balance\":");
        }
        assertThat(send(player, "GET", slots, null).body()).contains("\"slots\":10,\"bought\":5");
        assertThat(send(player, "POST", slots, null).body()).contains("no_more_slots");
    }

    @Test
    void aGuildLeaderBuysAnotherNameForItsGuild() throws Exception {
        long leader = character("Meneuse");
        String guilds = "/api/account/characters/guilds";
        HttpClient player = browser();
        assertThat(send(player, "GET", guilds, null).statusCode()).isEqualTo(401);
        assertThat(send(player, "POST", guilds, "{}").statusCode()).isEqualTo(401);
        send(player, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        administration.found("Les Piou", new CharacterId(leader));
        ogrines.record(accounts.findByUsername(new Username("admin")).orElseThrow().id(),
                new OgrineMovement(Instant.now(), 1000, OgrineReason.WHEEL, ""));

        assertThat(send(player, "GET", guilds, null).body())
                .isEqualTo("{\"price\":1000,\"guilds\":[{\"guild\":\"Les Piou\",\"leader\":\"Meneuse\"}]}");
        assertThat(send(player, "POST", guilds, "{\"leader\":\"Personne\",\"newName\":\"Les Tofus\"}").statusCode())
                .isEqualTo(404);
        assertThat(send(player, "POST", guilds, "{\"leader\":\"Meneuse\",\"newName\":\"x\"}").statusCode())
                .isEqualTo(400);
        assertThat(send(player, "POST", guilds, "{\"leader\":\"Meneuse\",\"newName\":\"Les Tofus\"}").body())
                .startsWith("{\"balance\":");
        assertThat(send(player, "GET", guilds, null).body()).contains("Les Tofus");
    }

    @Test
    void aPlayerBringsADeletedCharacterBack() throws Exception {
        AccountId owner = accounts.findByUsername(new Username("admin")).orElseThrow().id();
        CharacterId id = new CharacterId(character("Revenante"));
        String path = "/api/account/characters/deleted";
        HttpClient player = browser();
        assertThat(send(player, "GET", path, null).statusCode()).isEqualTo(401);
        assertThat(send(player, "POST", path, "{\"id\":1}").statusCode()).isEqualTo(401);
        send(player, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        ogrines.record(owner, new OgrineMovement(Instant.now(), 500, OgrineReason.WHEEL, ""));
        deletedCharacters.delete(id);

        assertThat(send(player, "GET", path, null).body()).startsWith("{\"price\":500,\"characters\":[{\"id\":"
                + id.value() + ",\"name\":\"Revenante\",\"breed\":8,\"level\":1,\"until\":\"20")
                .contains("\"nameTaken\":false");
        assertThat(send(player, "POST", path, "{\"id\":0}").statusCode()).isEqualTo(404);
        assertThat(send(player, "POST", path, "{\"id\":" + id.value() + ",\"newName\":\"\"}").body())
                .startsWith("{\"balance\":");
        assertThat(characters.findById(id)).isPresent();
        assertThat(send(player, "GET", path, null).body()).isEqualTo("{\"price\":500,\"characters\":[]}");
        characters.remove(id);
    }

    @Test
    void aPlayerGivesACharacterToAnotherAccount() throws Exception {
        String path = "/api/account/characters/transfers";
        long id = character("Voyageuse");
        HttpClient giver = browser();
        assertThat(send(giver, "GET", path, null).statusCode()).isEqualTo(401);
        assertThat(send(giver, "POST", path, "{}").statusCode()).isEqualTo(401);
        assertThat(send(giver, "POST", path + "/1/accept", null).statusCode()).isEqualTo(401);
        send(giver, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        send(giver, "POST", "/api/admin/accounts",
                "{\"username\":\"heritier\",\"password\":\"motdepasse\",\"nickname\":\"Heritier\",\"gameMasterLevel\":0}");
        HttpClient receiver = browser();
        send(receiver, "POST", "/api/session", "{\"username\":\"heritier\",\"password\":\"motdepasse\"}");
        ogrines.record(accounts.findByUsername(new Username("admin")).orElseThrow().id(),
                new OgrineMovement(Instant.now(), 1500, OgrineReason.WHEEL, ""));
        String order = "{\"character\":\"Voyageuse\",\"receiver\":\"Heritier\"}";
        String row = "{\"id\":" + id + ",\"name\":\"Voyageuse\",\"breed\":8,\"level\":1,\"other\":";

        assertThat(send(giver, "POST", path, order.replace("Heritier", "Nul")).statusCode()).isEqualTo(404);
        assertThat(send(giver, "POST", path, order).body()).startsWith("{\"balance\":");
        assertThat(send(giver, "GET", path, null).body()).contains("\"sent\":[" + row + "\"Heritier\"}]");
        assertThat(send(giver, "POST", path + "/" + id + "/give-up", null).statusCode()).isEqualTo(200);
        assertThat(send(receiver, "POST", path + "/" + id + "/accept", null).statusCode()).isEqualTo(404);
        send(giver, "POST", path, order);
        assertThat(send(receiver, "GET", path, null).body()).startsWith("{\"price\":1500,\"characters\":[],\"sent\":[]")
                .contains("\"received\":[" + row);
        assertThat(send(receiver, "POST", path + "/" + id + "/accept", null).statusCode()).isEqualTo(200);
        assertThat(send(receiver, "GET", path, null).body()).contains("\"characters\":[\"Voyageuse\"]");
    }

    @Test
    void theWheelTurnsOnceADay() throws Exception {
        HttpClient player = browser();
        assertThat(send(player, "GET", "/api/wheel", null).body())
                .startsWith("{\"prizes\":[{\"ogrines\":10,\"chance\":40},").endsWith("{\"ogrines\":1000,\"chance\":1}]}");
        assertThat(send(player, "GET", "/api/account/wheel", null).statusCode()).isEqualTo(401);
        assertThat(send(player, "POST", "/api/account/wheel", null).statusCode()).isEqualTo(401);

        send(player, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        assertThat(send(player, "GET", "/api/account/wheel", null).body()).isEqualTo("{\"waitMillis\":0}");
        assertThat(send(player, "POST", "/api/account/wheel", null).body())
                .matches("\\{\"ogrines\":\\d+,\"balance\":\\d+,\"waitMillis\":[1-9]\\d*}");
        assertThat(send(player, "GET", "/api/account/wheel", null).body()).doesNotContain(":0}");
        HttpResponse<String> again = send(player, "POST", "/api/account/wheel", null);
        assertThat(again.statusCode()).isEqualTo(409);
        assertThat(again.body()).contains("already_spun");
    }

    @Test
    void aGameMasterManagesGuildsAndCharacters() throws Exception {
        assertThat(send(browser(), "GET", "/api/admin/guilds", null).statusCode()).isEqualTo(401);
        assertThat(send(browser(), "GET", "/api/admin/characters", null).statusCode()).isEqualTo(401);
        HttpClient admin = browser();
        send(admin, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        long leader = character("Fondateur");
        long recruit = character("Recrue");

        assertThat(send(admin, "POST", "/api/admin/guilds", "{\"name\":\"Les Bouftous\",\"leader\":\"personne\"}")
                .body()).contains("character_not_found");
        assertThat(send(admin, "POST", "/api/admin/guilds",
                "{\"name\":\"Les Bouftous\",\"leader\":\"fondateur\"}").statusCode()).isEqualTo(204);
        String created = send(admin, "GET", "/api/admin/guilds", null).body();
        assertThat(created).contains("\"name\":\"Les Bouftous\"").contains("\"leader\":true");
        String guild = "/api/admin/guilds/" + created.replaceAll("^\\[\\{\"id\":(\\d+).*$", "$1");

        assertThat(send(admin, "POST", guild + "/members", "{\"character\":\"Recrue\"}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "POST", "/api/admin/guilds/members/" + leader + "/rank", "{\"rank\":3}").body())
                .contains("leader_stays");
        assertThat(send(admin, "POST", "/api/admin/guilds/members/" + recruit + "/rank", "{\"rank\":3}")
                .statusCode()).isEqualTo(204);
        assertThat(send(admin, "POST", "/api/admin/guilds/members/" + recruit + "/rights", "{\"all\":true}")
                .statusCode()).isEqualTo(204);
        assertThat(send(admin, "POST", guild + "/level", "{\"level\":20}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "POST", guild + "/size-waiver", "{\"waived\":true}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "POST", guild + "/name", "{\"name\":\"Les Larves\"}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "GET", "/api/admin/guilds", null).body()).contains("\"name\":\"Les Larves\"")
                .contains("\"level\":20").contains("\"sizeWaived\":true")
                .contains("\"rank\":3,\"leader\":false,\"allRights\":true");

        String character = "/api/admin/characters/" + recruit;
        assertThat(send(admin, "POST", character + "/grade", "{\"grade\":4}").body()).contains("neutral");
        assertThat(send(admin, "POST", character + "/alignment", "{\"alignment\":9}").statusCode()).isEqualTo(400);
        assertThat(send(admin, "POST", character + "/alignment", "{\"alignment\":1}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "POST", character + "/grade", "{\"grade\":4}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "POST", character + "/level", "{\"level\":60}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "GET", "/api/admin/characters", null).body()).contains(
                "\"level\":60,\"alignment\":1,\"grade\":4,\"honour\":3000,\"guild\":\"Les Larves\"");

        assertThat(send(admin, "DELETE", "/api/admin/guilds/members/" + leader, null).statusCode()).isEqualTo(204);
        assertThat(send(admin, "DELETE", guild, null).statusCode()).isEqualTo(204);
        assertThat(send(admin, "GET", "/api/admin/guilds", null).body()).isEqualTo("[]");
        assertThat(send(admin, "DELETE", guild, null).statusCode()).isEqualTo(404);
    }

    @Test
    void aGameMasterSetsUpTheBots() throws Exception {
        assertThat(send(browser(), "GET", "/api/admin/bots", null).statusCode()).isEqualTo(401);
        HttpClient admin = browser();
        send(admin, "POST", "/api/session", "{\"username\":\"admin\",\"password\":\"admin\"}");
        assertThat(send(admin, "GET", "/api/admin/bots", null).body())
                .contains("\"settings\":{\"enabled\":false,\"mode\":\"FIXED\"")
                .contains("{\"id\":\"BRAKMAR\",\"label\":\"Brâkmar\"}").contains("\"online\":0,\"target\":0");

        String hours = String.join(",", Collections.nCopies(24, "100"));
        String settings = "{\"enabled\":%s,\"mode\":\"RATIO\",\"count\":5,\"percent\":150,\"cap\":%d,\"hours\":["
                + hours + "],\"zones\":{\"ASTRUB\":80,\"BONTA\":0},\"activities\":{\"STROLL\":100},\"minLevel\":5,"
                + "\"maxLevel\":50,\"breeds\":[8,9],\"countedOnline\":true%s}";
        assertThat(send(admin, "POST", "/api/admin/bots", settings.formatted(false, -1, "")).body())
                .contains("bots_invalid_population");
        assertThat(send(admin, "POST", "/api/admin/bots", "{\"enabled\":true}").statusCode()).isEqualTo(400);
        assertThat(send(admin, "POST", "/api/admin/bots", settings.formatted(false, 30,
                ",\"watching\":true,\"journalSize\":50,\"reporting\":false,\"dailyReports\":3,"
                        + "\"fromStart\":false,\"experiencePercent\":40,\"groupPercent\":35,\"followers\":4,"
                        + "\"geared\":true,\"towerPercent\":30"))
                .statusCode()).isEqualTo(204);
        assertThat(send(admin, "POST", "/api/admin/bots", settings.formatted(false, 30, "")).statusCode())
                .as("an older site says nothing of it").isEqualTo(204);
        assertThat(send(admin, "POST", "/api/admin/bots", settings.formatted(false, 30, ",\"journalSize\":5")).body())
                .contains("bots_invalid_watch");
        assertThat(send(admin, "GET", "/api/admin/bots", null).body()).contains("\"mode\":\"RATIO\"")
                .contains("\"percent\":150,\"cap\":30").contains("\"zones\":{\"ASTRUB\":80}")
                .contains("\"breeds\":[8,9],\"countedOnline\":true")
                .contains("\"watching\":true,\"journalSize\":50,\"reporting\":false,\"dailyReports\":3")
                .contains("\"fromStart\":false,\"experiencePercent\":40,\"groupPercent\":35,\"followers\":4,"
                        + "\"geared\":true,\"towerPercent\":30")
                .contains("\"tower\":\"\"")
                .contains("\"levels\":[]")
                .contains("\"canReport\":false");
        assertThat(send(browser(), "GET", "/api/admin/bots/anomalies", null).statusCode()).isEqualTo(401);
        assertThat(send(browser(), "GET", "/api/admin/bots/journal?name=Ruby", null).statusCode()).isEqualTo(401);
        assertThat(send(admin, "GET", "/api/admin/bots/journal?name=Ruby", null).body()).isEqualTo("[]");
        assertThat(send(admin, "POST", "/api/admin/bots/anomalies/forget", null).statusCode()).isEqualTo(204);
        assertThat(send(admin, "GET", "/api/admin/bots/anomalies", null).body()).isEqualTo("[]");

        assertThat(send(admin, "POST", "/api/admin/bots/switch", "{\"enabled\":true}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "GET", "/api/admin/bots", null).body()).contains("\"enabled\":true");
        assertThat(send(admin, "POST", "/api/admin/bots/switch", "{\"enabled\":false}").statusCode()).isEqualTo(204);
        assertThat(send(admin, "GET", "/api/admin/bots", null).body()).contains("\"enabled\":false");
        assertThat(send(browser(), "POST", "/api/admin/bots/renew", null).statusCode()).isEqualTo(401);
        assertThat(send(admin, "POST", "/api/admin/bots/renew", null).statusCode()).isEqualTo(204);
        assertThat(send(admin, "GET", "/api/admin/bots", null).body()).contains("\"population\":0");
    }
}
