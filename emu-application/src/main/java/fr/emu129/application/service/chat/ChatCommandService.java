package fr.emu129.application.service.chat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.in.chat.ChatCommandUseCase;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.CustomCommand;

/**
 * Liste des commandes du tchat (« !nom arguments »). Chaque commande dit qui peut l'utiliser ; une commande
 * inconnue ou réservée aux maîtres du jeu reste un message ordinaire pour les autres joueurs. Les noms ne tiennent
 * pas compte des majuscules.
 */
public final class ChatCommandService implements ChatCommandUseCase {

    static final String PREFIX = "!";

    private final PresenceRegistry presence;
    private final Map<String, ChatCommand> commands = new LinkedHashMap<>();

    private Optional<CustomChatCommands> customCommands = Optional.empty();

    public ChatCommandService(PresenceRegistry presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
        register(new ChatCommand("HELP", "!help", "liste des commandes du tchat", Audience.EVERYONE,
                (speaker, arguments) -> help(speaker)), "COMMANDES", "AIDE");
        // Secours quand la touche ² du client ne marche pas (Linux, Mac, claviers sans ²).
        register(new ChatCommand("ADMIN", "!admin", "ouvrir la console des maîtres du jeu", Audience.GAME_MASTERS,
                (speaker, arguments) -> ChatCommandReply.of(
                        Line.console("Console ouverte. Tape HELP pour la liste des commandes."))), "CONSOLE");
    }

    /** Ajoute une commande ; ses alias ne sont pas listés par !help. */
    public void register(ChatCommand command, String... aliases) {
        Objects.requireNonNull(command, "command");
        commands.put(command.name().toUpperCase(Locale.ROOT), command);
        for (String alias : aliases) {
            commands.put(alias.toUpperCase(Locale.ROOT), command);
        }
    }

    /** Ajoute les commandes réglées en base ; celles du code passent avant elles. */
    public void extendWith(CustomChatCommands custom) {
        customCommands = Optional.of(custom);
    }

    @Override
    public Optional<ChatCommandReply> run(CharacterId speaker, String text) {
        String line = text.strip();
        if (!line.startsWith(PREFIX)) {
            return Optional.empty();
        }
        String[] words = line.substring(PREFIX.length()).split("\\s+");
        ChatCommand command = commands.get(words[0].toUpperCase(Locale.ROOT));
        if (command == null) {
            return customCommands.flatMap(custom -> presence.find(speaker)
                    .flatMap(player -> custom.run(player, words[0])));
        }
        return presence.find(speaker)
                .filter(command.audience()::allows)
                .map(player -> command.action().apply(player, Arrays.asList(words).subList(1, words.length)));
    }

    private ChatCommandReply help(OnlinePlayer speaker) {
        List<Line> lines = new ArrayList<>();
        lines.add(Line.chat("Commandes du tchat :"));
        commands.values().stream().distinct()
                .filter(command -> command.audience().allows(speaker))
                .forEach(command -> lines.add(Line.chat(command.usage() + " : " + command.description())));
        customCommands.ifPresent(custom -> custom.offeredTo(speaker).stream()
                .filter(command -> !commands.containsKey(command.name().toUpperCase(Locale.ROOT)))
                .forEach(command -> lines.add(Line.chat(describe(command)))));
        return new ChatCommandReply(lines, Optional.empty());
    }

    private static String describe(CustomCommand command) {
        return PREFIX + command.name() + (command.description().isBlank() ? "" : " : " + command.description())
                + (command.price() > 0 ? " (" + command.price() + " kamas)" : "");
    }

    /** Qui peut utiliser une commande. */
    public enum Audience {
        EVERYONE,
        GAME_MASTERS;

        boolean allows(OnlinePlayer player) {
            return this == EVERYONE || player.gameMaster();
        }
    }

    /**
     * @param name   nom tapé après « ! », sans tenir compte des majuscules
     * @param usage  syntaxe montrée par !help
     * @param action reçoit le joueur et les mots qui suivent le nom
     */
    public record ChatCommand(String name, String usage, String description, Audience audience,
                              BiFunction<OnlinePlayer, List<String>, ChatCommandReply> action) {

        public ChatCommand {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(usage, "usage");
            Objects.requireNonNull(description, "description");
            Objects.requireNonNull(audience, "audience");
            Objects.requireNonNull(action, "action");
        }
    }
}
