package fr.emu129.temporis.common;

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
import fr.emu129.domain.character.PlayerEnteredGame;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.shared.DomainEvent;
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

class SeasonChannelTest {

    private static final PlayerCharacter PLAYER = new PlayerCharacter(new CharacterId(7), new AccountId(1),
            new CharacterName("Tempo"), Breed.CRA, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT,
            Kamas.ZERO, new MapPosition(7411, 311));

    private final FakeServer server = new FakeServer();

    @Test
    void aPlayerLearnsTheSeasonWhenEnteringTheGame() {
        SeasonChannel.open(server, 2, Map.of("b", 2, "a", 1));
        assertThat(server.sent).isEmpty();

        server.publish(new PlayerEnteredGame(PLAYER));
        assertThat(server.sent).containsExactly("7 tCa;1|b;2", "7 tI");
    }

    @Test
    void aSeasonWithoutSettingsStillClearsThoseOfTheClient() {
        SeasonChannel.open(server, 3, Map.of());
        server.publish(new PlayerEnteredGame(PLAYER));
        assertThat(server.sent).containsExactly("7 tC", "7 tI");
    }

    @Test
    void messagesCarryTheEpisodeOfTheSeason() {
        List<String> received = new ArrayList<>();
        SeasonChannel channel = SeasonChannel.open(server, 2, Map.of());
        channel.receive((player, content) -> received.add(player.name().value() + ' ' + content));
        server.listeners.get("YT2|").received(PLAYER, "sql1");
        assertThat(server.listeners).containsOnlyKeys("YT2|");
        assertThat(received).containsExactly("Tempo sql1");

        channel.send(PLAYER.id(), "sqr1|4");
        assertThat(server.sent).containsExactly("7 YT2|sqr1|4");
    }

    @Test
    void theProgressIsShownWhenEnteringTheGameAndOnRequest() {
        List<SeasonProgress.Gauge> gauges = new ArrayList<>(List.of(new SeasonProgress.Gauge("FLOORS", 3, 42)));
        SeasonProgress progress = SeasonProgress.open(SeasonChannel.open(server, 2, Map.of()), server, "SEASON",
                player -> gauges);
        server.publish(new PlayerEnteredGame(PLAYER));
        assertThat(server.sent).contains("7 YT2|spgSEASON~FLOORS;3;42");

        server.sent.clear();
        gauges.add(new SeasonProgress.Gauge("TOKENS", 5, 0));
        assertThat(progress.received(PLAYER.id(), "sql1")).isFalse();
        assertThat(server.sent).isEmpty();
        assertThat(progress.received(PLAYER.id(), "spg")).isTrue();
        assertThat(server.sent).containsExactly("7 YT2|spgSEASON~FLOORS;3;42~TOKENS;5;0");
    }

    /** Le serveur vu d'un plugin : retient ce qu'il envoie et ce qu'il écoute. */
    private static final class FakeServer implements PluginContext, EventSubscriptions, PluginPackets {

        private final List<String> sent = new ArrayList<>();
        private final Map<String, Listener> listeners = new HashMap<>();
        private final List<Consumer<DomainEvent>> subscribers = new ArrayList<>();

        private void publish(DomainEvent event) {
            subscribers.forEach(subscriber -> subscriber.accept(event));
        }

        @Override
        public <E extends DomainEvent> void subscribe(Class<E> type, int priority, Consumer<? super E> listener) {
            subscribers.add(event -> {
                if (type.isInstance(event)) {
                    listener.accept(type.cast(event));
                }
            });
        }

        @Override
        public void receive(String prefix, Listener listener) {
            listeners.put(prefix, listener);
        }

        @Override
        public void send(CharacterId player, String packet) {
            sent.add(player.value() + " " + packet);
        }

        @Override
        public EventSubscriptions events() {
            return this;
        }

        @Override
        public PluginPackets packets() {
            return this;
        }

        @Override
        public PluginSettings settings() {
            return PluginSettings.EMPTY;
        }

        @Override
        public PluginSpells spells() {
            throw new AssertionError("The channel has no spell");
        }

        @Override
        public PluginMonsters monsters() {
            throw new AssertionError("The channel has no monster");
        }

        @Override
        public PluginWorld world() {
            throw new AssertionError("The channel has no world");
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
            throw new AssertionError("The channel stores nothing");
        }

        @Override
        public void addConsoleCommand(PluginCommand command) {
            throw new AssertionError("A season channel has no command");
        }
    }
}
