package fr.emu129.application.service.admin;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiFunction;

import fr.emu129.application.port.in.admin.AdminConsoleUseCase;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.GameMap;

/**
 * Commandes de la console des maîtres du jeu (touche ² ou ° du client). Les noms ne tiennent pas compte
 * des majuscules ; les messages sont en français, ils s'affichent tels quels dans le client.
 */
public final class AdminConsoleService implements AdminConsoleUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleportUseCase teleport;
    private final Map<String, Command> commands = new LinkedHashMap<>();

    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        register(new Command("HELP", "HELP", "liste des commandes", (admin, arguments) -> help()), "?");
        register(new Command("WHERE", "WHERE", "carte et cellule où tu te trouves", (admin, arguments) -> where(admin)),
                "INFOS", "POS");
        register(new Command("TELEPORT", "TELEPORT <carte> [cellule]", "aller sur une carte par son numéro",
                this::teleportToMap), "TP");
        register(new Command("TPPOS", "TPPOS <x> <y>", "aller sur une carte par ses coordonnées",
                this::teleportToCoordinates), "GOTO");
    }

    @Override
    public ConsoleReply execute(CharacterId gameMaster, String commandLine) {
        Optional<OnlinePlayer> admin = presence.find(gameMaster);
        if (admin.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Entre en jeu avant d'utiliser la console."));
        }
        if (!admin.get().gameMaster()) {
            return ConsoleReply.of(ConsoleLine.error("Commande réservée aux maîtres du jeu."));
        }
        String[] words = commandLine.trim().split("\\s+");
        if (words[0].isEmpty()) {
            return help();
        }
        Command command = commands.get(words[0].toUpperCase(Locale.ROOT));
        if (command == null) {
            return ConsoleReply.of(ConsoleLine.error("Commande inconnue : " + words[0] + ". Tape HELP."));
        }
        return command.action().apply(admin.get(), Arrays.asList(words).subList(1, words.length));
    }

    private void register(Command command, String... aliases) {
        commands.put(command.name(), command);
        for (String alias : aliases) {
            commands.put(alias, command);
        }
    }

    private ConsoleReply help() {
        List<ConsoleLine> lines = commands.values().stream().distinct()
                .map(command -> ConsoleLine.info(command.usage() + " : " + command.description()))
                .toList();
        return new ConsoleReply(lines, Optional.empty());
    }

    private ConsoleReply where(OnlinePlayer admin) {
        Optional<GameMap> map = maps.findById(admin.mapId());
        String coordinates = map.map(found -> " (" + found.coordinates().x() + "," + found.coordinates().y()
                + ", sous-zone " + found.coordinates().subAreaId() + ")").orElse("");
        return ConsoleReply.of(ConsoleLine.info("Carte " + admin.mapId() + coordinates + ", cellule " + admin.cellId()));
    }

    private ConsoleReply teleportToMap(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> mapId = arguments.isEmpty() ? Optional.empty() : number(arguments.get(0));
        Optional<Integer> cellId = arguments.size() < 2 ? Optional.empty() : number(arguments.get(1));
        if (mapId.isEmpty() || arguments.size() > 2 || arguments.size() == 2 && cellId.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : TELEPORT <carte> [cellule]"));
        }
        return reply(teleport.teleport(admin.character().id(), mapId.get(),
                cellId.map(OptionalInt::of).orElse(OptionalInt.empty())));
    }

    private ConsoleReply teleportToCoordinates(OnlinePlayer admin, List<String> arguments) {
        List<String> values = arguments.size() == 1 ? Arrays.asList(arguments.get(0).split(",")) : arguments;
        Optional<Integer> x = values.size() == 2 ? number(values.get(0)) : Optional.empty();
        Optional<Integer> y = values.size() == 2 ? number(values.get(1)) : Optional.empty();
        if (x.isEmpty() || y.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : TPPOS <x> <y>"));
        }
        return reply(teleport.teleportToCoordinates(admin.character().id(), x.get(), y.get()));
    }

    @Override
    public ConsoleReply teleportOnWorldMap(CharacterId gameMaster, int x, int y) {
        Optional<OnlinePlayer> admin = presence.find(gameMaster);
        if (admin.isEmpty() || !admin.get().gameMaster()) {
            return ConsoleReply.of(ConsoleLine.error("Commande réservée aux maîtres du jeu."));
        }
        return reply(teleport.teleportToCoordinates(gameMaster, x, y));
    }

    private static ConsoleReply reply(TeleportResult result) {
        return switch (result) {
            case TeleportResult.Teleported teleported -> new ConsoleReply(List.of(ConsoleLine.success(
                    "Téléporté sur la carte " + teleported.map().id() + " (" + teleported.map().coordinates().x() + ","
                            + teleported.map().coordinates().y() + "), cellule " + teleported.cellId() + ".")),
                    Optional.of(teleported));
            case TeleportResult.MapNotFound notFound -> ConsoleReply.of(ConsoleLine.error(
                    "Aucune carte : " + notFound.target() + "."));
            case TeleportResult.NoWalkableCell noCell -> ConsoleReply.of(ConsoleLine.error(
                    "La carte " + noCell.mapId() + " n'a aucune cellule praticable."));
            case TeleportResult.NotInGame notInGame -> ConsoleReply.of(ConsoleLine.error("Tu n'es pas en jeu."));
        };
    }

    private static Optional<Integer> number(String text) {
        try {
            return Optional.of(Integer.parseInt(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private record Command(String name, String usage, String description,
                           BiFunction<OnlinePlayer, List<String>, ConsoleReply> action) {
    }
}
