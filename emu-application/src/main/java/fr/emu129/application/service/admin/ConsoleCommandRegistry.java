package fr.emu129.application.service.admin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;

/**
 * Les commandes de la console, dans l'ordre où HELP les montre. Rempli au démarrage : par les groupes du serveur, puis
 * par les plugins, sans que la console les connaisse.
 */
public final class ConsoleCommandRegistry {

    static final String HELP = "HELP";

    private final Map<String, ConsoleCommand> commands = new LinkedHashMap<>();
    private final Map<String, ConsoleCommand> byWord = new LinkedHashMap<>();

    public ConsoleCommandRegistry(List<ConsoleCommands> groups) {
        add(ConsoleCommand.of(HELP, HELP, "liste des commandes", (gameMaster, arguments) -> help(), "?"));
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

    private static String key(String word) {
        return word.toUpperCase(Locale.ROOT);
    }
}
