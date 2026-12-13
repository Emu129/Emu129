package fr.emu129.plugins.startboost;

import fr.emu129.domain.character.CharacterCreating;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.StartingConditions;
import fr.emu129.plugin.api.GamePlugin;
import fr.emu129.plugin.api.PluginContext;

/**
 * Exemple de plugin : les nouveaux personnages démarrent au niveau et avec les kamas choisis.
 *
 * <pre>
 * emu:
 *   plugins:
 *     enabled: [start-boost]
 *     settings:
 *       start-boost:
 *         level: 200
 *         kamas: 1000000
 * </pre>
 */
public final class StartBoostPlugin implements GamePlugin {

    private static final int DEFAULT_LEVEL = 200;
    private static final long DEFAULT_KAMAS = 1_000_000;

    @Override
    public String id() {
        return "start-boost";
    }

    @Override
    public String description() {
        return "New characters start with a configurable level and kamas";
    }

    @Override
    public void install(PluginContext context) {
        Level level = new Level(context.settings().integer("level", DEFAULT_LEVEL));
        Kamas kamas = new Kamas(context.settings().longInteger("kamas", DEFAULT_KAMAS));
        context.events().subscribe(CharacterCreating.class, event -> event.changeStartingConditions(
                new StartingConditions(event.startingConditions().position(), level, kamas)));
    }
}
