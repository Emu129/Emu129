package fr.emu129.bootstrap.startup.game;

import java.util.List;

import fr.emu129.plugin.api.GamePlugin;
import fr.emu129.plugin.api.PluginCommand;
import fr.emu129.plugin.api.PluginContext;

/** Un plugin d'essai qui ajoute une commande à la console et répond à un message du client. */
public final class GreetingPlugin implements GamePlugin {

    @Override
    public String id() {
        return "greeting";
    }

    @Override
    public String description() {
        return "dit bonjour";
    }

    @Override
    public void install(PluginContext context) {
        context.addConsoleCommand(new PluginCommand("GREET", "GREET <nom>", "dire bonjour",
                (gameMaster, arguments) -> List.of("Bonjour " + arguments.getFirst())));
        context.packets().receive("!hello", (player, content) ->
                context.packets().send(player.id(), "!hi" + content));
    }
}
