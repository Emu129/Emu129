package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

class AdminConsoleServiceTest {

    private static final int START_MAP = 7411;
    private static final int OTHER_MAP = 10_300;
    private static final int INCARNAM_MAP = 10_301;
    private static final int FAR_MAP = 20_000;
    /** Cellule praticable, et la même avec un mouvement à 0 (troisième caractère). */
    private static final String WALKABLE = "HhGaeaaaaa";
    private static final String BLOCKED = "Hhaaeaaaaa";

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience());
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events,
            characters, new MapPosition(START_MAP, 311));
    private final InMemoryItemTemplates itemTemplates = new InMemoryItemTemplates();
    private final AdminConsoleService console = new AdminConsoleService(presence, maps,
            new TeleportService(presence, maps, characters, events), itemTemplates,
            new Gifts(itemTemplates, inventories, new SplittableRandom(1)));
    private final RecordingConnection adminConnection = new RecordingConnection();
    private final RecordingConnection neighbour = new RecordingConnection();
    private final PlayerCharacter admin;
    private final PlayerCharacter player;

    AdminConsoleServiceTest() {
        maps.saveAll(List.of(
                map(START_MAP, new MapCoordinates(4, -19, 440), WALKABLE.repeat(479)),
                map(OTHER_MAP, new MapCoordinates(-1, 13, 95), (BLOCKED + WALKABLE).repeat(239) + BLOCKED),
                map(1, new MapCoordinates(0, 0, 0), BLOCKED.repeat(479)),
                map(INCARNAM_MAP, new MapCoordinates(-1, 13, 444), WALKABLE.repeat(479)),
                map(FAR_MAP, new MapCoordinates(7, 7, 500), WALKABLE.repeat(479)),
                map(FAR_MAP + 1, new MapCoordinates(7, 7, 501), WALKABLE.repeat(479))));
        maps.place(INCARNAM_MAP, "Champs", "Incarnam", "Zone de départ");
        maps.place(FAR_MAP, "Champs", "Incarnam", "Zone de départ");
        maps.place(FAR_MAP + 1, "Plage", "Île des Wabbits", "Îles lointaines");
        admin = character("Gardien");
        player = character("Joueur");
        enterGame.enterGame(admin, adminConnection, true);
        enterGame.enterGame(player, neighbour, false);
        adminConnection.received().clear();
        neighbour.received().clear();
    }

    private static GameMap map(int id, MapCoordinates coordinates, String cells) {
        return new GameMap(id, "v", "", 15, 17, coordinates, cells);
    }

    private PlayerCharacter character(String name) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(START_MAP, 100)));
    }

    @Test
    void teleportMovesTheGameMasterAndTellsBothMaps() {
        ConsoleReply reply = console.execute(admin.id(), "tp 10300 200");

        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(reply.teleported()).hasValueSatisfying(teleported -> {
            assertThat(teleported.map().id()).isEqualTo(OTHER_MAP);
            assertThat(teleported.cellId()).as("200 is blocked, 199 is its closest walkable neighbour")
                    .isIn(199, 201);
        });
        assertThat(neighbour.received()).containsExactly(new GameNotification.PlayerDisappeared(admin.id()));
        assertThat(presence.find(admin.id()).orElseThrow().mapId()).isEqualTo(OTHER_MAP);
        assertThat(characters.savedPosition(admin.id())).hasValueSatisfying(
                position -> assertThat(position.mapId()).isEqualTo(OTHER_MAP));
    }

    @Test
    void coordinatesFindTheMap() {
        assertThat(console.execute(admin.id(), "TPPOS -1 13").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(OTHER_MAP));
        assertThat(console.teleportOnWorldMap(admin.id(), 4, -19).teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(START_MAP));
        assertThat(console.execute(admin.id(), "goto 4,-19").teleported()).isPresent();
    }

    @Test
    void zoneChoosesBetweenMapsSharingCoordinates() {
        assertThat(console.execute(admin.id(), "TPPOS -1 13 incarnam").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(INCARNAM_MAP));
        assertThat(console.execute(admin.id(), "TPPOS -1,13 Continent Amaknien").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(OTHER_MAP));
        assertThat(console.execute(admin.id(), "TPPOS 7 7 wabbit").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(FAR_MAP + 1));
    }

    @Test
    void withoutZoneTheCurrentSuperAreaWinsOtherwiseTheChoiceIsAsked() {
        assertThat(console.execute(admin.id(), "TPPOS -1 13").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(OTHER_MAP));

        assertThat(errorOf("TPPOS 7 7")).contains("Incarnam", "Île des Wabbits", "TPPOS 7 7 Incarnam");
        assertThat(errorOf("TPPOS 7 7 bonta")).contains("coordonnées 7,7 dans « bonta »");
    }

    @Test
    void mistakesAreExplained() {
        assertThat(errorOf("TP 99999")).contains("carte 99999");
        assertThat(errorOf("TPPOS 50 50")).contains("coordonnées 50,50");
        assertThat(errorOf("TP 1")).contains("aucune cellule praticable");
        assertThat(errorOf("TP abc")).startsWith("Usage");
        assertThat(errorOf("DANSE")).contains("Commande inconnue");
        assertThat(console.execute(admin.id(), "help").lines()).hasSize(6);
    }

    @Test
    void playersCannotUseTheConsole() {
        ConsoleReply reply = console.execute(player.id(), "TP 10300");
        assertThat(reply.teleported()).isEmpty();
        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::text).asString().contains("réservée");
        assertThat(console.teleportOnWorldMap(player.id(), -1, 13).teleported()).isEmpty();
        assertThat(presence.find(player.id()).orElseThrow().mapId()).isEqualTo(START_MAP);
    }

    @Test
    void whereShowsThePosition() {
        assertThat(console.execute(admin.id(), "where").lines()).singleElement().extracting(ConsoleLine::text)
                .asString().isEqualTo("Carte 7411 (4,-19 — Amakna, Le village), cellule 100");
    }

    private String errorOf(String commandLine) {
        ConsoleReply reply = console.execute(admin.id(), commandLine);
        assertThat(reply.teleported()).isEmpty();
        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        return reply.lines().getFirst().text();
    }
}
