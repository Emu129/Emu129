package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.shared.DomainEvent;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.EventSubscriptions;
import fr.emu129.plugin.api.PluginCommand;
import fr.emu129.plugin.api.PluginContext;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginPackets;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginRules;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginSpells;
import fr.emu129.plugin.api.PluginStorage;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonChannel;

/** Les decks tels que le client les demande et les reçoit. */
class SpellDecksTest {

    private static final int COIN = 20200;
    private static final int WORD = 20201;
    private static final int UNKNOWN = 20202;
    private static final int QUIVER = 20300;
    private static final String CLASS_SPELLS = "20301,1,1;20302,2,1;20303,3,1;20304,4,1";

    private final PlayerCharacter player = new PlayerCharacter(new CharacterId(7), new AccountId(1),
            new CharacterName("Deck"), Breed.CRA, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT,
            Kamas.ZERO, new MapPosition(7411, 311));
    private final FakeServer server = new FakeServer();
    private final SpellDecks decks = new SpellDecks(SeasonChannel.open(server, 2, Map.of()), server, server,
            ClassSpells.read(), SpellScrolls.read());

    /** @return ce que le client reçoit */
    private List<String> ask(String request) {
        server.sent.clear();
        decks.received(player, request);
        return List.copyOf(server.sent);
    }

    /** Ce deck, dans la liste que reçoit le client. */
    private String deck(int number) {
        server.sent.clear();
        decks.show(player.id());
        assertThat(server.sent).hasSize(1);
        String[] parts = server.sent.getFirst().split("~");
        assertThat(parts).hasSize(11);
        return parts[number + 1];
    }

    @Test
    void aNewPlayerHasTenDecksWithTheSpellsOfTheClass() {
        assertThat(deck(0)).isEqualTo("0|Deck 1|" + CLASS_SPELLS);
        assertThat(deck(9)).isEqualTo("9|Deck 10|" + CLASS_SPELLS);
        assertThat(server.sent.getFirst()).startsWith("YT2|sqc0~0|");
    }

    @Test
    void aSpellIsPlacedMovedAndRemoved() {
        assertThat(ask("sqm0|20200|5")).containsExactly("YT2|sqm0|20200,5,0");
        assertThat(ask("sqm0|20200|14")).containsExactly("YT2|sqr0|5", "YT2|sqm0|20200,14,0");
        assertThat(ask("sqm0|20200|1")).as("the class spell takes its place")
                .containsExactly("YT2|sqm0|20200,1,0", "YT2|sqm0|20301,14,1");
        assertThat(ask("sqm0|20201|1")).as("a spell can be replaced").containsExactly("YT2|sqm0|20201,1,0");
        assertThat(ask("sqr0|1")).containsExactly("YT2|sqr0|1");
        assertThat(deck(0)).isEqualTo("0|Deck 1|20302,2,1;20303,3,1;20304,4,1;20301,14,1");
    }

    @Test
    void aRefusedRequestChangesNothingAndTheClientReceivesItsDecks() {
        for (String refused : List.of("sqm0|" + UNKNOWN + "|5", "sqm0|" + QUIVER + "|5", "sqm0|20200|0", "sqm0|20200|15",
                "sqm0|20200|2", "sqm1|20200|5", "sqr0|1", "sqr0|9", "sqr1|1", "sql0", "sqm0|99999999999|5", "sqz", "")) {
            assertThat(ask(refused)).as(refused).singleElement().asString().startsWith("YT2|sqc0~0|Deck 1|"
                    + CLASS_SPELLS + "~");
        }
        server.fighting = true;
        assertThat(ask("sql3")).as("in a fight").singleElement().asString().startsWith("YT2|sqc0~");
        assertThat(ask("sqm0|20200|5")).singleElement().asString().startsWith("YT2|sqc0~");
    }

    @Test
    void eachDeckKeepsItsSpells() {
        ask("sqm0|20200|5");
        assertThat(ask("sql3")).singleElement().asString().startsWith("YT2|sqc3~0|Deck 1|" + CLASS_SPELLS + ";20200,5,0~");
        ask("sqm3|20201|6");
        ask("sql0");
        assertThat(deck(0)).isEqualTo("0|Deck 1|" + CLASS_SPELLS + ";20200,5,0");
        assertThat(deck(3)).isEqualTo("3|Deck 4|" + CLASS_SPELLS + ";20201,6,0");

        ask("sqr0|5");
        ask("sql3");
        assertThat(deck(0)).as("an emptied cell stays empty").isEqualTo("0|Deck 1|" + CLASS_SPELLS);
        assertThat(server.spellbook.find(WORD).orElseThrow().position()).isEqualTo(6);
        assertThat(server.spellbook.find(COIN).orElseThrow().position()).isZero();
    }

    @Test
    void aDeckTakesAValidName() {
        assertThat(ask("sqe2|Feu d'été")).containsExactly("YT2|sqeK2|Feu d'été");
        assertThat(deck(2)).startsWith("2|Feu d'été|");
        for (String refused : List.of("", " ", "a|b", "a~b", "a;b", "<b>x</b>", "x".repeat(21))) {
            assertThat(ask("sqe2|" + refused)).as(refused).containsExactly("YT2|sqeE2|Feu d'été");
        }
    }

    /** Le serveur vu de la saison : un Crâ qui connaît deux sorts de parchemins, hors de sa barre. */
    private static final class FakeServer implements PluginContext, EventSubscriptions, PluginPackets, PluginSpells,
            PluginStorage {

        private final List<String> sent = new ArrayList<>();
        private final Map<String, String> stored = new HashMap<>();
        private Spellbook spellbook = new Spellbook(List.of(new SpellSlot(COIN, 1, 0), new SpellSlot(WORD, 1, 0),
                new SpellSlot(QUIVER, 1, 0), new SpellSlot(20301, 1, 1), new SpellSlot(20302, 1, 2),
                new SpellSlot(20303, 1, 3), new SpellSlot(20304, 1, 4)));
        private boolean fighting;

        @Override
        public Spellbook spellbookOf(CharacterId character) {
            return spellbook;
        }

        @Override
        public boolean arrangeBar(CharacterId character, Map<Integer, Integer> spellsByCell) {
            if (!fighting) {
                spellbook = spellbook.withBar(spellsByCell);
            }
            return !fighting;
        }

        @Override
        public Map<String, String> of(CharacterId character) {
            return Map.copyOf(stored);
        }

        @Override
        public void put(CharacterId character, String name, String value) {
            stored.put(name, value);
        }

        @Override
        public void remove(CharacterId character, String name) {
            stored.remove(name);
        }

        @Override
        public Map<String, String> shared() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void share(String name, String value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void send(CharacterId player, String packet) {
            sent.add(packet);
        }

        @Override
        public void receive(String prefix, Listener listener) {
            throw new UnsupportedOperationException();
        }

        @Override
        public <E extends DomainEvent> void subscribe(Class<E> type, int priority, Consumer<? super E> listener) {
            // la saison salue chaque joueur : sans effet ici
        }

        @Override
        public EventSubscriptions events() {
            return this;
        }

        @Override
        public PluginSettings settings() {
            return PluginSettings.EMPTY;
        }

        @Override
        public PluginPackets packets() {
            return this;
        }

        @Override
        public PluginSpells spells() {
            return this;
        }

        @Override
        public PluginPlayers players() {
            throw new AssertionError("Nobody asks about the players");
        }

        @Override
        public PluginRules rules() {
            throw new AssertionError("This plugin changes no rule");
        }

        @Override
        public PluginStorage storage() {
            return this;
        }

        @Override
        public PluginMonsters monsters() {
            throw new UnsupportedOperationException();
        }

        @Override
        public PluginWorld world() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addConsoleCommand(PluginCommand command) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void add(Spell spell) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void replaceSpellsOf(Breed breed, List<Spell> spells) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void limitFightsToBar(int cells) {
            throw new UnsupportedOperationException();
        }
    }
}
