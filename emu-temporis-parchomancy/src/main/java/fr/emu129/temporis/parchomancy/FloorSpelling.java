package fr.emu129.temporis.parchomancy;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Un mot à écrire sur un sol de lettres : celle où le joueur s'arrête s'ajoute, celles qu'il traverse ne comptent pas.
 *
 * @param letters lettre de chaque dalle
 */
record FloorSpelling(String word, Map<Integer, Character> letters) implements FloorWalk {

    private static final int FIRST_TILE = 152;
    /** D'une dalle à sa voisine, dans une rangée puis d'une rangée à l'autre. */
    private static final int NEXT_IN_ROW = 15;
    private static final int NEXT_ROW = 14;

    FloorSpelling {
        letters = Map.copyOf(letters);
        if (word.isEmpty() || !hasEveryLetter(letters, word)) {
            throw new IllegalArgumentException("Nobody can write " + word + " with these letters");
        }
    }

    private static boolean hasEveryLetter(Map<Integer, Character> letters, String word) {
        return word.chars().allMatch(letter -> letters.containsValue((char) letter));
    }

    static FloorSpelling of(String floor) {
        Map<String, String> row = SeasonTable.read(FloorSpelling.class, "tower_grids.csv").stream()
                .filter(grid -> grid.get("floor").equals(floor)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No letters at floor " + floor));
        return new FloorSpelling(row.get("word"), tiles(row.get("letters")));
    }

    private static Map<Integer, Character> tiles(String written) {
        Map<Integer, Character> tiles = new HashMap<>();
        String[] rows = written.split(",");
        for (int row = 0; row < rows.length; row++) {
            for (int rank = 0; rank < rows[row].length(); rank++) {
                tiles.put(FIRST_TILE + row * NEXT_ROW + rank * NEXT_IN_ROW, rows[row].charAt(rank));
            }
        }
        return tiles;
    }

    @Override
    public StepWatcher watch(Steps steps, TowerRoom room, PluginPlayers players) {
        Map<CharacterId, String> begun = new ConcurrentHashMap<>();
        return (player, cells) -> {
            if (!players.finishedQuests(player).contains(steps.quest())) {
                players.startQuest(player, steps.quest());
                Optional.ofNullable(letters.get(cells.getLast()))
                        .ifPresent(letter -> write(player, letter, steps, players, begun));
            }
            return Optional.<MapPosition>empty();
        };
    }

    private void write(CharacterId player, char letter, Steps steps, PluginPlayers players, Map<CharacterId, String> begun) {
        String written = begun.getOrDefault(player, "") + letter;
        if (!word.startsWith(written)) {
            begun.remove(player);
            players.tell(player, "Vous écrivez : %s. Ce n'est pas le mot, tout s'efface.".formatted(written));
        } else if (written.equals(word)) {
            begun.remove(player);
            players.tell(player, "Vous écrivez : %s. C'est le mot !".formatted(written));
            players.completeObjective(player, steps.objective());
        } else {
            begun.put(player, written);
            players.tell(player, "Vous écrivez : %s...".formatted(written));
        }
    }

    @Override
    public String task() {
        return "Écrire le mot du maître, en s'arrêtant sur les lettres du sol.";
    }
}
