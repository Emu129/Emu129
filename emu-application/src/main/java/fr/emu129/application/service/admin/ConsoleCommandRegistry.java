package fr.emu129.application.service.admin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;

/**
 * Les commandes de la console, dans l'ordre où HELP les montre. Rempli au démarrage : par les groupes du serveur, puis
 * par les plugins, sans que la console les connaisse.
 */
public final class ConsoleCommandRegistry {

    static final String HELP = "HELP";
    private static final String FOR = "FOR";
    private static final String FOR_SYNTAX = "FOR <personnage> <commande>";

    private final Map<String, ConsoleCommand> commands = new LinkedHashMap<>();
    private final Map<String, ConsoleCommand> byWord = new LinkedHashMap<>();

    public ConsoleCommandRegistry(List<ConsoleCommands> groups) {
        add(ConsoleCommand.of(HELP, HELP, "liste des commandes", (gameMaster, arguments) -> help(), "?"));
        add(ConsoleCommand.of(FOR, FOR_SYNTAX, "la même commande sur un personnage, ex. FOR Bou-Tal KAMAS 500 "
                + "pour KAMAS 500 Bou-Tal", this::runFor, "POUR"));
        groups.forEach(group -> group.commands().forEach(this::add));
    }

    /** @throws IllegalArgumentException si un de ses noms est déjà pris */
    public synchronized void add(ConsoleCommand command) {
        List<String> words = Stream.concat(Stream.of(command.name()),
                command.aliases().stream()).map(ConsoleCommandRegistry::key).toList();
        words.stream().filter(byWord::containsKey).findFirst().ifPresent(taken -> {
            throw new IllegalArgumentException("Console command " + taken + " already exists");
        });
        commands.put(key(command.name()), command);
        words.forEach(word -> byWord.put(word, command));
    }

    /** La commande désignée par un mot tapé : son nom ou un alias, sans tenir compte des majuscules. */
    public synchronized Optional<ConsoleCommand> find(String word) {
        return Optional.ofNullable(byWord.get(key(word)));
    }

    public synchronized List<ConsoleCommand> all() {
        return List.copyOf(commands.values());
    }

    private ConsoleReply help() {
        return new ConsoleReply(all().stream()
                .map(command -> ConsoleLine.info(command.usage() + " : " + command.description())).toList(),
                Optional.empty());
    }

    /** Le personnage visé est en tête : le panel prépare la commande, il ne reste qu'à taper la valeur à la fin. */
    private ConsoleReply runFor(OnlinePlayer gameMaster, List<String> arguments) {
        if (arguments.size() < 3) {
            return Replies.error("Usage : " + FOR_SYNTAX + ", avec ses valeurs");
        }
        return find(arguments.get(1)).map(command -> {
            List<String> reordered = new ArrayList<>(arguments.subList(2, arguments.size()));
            reordered.add(arguments.getFirst());
            return command.action().run(gameMaster, reordered);
        }).orElseGet(() -> Replies.error("Commande inconnue : " + arguments.get(1) + ". Tape HELP."));
    }

    private static String key(String word) {
        return word.toUpperCase(Locale.ROOT);
    }
}
