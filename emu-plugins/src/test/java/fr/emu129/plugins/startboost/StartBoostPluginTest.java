package fr.emu129.plugins.startboost;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterCreating;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.StartingConditions;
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

class StartBoostPluginTest {

    @Test
    void raisesLevelAndKamasButKeepsPosition() {
        List<Consumer<DomainEvent>> listeners = new ArrayList<>();
        EventSubscriptions subscriptions = new EventSubscriptions() {
            @Override
            public <E extends DomainEvent> void subscribe(Class<E> type, int priority, Consumer<? super E> listener) {
                listeners.add(event -> listener.accept(type.cast(event)));
            }
        };
        PluginContext context = new PluginContext() {
            @Override
            public EventSubscriptions events() {
                return subscriptions;
            }

            @Override
            public PluginSettings settings() {
                return new PluginSettings(Map.of("level", "150", "kamas", "42"));
            }

            @Override
            public PluginPackets packets() {
                throw new AssertionError("This plugin has no packet");
            }

            @Override
            public PluginSpells spells() {
                throw new AssertionError("This plugin has no spell");
            }

            @Override
            public PluginMonsters monsters() {
                throw new AssertionError("This plugin has no monster");
            }

            @Override
            public PluginWorld world() {
                throw new AssertionError("This plugin has no world");
            }

            @Override
            public PluginPlayers players() {
                throw new UnsupportedOperationException();
            }

            @Override
            public PluginRules rules() {
                throw new AssertionError("This plugin changes no rule");
            }

            @Override
            public PluginStorage storage() {
                throw new AssertionError("This plugin stores nothing");
            }

            @Override
            public void addConsoleCommand(PluginCommand command) {
                throw new AssertionError("This plugin has no command");
            }
        };
        new StartBoostPlugin().install(context);

        CharacterCreating event = new CharacterCreating(new AccountId(1), new CharacterName("Boosted"), Breed.CRA,
                Gender.MALE, new StartingConditions(new MapPosition(7411, 311), new Level(1), Kamas.ZERO));
        listeners.forEach(listener -> listener.accept(event));

        assertThat(event.startingConditions())
                .isEqualTo(new StartingConditions(new MapPosition(7411, 311), new Level(150), new Kamas(42)));
    }
}
