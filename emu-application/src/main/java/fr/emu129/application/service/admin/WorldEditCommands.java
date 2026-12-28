package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Teleporter;

/**
 * Commandes de la console qui modifient la carte du maître du jeu dans la base monde : cellules de placement des
 * combats et sorties (cellules qui changent de carte). Elles valent tout de suite et restent après un redémarrage.
 */
public final class WorldEditCommands implements ConsoleCommands {

    private static final String FIGHT_USAGE = "Usage : FIGHTPOS [ADD <1|2> [cellule] | DEL [cellule] | CLEAR]";
    private static final String EXIT_USAGE = "Usage : TRIGGER [ADD <carte> <cellule> | DEL [cellule]]";

    private final MapRepository maps;
    private final TeleporterRepository teleporters;

    public WorldEditCommands(MapRepository maps, TeleporterRepository teleporters) {
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("FIGHTPOS", "FIGHTPOS [ADD <1|2> [cellule] | DEL [cellule] | CLEAR]",
                        "voir ou changer les cellules de placement des combats de la carte (enregistré)",
                        this::fightPlaces),
                ConsoleCommand.of("TRIGGER", "TRIGGER [ADD <carte> <cellule> | DEL [cellule]]",
                        "voir les sorties de la carte (cellules qui changent de carte), en poser une sur ta cellule ou en "
                        + "retirer une (enregistré)", this::exits));
    }

    /** FIGHTPOS : voir, ajouter ou retirer les cellules de placement des combats de la carte. */
    ConsoleReply fightPlaces(OnlinePlayer admin, List<String> arguments) {
        Optional<GameMap> map = maps.findById(admin.mapId());
        if (map.isEmpty()) {
            return error("Ta carte est introuvable.");
        }
        FightPlaces current = maps.findFightPlaces(admin.mapId()).orElse(new FightPlaces(List.of(), List.of()));
        if (arguments.isEmpty()) {
            return describe(current);
        }
        String action = arguments.getFirst().toUpperCase(Locale.ROOT);
        return switch (action) {
            case "ADD" -> addFightPlace(admin, map.get(), current, arguments);
            case "DEL" -> removeFightPlace(admin, current, arguments);
            case "CLEAR" -> {
                if (arguments.size() != 1) {
                    yield error(FIGHT_USAGE);
                }
                maps.saveFightPlaces(admin.mapId(), new FightPlaces(List.of(), List.of()));
                yield success("Cellules de placement retirées : les combats se placeront autour des combattants. "
                        + "Enregistré dans la base monde.");
            }
            default -> error(FIGHT_USAGE);
        };
    }

    private ConsoleReply addFightPlace(OnlinePlayer admin, GameMap map, FightPlaces current, List<String> arguments) {
        Optional<Integer> team = arguments.size() >= 2 ? number(arguments.get(1)).filter(t -> t == 1 || t == 2)
                : Optional.empty();
        Optional<Integer> cell = arguments.size() == 3 ? number(arguments.get(2))
                : Optional.of(admin.cellId()).filter(c -> arguments.size() == 2);
        if (team.isEmpty() || cell.isEmpty() || arguments.size() > 3) {
            return error(FIGHT_USAGE);
        }
        if (!MapLayout.of(map).isWalkable(cell.get())) {
            return error("La cellule " + cell.get() + " n'est pas praticable.");
        }
        List<Integer> challengers = new ArrayList<>(current.challengers());
        List<Integer> defenders = new ArrayList<>(current.defenders());
        challengers.remove(cell.get());
        defenders.remove(cell.get());
        (team.get() == 1 ? challengers : defenders).add(cell.get());
        FightPlaces changed = new FightPlaces(challengers, defenders);
        maps.saveFightPlaces(admin.mapId(), changed);
        return withSaved("Cellule " + cell.get() + " ajoutée à l'équipe " + team.get() + ".", changed);
    }

    private ConsoleReply removeFightPlace(OnlinePlayer admin, FightPlaces current, List<String> arguments) {
        Optional<Integer> cell = arguments.size() == 2 ? number(arguments.get(1))
                : Optional.of(admin.cellId()).filter(c -> arguments.size() == 1);
        if (cell.isEmpty()) {
            return error(FIGHT_USAGE);
        }
        if (!current.challengers().contains(cell.get()) && !current.defenders().contains(cell.get())) {
            return error("La cellule " + cell.get() + " n'est pas une cellule de placement.");
        }
        FightPlaces changed = new FightPlaces(
                current.challengers().stream().filter(c -> !c.equals(cell.get())).toList(),
                current.defenders().stream().filter(c -> !c.equals(cell.get())).toList());
        maps.saveFightPlaces(admin.mapId(), changed);
        return withSaved("Cellule " + cell.get() + " retirée.", changed);
    }

    private static ConsoleReply withSaved(String done, FightPlaces places) {
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success(done + " Enregistré dans la base monde."));
        lines.addAll(describe(places).lines());
        return new ConsoleReply(lines, Optional.empty());
    }

    private static ConsoleReply describe(FightPlaces places) {
        if (places.challengers().isEmpty() && places.defenders().isEmpty()) {
            return ConsoleReply.of(ConsoleLine.info(
                    "Aucune cellule de placement : les combats se placent autour des combattants."));
        }
        return new ConsoleReply(List.of(
                ConsoleLine.info("Équipe 1 (rouge, qui attaque) : " + cells(places.challengers())),
                ConsoleLine.info("Équipe 2 (bleue, attaquée) : " + cells(places.defenders()))), Optional.empty());
    }

    private static String cells(List<Integer> cells) {
        return cells.isEmpty() ? "aucune"
                : cells.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }

    /** TRIGGER : voir, ajouter ou retirer les sorties de la carte. */
    ConsoleReply exits(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            List<Teleporter> found = teleporters.findOnMap(admin.mapId()).stream()
                    .sorted(Comparator.comparingInt(teleporter -> teleporter.location().cellId()))
                    .toList();
            if (found.isEmpty()) {
                return ConsoleReply.of(ConsoleLine.info("Aucune sortie sur cette carte."));
            }
            return new ConsoleReply(found.stream()
                    .map(teleporter -> ConsoleLine.info("Cellule " + teleporter.location().cellId() + " vers la carte "
                            + teleporter.destination().mapId() + ", cellule " + teleporter.destination().cellId()))
                    .toList(), Optional.empty());
        }
        String action = arguments.getFirst().toUpperCase(Locale.ROOT);
        return switch (action) {
            case "ADD" -> addExit(admin, arguments);
            case "DEL" -> removeExit(admin, arguments);
            default -> error(EXIT_USAGE);
        };
    }

    private ConsoleReply addExit(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> mapId = arguments.size() == 3 ? number(arguments.get(1)) : Optional.empty();
        Optional<Integer> cellId = arguments.size() == 3 ? number(arguments.get(2)) : Optional.empty();
        if (mapId.isEmpty() || cellId.isEmpty()) {
            return error(EXIT_USAGE + " : la sortie est posée sur ta cellule");
        }
        Optional<GameMap> target = maps.findById(mapId.get());
        if (target.isEmpty()) {
            return error("Aucune carte numéro " + mapId.get() + ".");
        }
        if (!MapLayout.of(target.get()).isWalkable(cellId.get())) {
            return error("La cellule " + cellId.get() + " de la carte " + mapId.get() + " n'est pas praticable.");
        }
        teleporters.save(new Teleporter(new MapPosition(admin.mapId(), admin.cellId()),
                new MapPosition(mapId.get(), cellId.get())));
        return success("La cellule " + admin.cellId() + " mène maintenant à la carte " + mapId.get() + ", cellule "
                + cellId.get() + ". Enregistré dans la base monde ; quitte ta cellule puis reviens dessus pour "
                + "l'essayer.");
    }

    private ConsoleReply removeExit(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> cellId = arguments.size() == 2 ? number(arguments.get(1))
                : Optional.of(admin.cellId()).filter(c -> arguments.size() == 1);
        if (cellId.isEmpty() || cellId.get() < 0) {
            return error(EXIT_USAGE);
        }
        MapPosition location = new MapPosition(admin.mapId(), cellId.get());
        if (teleporters.findAt(location).isEmpty()) {
            return error("Aucune sortie sur la cellule " + cellId.get() + ".");
        }
        teleporters.remove(location);
        return success("Sortie de la cellule " + cellId.get() + " retirée. Enregistré dans la base monde.");
    }
}
