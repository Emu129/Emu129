package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** Les commandes de la console sur les joueurs en jeu : les voir, les rejoindre, les faire venir, leur parler. */
class PlayerCommandsTest {

    private static final int MAP = 7411;
    private static final int OTHER_MAP = 7412;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()));
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
    private final PlayerCommands commands = new PlayerCommands(presence,
            new TeleportService(presence, maps, characters, events));
    private final RecordingConnection adminConnection = new RecordingConnection();
    private final RecordingConnection playerConnection = new RecordingConnection();
    private final CharacterId master;
    private final CharacterId player;

    PlayerCommandsTest() {
        maps.saveAll(List.of(map(MAP), map(OTHER_MAP)));
        master = enter("Gardien", 1, MAP, 311, adminConnection);
        player = enter("Bob", 2, OTHER_MAP, 250, playerConnection);
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479));
    }

    private CharacterId enter(String name, long account, int mapId, int cellId, RecordingConnection connection) {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(account),
                new CharacterName(name), Breed.IOP, Gender.MALE, new Level(3), new Progress(0, 0, 0), Colors.DEFAULT,
                Kamas.ZERO, new MapPosition(mapId, cellId)));
        enterGame.enterGame(character, connection);
        return character.id();
    }

    private OnlinePlayer admin() {
        return presence.find(master).orElseThrow();
    }

    private OnlinePlayer online(CharacterId id) {
        return presence.find(id).orElseThrow();
    }

    private static List<String> lines(ConsoleReply reply) {
        return reply.lines().stream().map(line -> line.level() + " " + line.text()).toList();
    }

    private static String text(ConsoleReply reply) {
        assertThat(reply.lines()).hasSize(1);
        return lines(reply).getFirst();
    }

    @Test
    void whoListsThePlayersByName() {
        presence.place(online(player).inFight(true));

        assertThat(lines(commands.who(admin(), List.of()))).containsExactly("SUCCESS 2 joueurs en jeu :",
                "INFO Bob, niveau 3, carte 7412 cellule 250, en combat", "INFO Gardien, niveau 3, carte 7411 cellule 311");
        assertThat(text(commands.who(admin(), List.of("trop")))).isEqualTo("ERROR Usage : WHO");

        presence.remove(player);
        assertThat(lines(commands.who(admin(), List.of()))).startsWith("SUCCESS 1 joueur en jeu :").hasSize(2);
    }

    @Test
    void theMasterJoinsAPlayerOnHisCell() {
        ConsoleReply reply = commands.goToPlayer(admin(), List.of("bob"));

        assertThat(text(reply)).isEqualTo("SUCCESS Tu rejoins Bob sur la carte 7412.");
        assertThat(reply.teleported()).isPresent();
        assertThat(admin().mapId()).isEqualTo(OTHER_MAP);
        assertThat(admin().cellId()).isEqualTo(250);
    }

    @Test
    void joiningNeedsAPlayerInGameAndNoFight() {
        assertThat(text(commands.goToPlayer(admin(), List.of()))).isEqualTo("ERROR Usage : GONAME <personnage>");
        assertThat(text(commands.goToPlayer(admin(), List.of("Bob", "trop"))))
                .isEqualTo("ERROR Usage : GONAME <personnage>");
        assertThat(text(commands.goToPlayer(admin(), List.of("Personne")))).isEqualTo("ERROR Personne n'est pas en jeu.");

        presence.place(admin().inFight(true));
        assertThat(text(commands.goToPlayer(admin(), List.of("Bob"))))
                .isEqualTo("ERROR Termine ton combat avant de te téléporter.");
        assertThat(admin().mapId()).isEqualTo(MAP);
    }

    @Test
    void aPlayerIsBroughtToTheMasterAndToldSo() {
        playerConnection.received().clear();

        assertThat(text(commands.bringPlayer(admin(), List.of("Bob")))).isEqualTo("SUCCESS Bob arrive sur ta carte.");

        assertThat(online(player).mapId()).isEqualTo(MAP);
        assertThat(online(player).cellId()).isEqualTo(311);
        assertThat(playerConnection.received()).anyMatch(MapNotification.TeleportedAway.class::isInstance);
    }

    @Test
    void bringingNeedsAnotherPlayerOutOfFight() {
        assertThat(text(commands.bringPlayer(admin(), List.of()))).isEqualTo("ERROR Usage : NAMEGO <personnage>");
        assertThat(text(commands.bringPlayer(admin(), List.of("Personne")))).isEqualTo("ERROR Personne n'est pas en jeu.");
        assertThat(text(commands.bringPlayer(admin(), List.of("Gardien")))).isEqualTo("ERROR Tu es déjà là.");

        presence.place(online(player).inFight(true));
        assertThat(text(commands.bringPlayer(admin(), List.of("Bob")))).isEqualTo("ERROR Bob est en combat.");
        assertThat(online(player).mapId()).isEqualTo(OTHER_MAP);
    }

    @Test
    void anAnnouncementReachesEveryone() {
        adminConnection.received().clear();
        playerConnection.received().clear();

        assertThat(text(commands.announce(admin(), List.of("Redémarrage", "à", "midi"))))
                .isEqualTo("SUCCESS Annonce envoyée à 2 joueurs.");

        GameNotification announcement = new ChatNotification.Announcement("Redémarrage à midi");
        assertThat(adminConnection.received()).contains(announcement);
        assertThat(playerConnection.received()).contains(announcement);
        assertThat(text(commands.announce(admin(), List.of()))).isEqualTo("ERROR Usage : ANNOUNCE <message>");

        presence.remove(player);
        assertThat(text(commands.announce(admin(), List.of("Seul")))).isEqualTo("SUCCESS Annonce envoyée à 1 joueur.");
    }

    @Test
    void theLookAndTheSizeChangeUntilTheyAreGivenBack() {
        assertThat(text(commands.morph(admin(), List.of("1563"))))
                .isEqualTo("SUCCESS Gardien prend l'apparence 1563.");
        assertThat(admin().appearance()).isEqualTo(Appearance.NORMAL.morphedInto(1563));
        assertThat(text(commands.size(admin(), List.of("150", "Bob"))))
                .isEqualTo("SUCCESS Bob passe à 150 % de sa taille.");
        assertThat(online(player).appearance()).isEqualTo(Appearance.NORMAL.scaledTo(150));

        assertThat(text(commands.demorph(admin(), List.of()))).isEqualTo("SUCCESS Gardien retrouve son apparence.");
        assertThat(admin().appearance()).isEqualTo(Appearance.NORMAL);
        assertThat(text(commands.demorph(admin(), List.of("Bob")))).isEqualTo("SUCCESS Bob retrouve son apparence.");
        assertThat(online(player).appearance()).isEqualTo(Appearance.NORMAL);
    }

    @Test
    void aWrongLookOrSizeIsRefused() {
        String morphUsage = "ERROR Usage : MORPH <apparence> [personnage], ex. MORPH 1563 (Larve Bleue)";
        String sizeUsage = "ERROR Usage : SIZE <" + Appearance.MIN_SCALE + " à " + Appearance.MAX_SCALE
                + "> [personnage], 100 pour la taille normale";

        assertThat(text(commands.morph(admin(), List.of()))).isEqualTo(morphUsage);
        assertThat(text(commands.morph(admin(), List.of("0")))).isEqualTo(morphUsage);
        assertThat(text(commands.morph(admin(), List.of("1563", "Bob", "trop")))).isEqualTo(morphUsage);
        assertThat(text(commands.morph(admin(), List.of("1", "Bob")))).isEqualTo("SUCCESS Bob prend l'apparence 1.");
        assertThat(text(commands.morph(admin(), List.of("1563", "Personne"))))
                .isEqualTo("ERROR Personne n'est pas en jeu.");

        assertThat(text(commands.size(admin(), List.of()))).isEqualTo(sizeUsage);
        assertThat(text(commands.size(admin(), List.of(String.valueOf(Appearance.MIN_SCALE - 1))))).isEqualTo(sizeUsage);
        assertThat(text(commands.size(admin(), List.of(String.valueOf(Appearance.MAX_SCALE + 1))))).isEqualTo(sizeUsage);
        assertThat(text(commands.size(admin(), List.of("100", "Bob", "trop")))).isEqualTo(sizeUsage);
        assertThat(text(commands.size(admin(), List.of(String.valueOf(Appearance.MIN_SCALE)))))
                .startsWith("SUCCESS Gardien passe à");
        assertThat(text(commands.size(admin(), List.of(String.valueOf(Appearance.MAX_SCALE)))))
                .startsWith("SUCCESS Gardien passe à");
        assertThat(text(commands.demorph(admin(), List.of("Bob", "trop")))).isEqualTo("ERROR Usage : DEMORPH [personnage]");
    }
}
