package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.number;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.world.Dungeon;

/** Commande de la console qui mène dans un donjon. */
public final class DungeonCommands implements ConsoleCommands {

    private final Dungeons dungeons;
    private final TeleportUseCase teleport;
    private final TeleportReplies replies;

    public DungeonCommands(Dungeons dungeons, TeleportUseCase teleport, MapRepository maps) {
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.replies = new TeleportReplies(maps);
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("DUNGEON", "DUNGEON [numéro|nom]",
                        "lister les donjons, ou entrer dans la première salle de l'un d'eux, ex. DUNGEON bouftou",
                        this::dungeon, "DONJON"));
    }

    private ConsoleReply dungeon(OnlinePlayer admin, List<String> arguments) {
        List<Dungeon> all = dungeons.all();
        if (all.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun donjon."));
        }
        if (arguments.isEmpty()) {
            return new ConsoleReply(all.stream().map(found -> ConsoleLine.info(found.id() + " : " + found.name()
                    + " (gardien sur la carte " + found.entranceMapId() + ", première salle "
                    + found.firstRoom().mapId() + ")")).toList(), Optional.empty());
        }
        String wanted = String.join(" ", arguments);
        Optional<Integer> id = number(wanted);
        List<Dungeon> matching = all.stream()
                .filter(found -> id.map(value -> found.id() == value)
                        .orElseGet(() -> found.name().toLowerCase(Locale.ROOT)
                                .contains(wanted.toLowerCase(Locale.ROOT))))
                .toList();
        if (matching.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun donjon « " + wanted + " ». Tape DUNGEON pour la liste."));
        }
        // Un nom exact l'emporte sur ceux qui le contiennent (« Blop » et « Blop Multicolore »).
        List<Dungeon> exact = matching.stream().filter(found -> found.name().equalsIgnoreCase(wanted)).toList();
        List<Dungeon> chosen = exact.size() == 1 ? exact : matching;
        if (chosen.size() > 1) {
            return ConsoleReply.of(ConsoleLine.error("Plusieurs donjons : " + String.join(", ",
                    chosen.stream().map(found -> found.id() + " " + found.name()).toList()) + "."));
        }
        Dungeon dungeon = chosen.getFirst();
        return replies.to(teleport.teleport(admin.character().id(), dungeon.firstRoom().mapId(),
                OptionalInt.of(dungeon.firstRoom().cellId())));
    }
}
