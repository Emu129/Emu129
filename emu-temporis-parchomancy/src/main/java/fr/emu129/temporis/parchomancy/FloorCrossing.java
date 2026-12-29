package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Une salle à traverser, de l'escalier de droite à celui de gauche.
 *
 * @param spikes cellules où un pas blesse
 * @param total  somme exacte à faire en marchant sur les dalles chiffrées ; 0 s'il suffit de passer
 * @param digits chiffre de chaque dalle
 */
record FloorCrossing(Set<Integer> spikes, int total, Map<Integer, Integer> digits) implements FloorTrial {

    /**
     * Ce qu'un pas sur les pics prend de vie, en pour cent : inventé, la vidéo n'en montre pas. Un chemin les évite tous.
     */
    private static final int SPIKE_DAMAGE = 50;
    private static final int FIRST_TILE = 123;
    /** D'une dalle à sa voisine, dans une ligne puis d'une ligne à l'autre. */
    private static final int NEXT_IN_ROW = 15;
    private static final int NEXT_ROW = 14;

    FloorCrossing {
        spikes = Set.copyOf(spikes);
        digits = Map.copyOf(digits);
    }

    static FloorCrossing of(String floor) {
        Map<String, String> row = SeasonTable.read(FloorCrossing.class, "tower_grids.csv").stream()
                .filter(grid -> grid.get("floor").equals(floor)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No room to cross at floor " + floor));
        return new FloorCrossing(Arrays.stream(row.get("spikes").split(",")).filter(cell -> !cell.isEmpty())
                .map(Integer::valueOf).collect(Collectors.toSet()),
                row.get("total").isEmpty() ? 0 : Integer.parseInt(row.get("total")), tiles(row.get("digits")));
    }

    private static Map<Integer, Integer> tiles(String written) {
        Map<Integer, Integer> tiles = new HashMap<>();
        String[] rows = written.split(",");
        for (int row = 0; row < rows.length; row++) {
            for (int rank = 0; rank < rows[row].length(); rank++) {
                tiles.put(FIRST_TILE + row * NEXT_ROW + rank * NEXT_IN_ROW, rows[row].charAt(rank) - '0');
            }
        }
        return tiles;
    }

    /** Suit les joueurs dans la salle. Celui qui l'a déjà traversée ne craint plus rien. */
    StepWatcher watch(Steps steps, TowerRoom room, PluginPlayers players) {
        Map<CharacterId, Integer> counts = new ConcurrentHashMap<>();
        return (player, cells) -> {
            if (players.finishedQuests(player).contains(steps.quest())) {
                return Optional.empty();
            }
            players.startQuest(player, steps.quest());
            if (cells.stream().filter(spikes::contains).anyMatch(spike -> !stab(player, players))) {
                return Optional.of(room.entrance());
            }
            return total == 0 ? arrive(player, cells, steps, room, players)
                    : count(player, cells, steps, room, players, counts);
        };
    }

    /** @return faux s'il ne tient plus debout */
    private static boolean stab(CharacterId player, PluginPlayers players) {
        boolean stands = players.hurt(player, SPIKE_DAMAGE);
        players.tell(player, stands ? "Les pics vous prennent la moitié de votre vie !"
                : "Les pics ont eu raison de vous. Reprenez des forces avant de recommencer.");
        return stands;
    }

    private static Optional<MapPosition> arrive(CharacterId player, List<Integer> cells, Steps steps, TowerRoom room,
                                                PluginPlayers players) {
        if (room.isAcross(cells.getLast())) {
            players.completeObjective(player, steps.objective());
        }
        return Optional.empty();
    }

    private Optional<MapPosition> count(CharacterId player, List<Integer> cells, Steps steps, TowerRoom room,
                                        PluginPlayers players, Map<CharacterId, Integer> counts) {
        int walked = cells.stream().mapToInt(cell -> digits.getOrDefault(cell, 0)).sum();
        int count = walked + counts.getOrDefault(player, 0);
        boolean inside = digits.containsKey(cells.getLast());
        if (inside) {
            counts.put(player, count);
            players.tell(player, "Votre compte : %d.".formatted(count));
            return Optional.empty();
        }
        if (count == 0) {
            return Optional.empty();
        }
        if (!room.isAcross(cells.getLast())) {
            // Entre la grille et l'escalier : le compte tient tant qu'il n'est pas rendu.
            counts.put(player, count);
            return Optional.empty();
        }
        counts.remove(player);
        if (count == total) {
            return arrive(player, cells, steps, room, players);
        }
        players.tell(player, "Votre compte est de %d : ce n'est pas la réponse. Recommencez.".formatted(count));
        return Optional.of(room.entrance());
    }

    @Override
    public List<QuestObjective> objectives(int firstObjective) {
        return List.of(FloorTrial.freeText(firstObjective));
    }

    @Override
    public void install(PluginWorld world, Steps steps, TowerDoors doors) {
        // Rien à accepter : l'épreuve commence au premier pas.
    }

    @Override
    public List<Integer> choices(Steps steps, TowerDoors doors) {
        return List.of(steps.leave());
    }

    @Override
    public String acceptance() {
        return "";
    }

    @Override
    public String task() {
        return "Traverser la salle, jusqu'à l'escalier qui descend.";
    }

    @Override
    public String dialogTexts(int floor) {
        return "";
    }
}
