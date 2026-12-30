package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class ModerationCommandsTest {

    private static final int MAP = 7411;
    private static final MapPosition HOME = new MapPosition(MAP, 311);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final List<AccountId> disconnected = new ArrayList<>();
    private final RecordingConnection inbox = new RecordingConnection();
    private final ConsoleCommandRegistry commands = new ConsoleCommandRegistry(List.of(new ModerationCommands(presence,
            characters, accounts, disconnected::add, new TeleportService(presence, maps, characters,
            new RecordingEventPublisher()), new SavePoints(characters, HOME))));
    private final CharacterId master;
    private final CharacterId player;
    private final PlayerCharacter absent;

    ModerationCommandsTest() {
        maps.saveAll(List.of(map(MAP), map(ModerationCommands.JAIL_MAP)));
        master = enter(create("Gardien"), new RecordingConnection());
        player = enter(create("Bob"), inbox);
        absent = create("Absent");
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479));
    }

    private PlayerCharacter create(String name) {
        AccountId account = accounts.add(new AccountDraft(new Username(name.toLowerCase()), new PasswordHash("x"),
                "Compte" + name, new SecretChallenge("q", "r"), 0)).id();
        return characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(3), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, HOME));
    }

    private CharacterId enter(PlayerCharacter character, RecordingConnection connection) {
        presence.place(new OnlinePlayer(character, Orientation.SOUTH_EAST, connection));
        return character.id();
    }

    private String run(String line) {
        List<String> words = List.of(line.split(" "));
        ConsoleLine reply = commands.find(words.getFirst()).orElseThrow().action()
                .run(presence.find(master).orElseThrow(), words.subList(1, words.size())).lines().getFirst();
        return reply.level() + " " + reply.text();
    }

    private AccountId accountOf(CharacterId id) {
        return characters.findById(id).orElseThrow().accountId();
    }

    private boolean banned(CharacterId id) {
        return accounts.findById(accountOf(id)).orElseThrow().banned();
    }

    private MapPosition savedPosition(CharacterId id) {
        return characters.findById(id).orElseThrow().position();
    }

    @Test
    void aKickedPlayerIsToldWhyThenDisconnected() {
        assertThat(run("KICK bob Trop de spam")).isEqualTo("SUCCESS Bob est déconnecté.");

        assertThat(inbox.received()).containsExactly(new ChatNotification.Kicked("Gardien", "Trop de spam"));
        assertThat(disconnected).containsExactly(accountOf(player));
        assertThat(banned(player)).isFalse();
    }

    @Test
    void aBannedAccountIsDisconnectedAndCanBeForgiven() {
        assertThat(run("BAN Bob")).isEqualTo("SUCCESS Le compte CompteBob (Bob) est banni.");
        assertThat(banned(player)).isTrue();
        assertThat(inbox.received()).containsExactly(new ChatNotification.Kicked("Gardien", "Compte banni."));
        assertThat(disconnected).containsExactly(accountOf(player));

        assertThat(run("UNBAN Bob")).isEqualTo("SUCCESS Le compte CompteBob n'est plus banni.");
        assertThat(banned(player)).isFalse();
        assertThat(run("UNBAN Bob")).isEqualTo("ERROR Le compte CompteBob n'est pas banni.");
    }

    @Test
    void aBannedBotLeavesWithoutAnyAccountToBan() {
        RecordingConnection bot = new RecordingConnection();
        long id = CharacterId.FIRST_BOT;
        presence.place(new OnlinePlayer(new CharacterDraft(new AccountId(id), new CharacterName("Automate"), Breed.IOP,
                Gender.MALE, new Level(3), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, HOME)
                .withId(new CharacterId(id)), Orientation.SOUTH_EAST, bot));
        assertThat(run("BAN Automate Trop poli")).isEqualTo("SUCCESS Automate est déconnecté.");
        assertThat(bot.received()).containsExactly(new ChatNotification.Kicked("Gardien", "Trop poli"));
    }

    @Test
    void anAbsentPlayerCanBeBannedAndJailed() {
        assertThat(run("KICK Absent")).isEqualTo("ERROR Absent n'est pas en jeu.");
        assertThat(run("BAN Absent")).startsWith("SUCCESS");
        assertThat(banned(absent.id())).isTrue();

        assertThat(run("JAIL Absent")).isEqualTo("SUCCESS Absent est en prison.");
        assertThat(savedPosition(absent.id()).mapId()).isEqualTo(ModerationCommands.JAIL_MAP);
        assertThat(run("UNJAIL Absent")).isEqualTo("SUCCESS Absent est libre.");
        assertThat(savedPosition(absent.id())).isEqualTo(HOME);
    }

    @Test
    void aPrisonerGoesToACellThenBackToHisSavePoint() {
        MapPosition zaap = new MapPosition(MAP, 200);
        characters.updateSavePoint(player, zaap);

        assertThat(run("JAIL Bob")).isEqualTo("SUCCESS Bob est en prison.");
        assertThat(savedPosition(player)).isEqualTo(new MapPosition(ModerationCommands.JAIL_MAP,
                ModerationCommands.JAIL_CELLS.getFirst()));
        assertThat(inbox.received()).hasSize(1).first().isInstanceOf(MapNotification.TeleportedAway.class);

        assertThat(run("UNJAIL Bob")).isEqualTo("SUCCESS Bob est libre.");
        assertThat(savedPosition(player)).isEqualTo(zaap);
        assertThat(run("UNJAIL Bob")).isEqualTo("ERROR Bob n'est pas en prison.");
    }

    @Test
    void theCellsAreFilledInTurn() {
        List<Integer> cells = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            run("JAIL Absent");
            cells.add(savedPosition(absent.id()).cellId());
        }
        assertThat(cells).containsExactly(148, 156, 380, 388, 148);
    }

    @Test
    void aFighterOrADeadPlayerIsNotJailed() {
        presence.place(presence.find(player).orElseThrow().inFight(true));
        assertThat(run("JAIL Bob")).isEqualTo("ERROR Bob est en combat.");

        characters.updateEnergy(absent.id(), Energy.of(0));
        assertThat(run("JAIL Absent")).startsWith("ERROR Absent est mort");
        assertThat(savedPosition(absent.id())).isEqualTo(HOME);
    }

    @Test
    void aGameMasterCannotPunishHimself() {
        assertThat(run("KICK Gardien")).isEqualTo("ERROR Tu ne peux pas t'exclure toi-même.");
        assertThat(run("BAN Gardien")).isEqualTo("ERROR Tu ne peux pas te bannir toi-même.");
        assertThat(run("JAIL Gardien")).isEqualTo("ERROR Tu ne peux pas t'enfermer toi-même.");
        assertThat(banned(master)).isFalse();
        assertThat(disconnected).isEmpty();
    }

    @Test
    void anExistingCharacterIsNeeded() {
        for (String name : List.of("KICK", "BAN", "UNBAN", "JAIL", "UNJAIL")) {
            assertThat(run(name)).startsWith("ERROR Usage : " + name);
        }
        for (String name : List.of("BAN", "UNBAN", "JAIL", "UNJAIL")) {
            assertThat(run(name + " Personne")).isEqualTo("ERROR Aucun personnage nommé Personne.");
        }
    }
}
