package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.number;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;

/** Commandes de la console pour se situer et se téléporter. */
public final class TravelCommands implements ConsoleCommands {

    private final TeleportUseCase teleport;
    private final TeleportReplies replies;

    public TravelCommands(TeleportUseCase teleport, MapRepository maps) {
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.replies = new TeleportReplies(maps);
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("WHERE", "WHERE", "carte et cellule où tu te trouves",
                        (admin, arguments) -> where(admin), "INFOS", "POS"),
                ConsoleCommand.of("TELEPORT", "TELEPORT <carte> [cellule]", "aller sur une carte par son numéro",
                        this::teleportToMap, "TP"),
                ConsoleCommand.of("TPPOS", "TPPOS <x> <y> [zone]",
                        "aller sur une carte par ses coordonnées (zone : Incarnam, Amakna, Astrub…)",
                        this::teleportToCoordinates, "GOTO"));
    }

    private ConsoleReply where(OnlinePlayer admin) {
        return ConsoleReply.of(ConsoleLine.info("Carte " + admin.mapId() + replies.place(admin.mapId())
                + ", cellule " + admin.cellId()));
    }

    private ConsoleReply teleportToMap(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> mapId = arguments.isEmpty() ? Optional.empty() : number(arguments.get(0));
        Optional<Integer> cellId = arguments.size() < 2 ? Optional.empty() : number(arguments.get(1));
        if (mapId.isEmpty() || arguments.size() > 2 || arguments.size() == 2 && cellId.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : TELEPORT <carte> [cellule]"));
        }
        return replies.to(teleport.teleport(admin.character().id(), mapId.get(),
                cellId.map(OptionalInt::of).orElse(OptionalInt.empty())));
    }

    private ConsoleReply teleportToCoordinates(OnlinePlayer admin, List<String> arguments) {
        // « TPPOS 0 0 incarnam » ou « TPPOS 0,0 incarnam » ; la zone peut tenir en plusieurs mots.
        List<String> values = new ArrayList<>(arguments);
        if (!values.isEmpty() && values.get(0).contains(",")) {
            values.addAll(0, Arrays.asList(values.remove(0).split(",", 2)));
        }
        Optional<Integer> x = values.size() >= 2 ? number(values.get(0)) : Optional.empty();
        Optional<Integer> y = values.size() >= 2 ? number(values.get(1)) : Optional.empty();
        if (x.isEmpty() || y.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : TPPOS <x> <y> [zone]"));
        }
        Optional<String> zone = values.size() > 2
                ? Optional.of(String.join(" ", values.subList(2, values.size())))
                : Optional.empty();
        return replies.to(teleport.teleportToCoordinates(admin.character().id(), x.get(), y.get(), zone));
    }

    /** Clic sur la carte du monde : la carte à ces coordonnées, dans la même grande zone. */
    ConsoleReply teleportOnWorldMap(OnlinePlayer admin, int x, int y) {
        return replies.to(teleport.teleportToCoordinatesInCurrentSuperArea(admin.character().id(), x, y));
    }
}
