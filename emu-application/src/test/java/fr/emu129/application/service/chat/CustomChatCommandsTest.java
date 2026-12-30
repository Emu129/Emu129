package fr.emu129.application.service.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.chat.CommandAction;
import fr.emu129.domain.chat.CustomCommand;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class CustomChatCommandsTest {

    private static final int ASTRUB = 7411;
    private static final int DUTY_FREE = 10114;
    private static final ItemConditions GAME_MASTER = ItemConditions.parse("PX=1");

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()));
    private final List<CustomCommand> stored = new ArrayList<>();
    private final List<CharacterId> exchanging = new ArrayList<>();
    private final Set<Integer> closed = new HashSet<>();
    private final ChatCommandService commands = new ChatCommandService(presence);
    private final CharacterId player;

    CustomChatCommandsTest() {
        maps.saveAll(List.of(map(ASTRUB), map(DUTY_FREE)));
        commands.extendWith(new CustomChatCommands(() -> stored,
                new TeleportService(presence, maps, characters, new RecordingEventPublisher()), maps, inventories,
                (online, conditions) -> conditions.isEmpty() || online.gameMaster(), exchanging::contains, closed::contains));
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Joueur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(100),
                new MapPosition(ASTRUB, 100))).id();
        presence.place(new OnlinePlayer(characters.findById(player).orElseThrow(), Orientation.SOUTH_EAST,
                new RecordingConnection(), false));
        store("shop", "TELEPORT 10114 239; MESSAGE Bons achats !", ItemConditions.NONE, 0);
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479));
    }

    private void store(String name, String actions, ItemConditions conditions, int price) {
        stored.add(new CustomCommand(name, "description de " + name, CommandAction.parseAll(actions), conditions, price));
    }

    private ChatCommandReply run(String text) {
        return commands.run(player, text).orElseThrow();
    }

    private void assertStaysPut(String text, String reason) {
        assertThat(run(text)).isEqualTo(ChatCommandReply.of(Line.chat(reason)));
        assertThat(presence.find(player).orElseThrow().mapId()).isEqualTo(ASTRUB);
        assertThat(inventories.kamasOf(player)).contains(new Kamas(100));
    }

    @Test
    void shopTakesAnyPlayerToTheDutyFree() {
        ChatCommandReply reply = run("!SHOP");

        assertThat(reply.lines()).containsExactly(Line.chat("Bons achats !"));
        assertThat(reply.teleported()).hasValueSatisfying(arrived -> {
            assertThat(arrived.map().id()).isEqualTo(DUTY_FREE);
            assertThat(arrived.cellId()).isEqualTo(239);
        });
        assertThat(inventories.kamasOf(player)).contains(new Kamas(100));
        assertThat(run("!shop").lines()).containsExactly(Line.chat("Tu y es déjà."));
    }

    /** EMU129-407 : le Duty Free fermé, aucune commande n'y mène, et l'aide n'en parle plus. */
    @Test
    void noCommandLeadsToAClosedDutyFree() {
        store("taxi", "TELEPORT 10114 239", ItemConditions.NONE, 50);
        store("info", "MESSAGE Bonjour", ItemConditions.NONE, 0);
        closed.add(DUTY_FREE);

        assertStaysPut("!shop", "Le Duty Free est fermé sur ce serveur.");
        assertStaysPut("!taxi", "Le Duty Free est fermé sur ce serveur.");
        assertThat(run("!help").lines()).extracting(Line::text).containsExactly("Commandes du tchat :",
                "!help : liste des commandes du tchat", "!info : description de info");
    }

    @Test
    void nobodyTeleportsOutOfAFight() {
        presence.place(presence.find(player).orElseThrow().enteringFight());
        assertStaysPut("!shop", "Impossible de se téléporter en combat.");

        store("info", "MESSAGE Bonjour", ItemConditions.NONE, 0);
        assertThat(run("!info").lines()).as("a message is harmless").containsExactly(Line.chat("Bonjour"));
    }

    @Test
    void nobodyTeleportsWhileDead() {
        new Energies(characters, presence).change(player, Energy.of(0));
        assertStaysPut("!shop", "Impossible de se téléporter avant d'être revenu à la vie.");
    }

    @Test
    void nobodyTeleportsOutOfAPrison() {
        maps.restrict(ASTRUB, new MapCapabilities(63));
        assertStaysPut("!shop", "Impossible de se téléporter depuis cette carte.");
    }

    /** Toutes les cartes d'Incarnam interdisent la téléportation (78). */
    @Test
    void beginnersMayLeaveIncarnam() {
        maps.restrict(ASTRUB, new MapCapabilities(78));
        maps.place(ASTRUB, "Champs", "Incarnam", "Zone de départ");

        assertThat(run("!shop").teleported()).isPresent();
    }

    @Test
    void nobodyTeleportsInTheMiddleOfAnExchange() {
        exchanging.add(player);
        assertStaysPut("!shop", "Ferme d'abord la fenêtre d'échange.");
    }

    @Test
    void aDestinationThatDoesNotExistCostsNothing() {
        store("nowhere", "TELEPORT 1 1; MESSAGE Arrivé", ItemConditions.NONE, 10);
        assertStaysPut("!nowhere", "Cette destination n'existe pas.");
    }

    @Test
    void aCommandMayCostKamas() {
        store("taxi", "TELEPORT 10114 239", ItemConditions.NONE, 101);
        assertStaysPut("!taxi", "Cette commande coûte 101 kamas.");

        store("bus", "TELEPORT 10114 239", ItemConditions.NONE, 100);
        assertThat(run("!bus").teleported()).isPresent();
        assertThat(inventories.kamasOf(player)).contains(Kamas.ZERO);
    }

    @Test
    void conditionsChooseWhoMayUseACommandAndSeeItInTheHelp() {
        store("staff", "MESSAGE Réunion ce soir", GAME_MASTER, 0);
        store("taxi", "TELEPORT 10114 239", ItemConditions.NONE, 50);

        assertStaysPut("!staff", "Tu ne remplis pas les conditions pour utiliser cette commande.");
        assertThat(run("!help").lines()).extracting(Line::text).containsExactly("Commandes du tchat :",
                "!help : liste des commandes du tchat", "!shop : description de shop",
                "!taxi : description de taxi (50 kamas)");
    }

    @Test
    void commandsOfTheCodeComeFirstAndUnknownOnesStayMessages() {
        store("Help", "MESSAGE Détournée", ItemConditions.NONE, 0);

        assertThat(run("!help").lines()).hasSizeGreaterThan(1).doesNotContain(Line.chat("!Help : description de Help"));
        assertThat(commands.run(player, "!inconnue")).isEqualTo(Optional.empty());
    }
}
