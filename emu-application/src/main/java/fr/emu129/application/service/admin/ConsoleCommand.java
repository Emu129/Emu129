package fr.emu129.application.service.admin;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;

/**
 * Une commande de la console des maîtres du jeu.
 *
 * @param usage       sa syntaxe, montrée par HELP
 * @param description ce qu'elle fait, en français : HELP l'affiche telle quelle
 * @param aliases     autres noms acceptés
 */
public record ConsoleCommand(String name, String usage, String description, Action action, List<String> aliases) {

    public ConsoleCommand {
        Objects.requireNonNull(usage, "usage");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(action, "action");
        aliases = List.copyOf(aliases);
        if (name.isBlank()) {
            throw new IllegalArgumentException("A console command needs a name");
        }
    }

    public static ConsoleCommand of(String name, String usage, String description, Action action, String... aliases) {
        return new ConsoleCommand(name, usage, description, action, List.of(aliases));
    }

    /** Ce que fait la commande, une fois les droits vérifiés. */
    @FunctionalInterface
    public interface Action {

        ConsoleReply run(OnlinePlayer gameMaster, List<String> arguments);
    }
}
