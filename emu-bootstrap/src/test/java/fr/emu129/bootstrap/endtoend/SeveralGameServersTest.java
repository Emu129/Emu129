package fr.emu129.bootstrap.endtoend;

import static fr.emu129.bootstrap.endtoend.EndToEndTest.readUntilPrefix;
import static fr.emu129.bootstrap.endtoend.QuestPlaythroughTest.fightFrom;
import static fr.emu129.bootstrap.endtoend.QuestPlaythroughTest.goTo;
import static fr.emu129.bootstrap.endtoend.QuestPlaythroughTest.isFinished;
import static fr.emu129.bootstrap.endtoend.QuestPlaythroughTest.leave;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.atIndex;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ServiceLoader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.ClassStatueRepository;
import fr.emu129.application.port.out.GameTicketIssuer;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.service.character.ClassPlaces;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.bootstrap.Emu129Application;
import fr.emu129.bootstrap.TestPorts;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.ServersLifecycle;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.infrastructure.lang.LangSource;
import fr.emu129.plugin.api.GamePlugin;

/** Deux serveurs de jeu déclarés : mêmes comptes et même monde, mais chacun ses joueurs et ses règles. */
@Tag("e2e")
class SeveralGameServersTest {

    /** Les cartes des 42 étages de la Tour des défis, dans l'ordre. */
    private static final List<Integer> TOWER_FLOORS = List.of(6887, 12093, 10939, 6892, 9197, 11994, 6880, 12240,
            10963, 12255, 12209, 10962, 12242, 12230, 12251, 11877, 10984, 11992, 6909, 8298, 12220, 10983, 11981,
            12246, 12211, 12243, 6921, 12249, 12244, 11993, 12257, 12212, 12253, 10967, 10985, 12256, 10968, 12245,
            12219, 11980, 6174, 12241);

    private static final String BREAD = "468";
    private static final String BREAD_TYPE = "33";
    private static final String SEASON = "parchomancy";
    private static final String ACCOUNTS_SCHEMA = "several_accounts";
    private static final String HEROIC_SCHEMA = "several_heroic";

    @TempDir
    private static Path directory;

    private static int classicLinkPort;
    private static int heroicLinkPort;
    private static ConfigurableApplicationContext classic;
    private static ConfigurableApplicationContext heroic;

    @BeforeAll
    static void startBothServers() throws IOException {
        dropSchemas();
        if (EndToEndTest.onPostgresql()) {
            EndToEndTest.database("test.db").execute("CREATE SCHEMA " + ACCOUNTS_SCHEMA);
        }
        start("migration", "--spring.main.web-application-type=none",
                "--emu.launch-plan=" + directory.resolve("plan.txt")).close();
        classicLinkPort = TestPorts.free();
        classic = start("game", "--emu.server-id=1", "--emu.game.link-port=" + classicLinkPort);
        heroicLinkPort = TestPorts.free();
        heroic = start("game", "--emu.server-id=2", "--emu.game.link-port=" + heroicLinkPort);
    }

    @AfterAll
    static void stopBothServers() {
        classic.close();
        heroic.close();
        dropSchemas();
    }

    private static void dropSchemas() {
        if (EndToEndTest.onPostgresql()) {
            for (String schema : List.of(ACCOUNTS_SCHEMA, HEROIC_SCHEMA)) {
                EndToEndTest.database("test.db").execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }

    private static ConfigurableApplicationContext start(String role, String... settings) {
        List<String> arguments = new ArrayList<>(List.of(
                "--emu.role=" + role,
                "--server.port=0",
                "--emu.network.link-secret=test-several",
                "--emu.zaaps.known-from-start=true",
                "--emu.characters.start-kamas=1000000",
                "--emu.characters.start-map-id=7411",
                "--emu.characters.start-cell-id=311",
                "--emu.servers[0].id=1",
                "--emu.servers[0].name=Classique",
                "--emu.servers[0].port=0",
                "--emu.servers[1].id=2",
                "--emu.servers[1].name=Rapide",
                "--emu.servers[1].port=0",
                "--emu.servers[1].type=temporis",
                "--emu.servers[1].rules.fights.experience-rate=3",
                "--emu.servers[1].rules.drops.all-items=true",
                "--emu.servers[1].rules.characters.start-level=60",
                // Là, chaque classe commence à sa statue.
                "--emu.servers[1].rules.characters.start-map-id=0",
                "--emu.servers[1].rules.characters.spell-points-per-level=0",
                "--emu.servers[1].rules.plugins.enabled[0]=" + SEASON));
        if (EndToEndTest.onPostgresql()) {
            String postgresql = System.getenv("EMU_TEST_POSTGRESQL_URL");
            arguments.add("--spring.datasource.url=" + postgresql + "/emu129?currentSchema=" + ACCOUNTS_SCHEMA);
            arguments.add("--emu.world.database.url=" + postgresql + "/emu129_world");
            arguments.add("--emu.servers[1].save.schema=" + HEROIC_SCHEMA);
        } else {
            arguments.add("--spring.datasource.url=jdbc:sqlite:" + directory.resolve("save.db")
                    + "?foreign_keys=true&transaction_mode=IMMEDIATE&busy_timeout=10000");
            arguments.add("--emu.world.database.url=jdbc:sqlite:" + directory.resolve("world.db"));
            arguments.add("--emu.servers[1].save.url=jdbc:sqlite:" + directory.resolve("heroic.db"));
        }
        arguments.addAll(List.of(settings));
        return new SpringApplicationBuilder(Emu129Application.class).run(arguments.toArray(String[]::new));
    }

    @Test
    void theLauncherLearnsWhichServersToStart() throws Exception {
        assertThat(Files.readAllLines(directory.resolve("plan.txt"))).containsExactly("1", "2");
    }

    @Test
    void eachServerHasItsOwnNameAndRules() throws Exception {
        assertThat(classic.getBean(EmuProperties.class).server().name()).isEqualTo("Classique");
        assertThat(heroic.getBean(EmuProperties.class).server().name()).isEqualTo("Rapide");
        assertThat(classic.getBean(ServerRules.class).fights().experience()).isEqualTo(1);
        assertThat(heroic.getBean(ServerRules.class).fights().experience()).isEqualTo(3);

        AccountId account = account("regles");
        try (FakeClient slow = join(classic, account); FakeClient fast = join(heroic, account)) {
            assertThat(created(slow, "Regles")).contains(";Regles;1;");
            assertThat(created(fast, "Regles")).contains(";Regles;60;");
        }
    }

    @Test
    void charactersGuildsAndAuctionsStayOnTheirServer() throws Exception {
        AccountId founder = account("fondateur");
        AccountId visitor = account("visiteur");
        try (TestPlayer here = play(classic, founder, "Fondateur")) {
            try (FakeClient there = join(heroic, founder)) {
                there.send("AL");
                assertThat(readUntilPrefix(there, "ALK")).doesNotContain("Fondateur");
            }
            GuildJourneyTest.foundGuildFromAnywhere(here);
            here.command("ITEM " + BREAD + " 20");
            here.client().send("ER10|" + AuctionJourneyTest.goToMarket(here));
            readUntilPrefix(here.client(), "EL");
            here.client().send("EMO+" + itemOf(here) + "|2|1000");
            readUntilPrefix(here.client(), "EmK+");
            here.client().send("EV");
            assertThat(breadOnSale(here)).isEqualTo("EHL33|" + BREAD);

            // Le même nom de guilde est libre sur l'autre serveur, et son hôtel de vente est vide.
            try (TestPlayer there = play(heroic, visitor, "Fondateur")) {
                GuildJourneyTest.foundGuildFromAnywhere(there);
                assertThat(breadOnSale(there)).isEqualTo("EHL33|");
            }
        }
    }

    /** EMU129-318 : le bestiaire est commun aux deux serveurs, chacun dit au client quels butins y montrer. */
    @Test
    void eachServerTellsWhichDropsTheBestiaryShows() throws Exception {
        assertThat(dropsAnnouncedBy(classic, account("sobre"), "Sobre")).isEqualTo("Ai0");
        assertThat(dropsAnnouncedBy(heroic, account("genereux"), "Genereux")).isEqualTo("Ai1");
    }

    /** EMU129-295 : la saison ne se voit que sur son serveur. */
    @Test
    void onlyTheServerOfTheSeasonAnnouncesIt() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");

        assertThat(packetsOnEntry(classic, account("ordinaire"), "Ordinaire")).noneMatch(packet ->
                packet.startsWith("tC") || packet.startsWith("tI"));
        assertThat(packetsOnEntry(heroic, account("saisonnier"), "Saisonnier")).containsSubsequence("tC", "tI");
    }

    /** EMU129-295 : cinquante-neuf niveaux gagnés, sans un point de sort là où il n'y en a pas. */
    @Test
    void aServerCanGiveNoSpellPoint() throws Exception {
        String sheet = packetsOnEntry(heroic, account("sanspoint"), "Sanspoint").stream()
                .filter(packet -> packet.startsWith("As")).findFirst().orElseThrow();
        assertThat(sheet.split("\\|")).as(sheet).contains("295", atIndex(2)).contains("0", atIndex(3));
    }

    /** EMU129-296 : au niveau 60, les sorts de la saison sont au rang 2 ; ailleurs, le Crâ garde ceux du jeu. */
    @Test
    void theSeasonReplacesTheSpellsOfAClassOnItsServerOnly() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");

        assertThat(spellsOnEntry(heroic, account("archer"), "Archer"))
                .contains("20300~2~", "20301~2~", "20302~2~", "20303~2~", "20304~2~").doesNotContain("161~");
        assertThat(spellsOnEntry(classic, account("archerdujeu"), "Archerdujeu"))
                .contains("161~1~").doesNotContain("2030");
    }

    /** EMU129-301 : de l'arrivée de Lazarus à l'étage 1 vaincu, puis retour au hall par la Clé de Sydre. */
    @Test
    void aNewcomerFollowsLazarusAndDefeatsTheFirstFloorOfTheTower() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");
        int incarnam = 10295;
        int dungeonExit = 10364;
        int hall = 20500;
        int study = 20550;
        int floorKey = 20531;
        int spellScroll = 20600;

        AccountId climber = account("grimpeur");
        try (TestPlayer player = play(heroic, climber, "Grimpeur")) {
            talk(player, goTo(player, incarnam, 329), 20500, 205001);
            player.client().send("DR205001|205101");
            QuestPlaythroughTest.assertAsked(player, 205002, "Lazarus");
            leave(player, 205002, 205103);
            talk(player, goTo(player, incarnam, 329), 20500, 205003);
            leave(player, 205003, 205102);
            goTo(player, dungeonExit, 200);
            talk(player, goTo(player, incarnam, 329), 20500, 205004);
            assertThat(carriedOn(heroic, player, 20506)).as("the key of Sydre").isEqualTo(1);
            assertThat(follow(player, 205004, 205104)).anyMatch(message -> message.startsWith("GDM|3573|"));

            player.client().send("BAITEM " + spellScroll + " 3", "BD");
            player.readThrough("BD");
            assertThat(read(player, spellScroll)).anyMatch(message -> message.startsWith("SL")
                    && message.contains("20200~1~"));
            assertThat(read(player, spellScroll)).anyMatch(message -> message.startsWith("SL")
                    && message.contains("20200~2~"));
            assertThat(carriedOn(heroic, player, spellScroll)).isEqualTo(1);

            talk(player, goTo(player, hall, 389), 20501, 205011);
            player.client().send("DR205011|205111");
            QuestPlaythroughTest.assertAsked(player, 205012, "Lazarus");
            leave(player, 205012, 205102);
            List<String> upstairs = goTo(player, study, 374);
            talk(player, upstairs, 20504, 205041);
            leave(player, 205041, 205102);
            talk(player, goTo(player, hall, 389), 20501, 205013);
            leave(player, 205013, 205102);
            assertThat(carriedOn(heroic, player, floorKey)).isEqualTo(1);

            player.client().send("BAITEM 20500", "BD");
            player.readThrough("BD");
            talk(player, goTo(player, study, 374), 20504, 205041);
            player.client().send("DR205041|205141");
            QuestPlaythroughTest.assertAsked(player, 205042, "Mord");
            leave(player, 205042, 205102);
            assertThat(carriedOn(heroic, player, 20500)).as("Mord keeps the page").isZero();
            assertThat(heroic.getBean(JdbcClient.class).sql("SELECT SUM(quantity) FROM character_items "
                    + "WHERE character_id = ? AND template_id BETWEEN 20600 AND 20699")
                    .params(Long.valueOf(player.id())).query(Integer.class).single()).as("and gives a scroll").isEqualTo(2);

            talk(player, goTo(player, hall, 389), 20502, 205021);
            List<String> floor = follow(player, 205021, 205201);
            assertThat(carriedOn(heroic, player, floorKey)).as("Kirdor keeps the key").isZero();
            talk(player, floor, 20601, 205401);
            fightFrom(player, 205401, 205601, true);
            assertThat(isFinished(player, floorKey)).as("the floor is defeated").isTrue();
            assertThat(carriedOn(heroic, player, 20505)).as("its reward").isEqualTo(30);

            talk(player, goTo(player, incarnam, 329), 20500, 205004);
            leave(player, 205004, 205102);
            goTo(player, 7411, 311);
            player.client().send("OU" + itemOn(heroic, player, 20506) + '|');
            assertThat(readUntilPrefix(player.client(), "GDM")).startsWith("GDM|" + hall + '|');
            assertThat(carriedOn(heroic, player, 20506)).as("the key can be used again").isEqualTo(1);

            player.client().send("BAITEM 20513", "BAITEM 20514", "BD");
            player.readThrough("BD");
            // Un monstre de l'étage en laisse parfois une
            int horns = carriedOn(heroic, player, 20514);
            read(player, 20514);
            assertThat(carriedOn(heroic, player, 20514)).as("a horn nobody hears is kept").isEqualTo(horns);
        }
        try (FakeClient back = join(heroic, climber)) {
            back.send("AL");
            back.send("AS" + readUntilPrefix(back, "ALK").split("\\|")[2].split(";")[0]);
            assertThat(readUntilPrefix(back, "SL")).as("the collection is saved").contains("20200~2~");
        }
    }

    /** Double-clic sur cet objet : tout ce que le serveur répond. */
    private static List<String> read(TestPlayer player, int item) throws Exception {
        player.client().send("OU" + itemOn(heroic, player, item) + '|', "BD");
        return player.readThrough("BD");
    }

    private static long itemOn(ConfigurableApplicationContext server, TestPlayer player, int item) {
        return server.getBean(JdbcClient.class)
                .sql("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?")
                .params(Long.valueOf(player.id()), item).query(Long.class).single();
    }

    /** EMU129-299 : un deck se remplit, se renomme et se retrouve après une reconnexion ; le combat n'a que ses sorts. */
    @Test
    void eachDeckOfTheSeasonIsKept() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");
        AccountId account = account("deckeur");
        try (TestPlayer player = play(heroic, account, "Deckeur")) {
            player.spell(20200, 1).spell(20201, 1);
            player.client().send("YT2|sqm0|20200|14");
            assertThat(readUntilPrefix(player.client(), "SL")).contains("20200~1~o");
            assertThat(readUntilPrefix(player.client(), "YT2|sqm")).isEqualTo("YT2|sqm0|20200,14,0");
            player.client().send("BAITEM 20531", "YT2|spg");
            assertThat(readUntilPrefix(player.client(), "YT2|spg")).isEqualTo("YT2|spgTEMPORIS_2_NAME~TR2_PROGRESS_SPELLS;"
                    + "2;55~TR2_PROGRESS_KEYS;1;42~TR2_PROGRESS_FIGHTS;0;29~TR2_PROGRESS_FLOORS;0;42");
            player.client().send("YT2|twr");
            assertThat(readUntilPrefix(player.client(), "YT2|twr")).isEqualTo("YT2|twr1" + "0".repeat(41));
            player.client().send("YT2|sqe1|Glace");
            assertThat(readUntilPrefix(player.client(), "YT2|sqe")).isEqualTo("YT2|sqeK1|Glace");
            player.client().send("YT2|sql1");
            assertThat(readUntilPrefix(player.client(), "YT2|sqc")).startsWith("YT2|sqc1~0|Deck 1|")
                    .contains("20200,14,0", "~1|Glace|");
        }
        try (FakeClient back = join(heroic, account)) {
            back.send("AL");
            back.send("AS" + readUntilPrefix(back, "ALK").split("\\|")[2].split(";")[0]);
            back.send("GC1");
            assertThat(readUntilPrefix(back, "YT2|sqc")).startsWith("YT2|sqc1~0|Deck 1|")
                    .contains("20200,14,0", "~1|Glace|");
        }
    }

    /** EMU129-348 : chaque classe commence à sa statue, et Lazarus l'y attend. */
    @ParameterizedTest
    @EnumSource
    void eachClassStartsByItsStatueWhereLazarusWaits(Breed breed) throws Exception {
        String name = breed.name().charAt(0) + breed.name().substring(1).toLowerCase(Locale.ROOT) + "neuf";
        try (FakeClient game = join(heroic, account(name.toLowerCase(Locale.ROOT)))) {
            game.send("AA" + name + '|' + breed.id() + "|0|-1|-1|-1");
            readUntilPrefix(game, "AAK");
            game.send("AS" + readUntilPrefix(game, "ALK").split("\\|")[2].split(";")[0]);
            game.send("GC1");
            int statue = heroic.getBean(ClassPlaces.class).start(breed).mapId();
            assertThat(readUntilPrefix(game, "GDM|")).startsWith("GDM|" + statue + '|');
            if (ServiceLoader.load(GamePlugin.class).stream().anyMatch(plugin -> plugin.get().id().equals(SEASON))) {
                game.send("GI");
                List<String> arrival = new ArrayList<>();
                do {
                    arrival.add(game.read());
                } while (!arrival.getLast().startsWith("GDK"));
                assertThat(QuestPlaythroughTest.actorOf(20500, arrival)).isNotEmpty();
            }
        }
    }

    /** EMU129-340 : la clé cachée de l'étage 2, une énigme ratée puis résolue, une offrande incomplète puis entière. */
    @Test
    void aClimberFindsKeysAnswersRiddlesAndBringsWhatTheMasterWants() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");
        try (TestPlayer player = play(heroic, account("enigmes"), "Enigmes")) {
            talk(player, goTo(player, 1907, 255), 20702, 206002);
            leave(player, 206002, 205102);

            player.client().send("BAITEM 20531", "BAITEM 20533", "BAITEM 20534", "BAITEM 384 10", "BAITEM 301 10", "BD");
            player.readThrough("BD");
            talk(player, goTo(player, 10937, 325), 20503, 205031);
            talk(player, follow(player, 205031, 205201), 20601, 205401);
            fightFrom(player, 205401, 205601, true);
            talk(player, goTo(player, 1907, 255), 20702, 206202);
            leave(player, 206202, 206302);
            assertThat(carriedOn(heroic, player, 20532)).as("the key of the second floor").isEqualTo(1);

            talk(player, goTo(player, 10937, 325), 20503, 205031);
            talk(player, follow(player, 205031, 205204), 20604, 205404);
            answer(player, 205404, 205604, 207400);
            List<String> hall = follow(player, 207400, 207401);
            assertThat(isFinished(player, 20534)).as("a wrong answer").isFalse();
            talk(player, hall, 20503, 205031);
            talk(player, follow(player, 205031, 205304), 20604, 205404);
            answer(player, 205404, 205604, 207400);
            answer(player, 207400, 207402, 207410);
            answer(player, 207410, 207411, 207420);
            answer(player, 207420, 207422, 205504);
            assertThat(isFinished(player, 20534)).as("three right answers").isTrue();

            talk(player, follow(player, 205504, 205165), 20503, 205031);
            List<String> bedroom = follow(player, 205031, 205203);
            talk(player, bedroom, 20603, 205403);
            answer(player, 205403, 205603, 206103);
            follow(player, 206103, 205165);
            assertThat(carriedOn(heroic, player, 384)).as("nothing is taken").isEqualTo(10);
            player.client().send("BAITEM 303 5", "BD");
            player.readThrough("BD");
            talk(player, goTo(player, 10937, 325), 20503, 205031);
            talk(player, follow(player, 205031, 205303), 20603, 205403);
            answer(player, 205403, 205603, 205503);
            assertThat(isFinished(player, 20533)).as("the bed is made").isTrue();
            assertThat(carriedOn(heroic, player, 384)).isZero();
        }
    }

    private static void answer(TestPlayer player, int question, int answer, int next) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        QuestPlaythroughTest.assertAsked(player, next, "answer " + answer);
    }

    /** EMU129-303 : le Parcheminier annonce ce qu'il donne, et le Marchand de Dofus dit ses prix. */
    @Test
    void spareScrollsBecomeParchotonsThenGoods() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");
        try (TestPlayer player = play(heroic, account("recycleur"), "Recycleur")) {
            List<String> arrival = goTo(player, 10937, 325);
            player.command("ITEM 20600 6");
            String recycler = QuestPlaythroughTest.actorOf(20507, arrival);
            player.client().send("ER2|" + recycler);
            assertThat(readUntilPrefix(player.client(), "ECK")).isEqualTo("ECK2|" + recycler);
            player.client().send("EMO+" + itemOn(heroic, player, 20600) + "|6");
            assertThat(readUntilPrefix(player.client(), "EmKO+")).startsWith("EmKO+20504|6|20504");
            player.client().send("EK");
            assertThat(readUntilPrefix(player.client(), "EV")).isEqualTo("EVa");
            assertThat(carriedOn(heroic, player, 20600)).isZero();

            talk(player, arrival, 20508, 205081);
            player.client().send("DR205081|205700");
            assertThat(readUntilPrefix(player.client(), "DQ")).startsWith("DQ205750;5|");
            player.client().send("DR205750|205800");
            assertThat(readUntilPrefix(player.client(), "DQ")).startsWith("DQ205082");
            assertThat(carriedOn(heroic, player, 20500)).isEqualTo(1);
            assertThat(carriedOn(heroic, player, 20504)).isEqualTo(1);
            player.client().send("DR205082|205700", "DR205750|205800");
            readUntilPrefix(player.client(), "DQ");
            assertThat(readUntilPrefix(player.client(), "DQ")).as("not enough").startsWith("DQ205083");
            assertThat(carriedOn(heroic, player, 20500)).isEqualTo(1);
        }
    }

    /** EMU129-304 : on adopte une Parchouette, on la fait grandir, et elle rend tout ce qu'elle a mangé. */
    @Test
    void theOwlGrowsWithItsFoodThenGivesItBack() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");
        int owl = 13068;
        int mulberry = 20520;
        String wisdom = "7c#";
        try (TestPlayer player = play(heroic, account("chouette"), "Chouette")) {
            List<String> arrival = goTo(player, 10937, 325);
            player.command("ITEM 20504 40");
            talk(player, arrival, 20509, 205091);
            answer(player, 205091, 205191, 205092);
            assertThat(carriedOn(heroic, player, owl)).isEqualTo(1);
            answer(player, 205092, 205192, 205094);
            player.client().send("DR205094|205711");
            assertThat(readUntilPrefix(player.client(), "DQ")).startsWith("DQ205761;40|");
            answer(player, 205761, 205811, 205095);
            assertThat(carriedOn(heroic, player, mulberry)).isEqualTo(10);
            player.client().send("DV");

            long pet = itemOn(heroic, player, owl);
            player.client().send("OM" + pet + "|8", "OM" + itemOn(heroic, player, mulberry) + "|8");
            assertThat(readUntilPrefix(player.client(), "OCK")).as("ten points").contains(wisdom + "a#");
            assertThat(carriedOn(heroic, player, mulberry)).isZero();

            player.client().send("OU" + pet + '|');
            readUntilPrefix(player.client(), "OAKO");
            assertThat(carriedOn(heroic, player, mulberry)).isEqualTo(10);
            assertThat(carriedOn(heroic, player, owl)).as("still there").isEqualTo(1);

            talk(player, arrival, 20509, 205092);
        }
    }

    /** EMU129-301 : personne n'est dans un mur, et chaque passage de la tour se franchit. */
    @Test
    void everyPlaceOfTheTowerCanBeReached() {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");
        int bakerBehindHisCounter = 561;
        List<Integer> maps = new ArrayList<>(List.of(6887, 12093, 10939, 6892, 9197, 11994, 6880, 12240, 10963, 12255,
                12209, 10962, 12242, 12230, 12251, 11877, 10984, 11992, 6909, 8298, 12220, 10983, 11981, 12246, 12211,
                12243, 6921, 12249, 12244, 11993, 12257, 12212, 12253, 10967, 10985, 12256, 10968, 12245, 12219, 11980,
                6174, 12241, 1907, 7340, 589, 7470, 7558, 10171, 1304, 7832, 7510, 295, 7405, 3617, 5155, 174, 181, 7568,
                2686, 1857, 314, 9453, 4222, 9513, 3106, 1213, 733, 207, 1143, 3355, 11864, 2905, 3115, 8618, 1705, 4748,
                1504, 1200, 1654, 8765, 4895, 2032, 39, 10937, 10938, 10941, 3615));
        heroic.getBean(ClassStatueRepository.class).findAll().values().forEach(statue -> maps.add(statue.incarnam().mapId()));
        for (int map : maps) {
            MapLayout layout = layoutOf(map);
            assertThat(heroic.getBean(NpcRepository.class).findSpawnsOn(map)).as("NPCs of " + map)
                    .filteredOn(spawn -> spawn.templateId() != bakerBehindHisCounter).isNotEmpty()
                    .allSatisfy(spawn -> assertThat(layout.isWalkable(spawn.position().cellId())).as(spawn.toString())
                            .isTrue());
        }
        for (int map : List.of(10937, 10938, 10941)) {
            assertThat(heroic.getBean(TeleporterRepository.class).findOnMap(map)).isNotEmpty().allSatisfy(exit -> {
                assertThat(layoutOf(map).isWalkable(exit.location().cellId())).as(exit.toString()).isTrue();
                assertThat(layoutOf(exit.destination().mapId()).isWalkable(exit.destination().cellId()))
                        .as(exit.toString()).isTrue();
            });
        }
    }

    /** EMU129-342 : un groupe entier et tous les champions ont leur case de départ, sur la carte de chaque étage. */
    @Test
    void everyFightOfTheTowerFitsItsMap() {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");
        int guardians = 20600;
        int trials = 205600;
        NpcRepository npcs = heroic.getBean(NpcRepository.class);
        MapRepository maps = heroic.getBean(MapRepository.class);
        MonsterRepository monsters = heroic.getBean(MonsterRepository.class);
        int fights = 0;
        for (int map : TOWER_FLOORS) {
            int floor = npcs.findSpawnsOn(map).stream().mapToInt(NpcSpawn::templateId)
                    .filter(npc -> npc > guardians).findFirst().orElseThrow() - guardians;
            for (AnswerAction action : npcs.findAnswer(trials + floor).orElseThrow().actions()) {
                if (action instanceof AnswerAction.StartFight fight) {
                    fights++;
                    int smallestGroup = 4;
                    assertThat(maps.findFightPlaces(map)).as("floor " + floor).hasValueSatisfying(places ->
                            assertThat(places.fits(smallestGroup, fight.monsters().size())).as("floor " + floor).isTrue());
                    List<Integer> champions = fight.monsters().stream().map(champion -> champion.monsterId())
                            .distinct().toList();
                    assertThat(monsters.findMonsters(champions)).as("floor " + floor).containsOnlyKeys(champions);
                }
            }
        }
        assertThat(fights).isEqualTo(29);
    }

    private static MapLayout layoutOf(int map) {
        return MapLayout.of(heroic.getBean(MapRepository.class).findById(map).orElseThrow());
    }

    /** EMU129-301 : ni Lazarus ni la tour n'existent sur le serveur classique. */
    @Test
    void theTowerIsNowhereOnTheClassicServer() throws Exception {
        try (TestPlayer player = play(classic, account("curieux"), "Curieux")) {
            assertThat(goTo(player, 10298, 314)).filteredOn(message -> message.startsWith("GM"))
                    .noneMatch(message -> message.contains(";20500;"));
            assertThat(goTo(player, 10937, 325)).filteredOn(message -> message.startsWith("GM"))
                    .noneMatch(message -> message.contains(";-4;"));
            player.client().send("BAITEM 20506", "BD");
            assertThat(player.readThrough("BD")).noneMatch(message -> message.startsWith("OAK"));
        }
    }

    /** Parle à ce PNJ, parmi ceux de cette arrivée : il accueille le joueur par cette question. */
    private static void talk(TestPlayer player, List<String> arrival, int npc, int expectedQuestion) throws Exception {
        player.client().send("DC" + QuestPlaythroughTest.actorOf(npc, arrival));
        QuestPlaythroughTest.assertAsked(player, expectedQuestion, "NPC " + npc);
    }

    /** Donne une réponse qui emmène ailleurs, et rend ce que le client reçoit de sa nouvelle carte. */
    private static List<String> follow(TestPlayer player, int question, int answer) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        List<String> arrival = new ArrayList<>(player.readThrough("GDM"));
        player.client().send("GI");
        arrival.addAll(player.readThrough("GDK"));
        return arrival;
    }

    private static int carriedOn(ConfigurableApplicationContext server, TestPlayer player, int item) {
        return server.getBean(JdbcClient.class).sql("SELECT COALESCE(SUM(quantity), 0) FROM character_items "
                + "WHERE character_id = ? AND template_id = ?").params(Long.valueOf(player.id()), item)
                .query(Integer.class).single();
    }

    private static String spellsOnEntry(ConfigurableApplicationContext server, AccountId account, String name)
            throws Exception {
        try (FakeClient game = join(server, account)) {
            game.send("AA" + name + "|9|0|-1|-1|-1");
            readUntilPrefix(game, "AAK");
            game.send("AS" + readUntilPrefix(game, "ALK").split("\\|")[2].split(";")[0]);
            return readUntilPrefix(game, "SL");
        }
    }

    /** Ce que le client reçoit de la sélection de son personnage jusqu'à sa carte. */
    private static List<String> packetsOnEntry(ConfigurableApplicationContext server, AccountId account, String name)
            throws Exception {
        try (FakeClient game = join(server, account)) {
            game.send("AS" + created(game, name).split("\\|")[2].split(";")[0]);
            game.send("GC1");
            List<String> packets = new ArrayList<>();
            do {
                packets.add(game.read());
            } while (!packets.getLast().startsWith("GDM"));
            return packets;
        }
    }

    private static String dropsAnnouncedBy(ConfigurableApplicationContext server, AccountId account, String name)
            throws Exception {
        try (FakeClient game = join(server, account)) {
            game.send("AS" + created(game, name).split("\\|")[2].split(";")[0]);
            return readUntilPrefix(game, "Ai");
        }
    }

    /** EMU129-266 : le serveur de connexion démarre alors que le second serveur ne répond pas. */
    @Test
    void theCharactersOfAStoppedServerAreStillAnnounced() throws Exception {
        AccountId owner = account("prevoyant");
        AccountId newcomer = account("nouveau");
        try (FakeClient fast = join(heroic, owner)) {
            created(fast, "Prevoyant");
        }
        try (ConfigurableApplicationContext login = start("login", "--emu.login.port=0",
                "--emu.login.game-addresses=127.0.0.1:" + classicLinkPort + ":8080,127.0.0.1:" + TestPorts.free()
                        + ":8080")) {
            assertThat(charactersSeenBy(login, owner, "prevoyant")).endsWith("|2,1").doesNotContain("|1,");
            assertThat(charactersSeenBy(login, newcomer, "nouveau")).doesNotContain("|");
        }
    }

    /** EMU129-293 : le site n'a qu'une adresse, et y trouve les pages de chaque serveur. */
    @Test
    void theSiteReachesEveryServer() throws Exception {
        try (ConfigurableApplicationContext login = start("login", "--emu.login.port=0",
                "--emu.login.game-addresses=127.0.0.1:" + classicLinkPort + ":" + webPort(classic)
                        + ",127.0.0.1:" + heroicLinkPort + ":" + webPort(heroic))) {
            assertThat(page(login, "/api/servers")).contains("{\"id\":1,\"name\":\"Classique\"")
                    .contains("{\"id\":2,\"name\":\"Rapide\"");
            String classicGobball = page(login, "/api/servers/1/encyclopedia/monsters/101");
            assertThat(page(login, "/api/encyclopedia/monsters/101")).as("the first by default")
                    .isEqualTo(classicGobball);
            assertThat(page(login, "/api/servers/2/encyclopedia/monsters/101")).as("its own drops")
                    .contains("\"grades\":[").hasSizeGreaterThan(classicGobball.length());
            assertThat(page(login, "/api/servers/3/encyclopedia/monsters/101")).contains("unknown_server");
            for (String ladder : List.of("characters", "guilds", "jobs/24", "achievements")) {
                assertThat(page(login, "/api/servers/2/ladder/" + ladder)).as(ladder).contains("\"total\":");
            }
        }
    }

    /** EMU129-294 : les textes de la saison sont dans la banque Temporis, jamais dans celle des autres serveurs. */
    @Test
    void onlyTheTemporisBankHasTheTextsOfTheSeason() throws Exception {
        assumeTrue(ServiceLoader.load(GamePlugin.class).stream()
                .anyMatch(plugin -> plugin.get().id().equals(SEASON)), "the season is not in this build");

        try (ConfigurableApplicationContext login = start("login", "--emu.login.port=0", "--emu.lang.directory=..",
                "--emu.login.game-addresses=127.0.0.1:" + classicLinkPort + ":" + webPort(classic)
                        + ",127.0.0.1:" + heroicLinkPort + ":" + webPort(heroic))) {
            assertThat(langText(login, "/dofus/temporis/lang")).contains("TEMPORIS_2_NAME = \"Parchomancie\";",
                    "C.TEMPORIS_CURRENT_VERSION = ").contains("CLASS_SPELLS = ");
            assertThat(bankText(login, "/dofus/temporis/lang", "spells")).contains("Carquois magique");
            assertThat(bankText(login, "/dofus/lang", "spells")).doesNotContain("Carquois magique");
            assertThat(langText(login, "/dofus/lang")).contains("CLASS_SPELLS = ").doesNotContain("TEMPORIS_2_NAME");
            assertThat(swfText(login, "/dofus/temporis/lang/swf/season_fr.swf")).as("what our client reads on top")
                    .contains("S = new Object();", "Carquois magique", "TEMPORIS_2_NAME = ").doesNotContain("CLASS_SPELLS");
        }
    }

    private static String langText(ConfigurableApplicationContext login, String bank) throws Exception {
        return bankText(login, bank, "lang");
    }

    private static String bankText(ConfigurableApplicationContext login, String bank, String file) throws Exception {
        Matcher version = Pattern.compile("[=|]" + file + ",fr,(\\d+)").matcher(page(login, bank + "/versions_fr.txt"));
        assertThat(version.find()).as(bank).isTrue();
        return swfText(login, bank + "/swf/" + file + "_fr_" + version.group(1) + ".swf");
    }

    private static String swfText(ConfigurableApplicationContext login, String path) throws Exception {
        URI address = URI.create("http://127.0.0.1:" + webPort(login) + path);
        return LangSource.toText(HttpClient.newHttpClient().send(HttpRequest.newBuilder(address).build(),
                HttpResponse.BodyHandlers.ofByteArray()).body());
    }

    private static int webPort(ConfigurableApplicationContext server) {
        return server.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
    }

    private static String page(ConfigurableApplicationContext server, String path) throws Exception {
        URI address = URI.create("http://127.0.0.1:" + webPort(server) + path);
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(address).build(),
                HttpResponse.BodyHandlers.ofString()).body();
    }

    private static String charactersSeenBy(ConfigurableApplicationContext login, AccountId account, String username)
            throws Exception {
        String token = login.getBean(LoginTokenUseCase.class).issueLoginToken(account).value();
        try (FakeClient client = new FakeClient(login.getBean(ServersLifecycle.class).loginPort())) {
            assertThat(EndToEndTest.sendCredentials(client, username, token)).startsWith("Ad");
            assertThat(readUntilPrefix(client, "AH")).startsWith("AH1;1;").contains("|2;0;");
            client.send("Ax");
            return readUntilPrefix(client, "AxK");
        }
    }

    private static String breadOnSale(TestPlayer player) throws Exception {
        player.client().send("ER11|" + AuctionJourneyTest.goToMarket(player));
        readUntilPrefix(player.client(), "ECK11");
        player.client().send("EHT" + BREAD_TYPE);
        return readUntilPrefix(player.client(), "EHL");
    }

    private static long itemOf(TestPlayer player) {
        return classic.getBean(JdbcClient.class)
                .sql("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?")
                .params(Long.valueOf(player.id()), Integer.valueOf(BREAD)).query(Long.class).single();
    }

    /** Les comptes sont communs : créé d'un côté, il entre des deux. */
    private static AccountId account(String username) {
        return classic.getBean(AccountRepository.class).add(new AccountDraft(new Username(username),
                new PasswordHash("unused"), username, new SecretChallenge("", ""), 1)).id();
    }

    private static FakeClient join(ConfigurableApplicationContext server, AccountId account) throws Exception {
        String ticket = server.getBean(GameTicketIssuer.class).issue(account).value();
        FakeClient game = new FakeClient(server.getBean(ServersLifecycle.class).gamePort());
        assertThat(game.read()).isEqualTo("HG");
        game.send("AT" + ticket);
        assertThat(game.read()).isEqualTo("ATK0");
        game.send("AV");
        return game;
    }

    /** Crée un personnage et renvoie la liste où il apparaît. */
    private static String created(FakeClient game, String name) throws Exception {
        game.send("AA" + name + "|8|0|-1|-1|-1");
        readUntilPrefix(game, "AAK");
        return readUntilPrefix(game, "ALK");
    }

    private static TestPlayer play(ConfigurableApplicationContext server, AccountId account, String name)
            throws Exception {
        FakeClient game = join(server, account);
        String id = created(game, name).split("\\|")[2].split(";")[0];
        game.send("AS" + id);
        readUntilPrefix(game, "ASK");
        game.send("GC1");
        readUntilPrefix(game, "GDM");
        game.send("GI");
        readUntilPrefix(game, "GDK");
        return new TestPlayer(game, id, name);
    }
}
