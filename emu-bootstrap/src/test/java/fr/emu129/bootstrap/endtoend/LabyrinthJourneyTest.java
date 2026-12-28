package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.protocol.codec.PathCodec;

/** Les labyrinthes du Minotoror et du Dragon Cochon, de l'entrée à la récompense. */
class LabyrinthJourneyTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int LORKOS = 783;
    private static final int FWOUED = 784;
    private static final int MINOTOROR_MAZE_KEY = 7924;
    private static final int GAMINO_HAIR = 8311;
    private static final int MOMINOTOR = 831;
    private static final int DEMINOBOULE = 832;
    private static final int MOMINOTOR_RELIC = 8305;
    private static final int DEMINOBOULE_RELIC = 8306;
    private static final int GRAVEYARD = 9558;
    private static final int MINOTOROR_HEART = 9557;
    private static final int PIG_MAZE_KEY = 7511;
    private static final int PIG_LAIR_KEY = 8320;
    private static final int PIG_HEART = 9395;
    private static final int PIG_CROSSROADS = 8545;
    private static final String PULL_LEVER = ";179";
    /** Combien de salles un joueur qui choisit ses portes au hasard peut traverser avant le centre. */
    private static final int MANY_ROOMS = 3_000;
    /** Direction du client selon l'écart entre deux cellules voisines. */
    private static final Map<Integer, Integer> DIRECTIONS = Map.of(15, 1, 14, 3, -15, 5, -14, 7);

    @Autowired
    private MapRepository maps;

    @Test
    void theMinotororIsReachedByTwoPlayersWithBothRelics() throws Exception {
        try (TestPlayer thesee = newPlayer("Theseus", IOP); TestPlayer ariane = newPlayer("Ariadne", IOP)) {
            for (TestPlayer player : List.of(thesee, ariane)) {
                player.command("ITEM " + MINOTOROR_MAZE_KEY + " 1");
                greet(player, 9538, LORKOS);
                teleportedBy(player, 3204, 2844, 9876);
            }
            askForTheGraveyard(ariane);
            teleportNowhere(ariane);
            ariane.command("ITEM " + GAMINO_HAIR + " 1");
            askForTheGraveyard(ariane);
            teleportedBy(ariane, 3215, 7656, GRAVEYARD);
            assertThat(carried(ariane, GAMINO_HAIR)).isZero();

            // Thésée attend devant la porte du bas de la salle du haut ; Ariane tire le levier du haut du cimetière.
            assertThat(passes(thesee, 9572, 443, 457)).as("closed").isFalse();
            goTo(ariane, GRAVEYARD, stepBefore(77, 62));
            ariane.client().send("GA50078" + PULL_LEVER);
            assertThat(readUntilPrefix(thesee.client(), "GDC443;aaG")).isNotEmpty();
            assertThat(passes(thesee, 9572, 443, 457)).as("opened by the lever").isTrue();

            defeatGuardian(thesee, MOMINOTOR);
            defeatGuardian(thesee, DEMINOBOULE);
            assertThat(carried(thesee, MOMINOTOR_RELIC)).isEqualTo(1);
            assertThat(carried(thesee, DEMINOBOULE_RELIC)).isEqualTo(1);

            goTo(thesee, 9576, stepBefore(441, 455));
            goTo(ariane, 9571, stepBefore(428, 442));
            ariane.client().send("GA500399" + PULL_LEVER);
            assertThat(readUntilPrefix(thesee.client(), "GDC441;aaG")).isNotEmpty();
            assertThat(passes(thesee, 9576, 441, 455)).as("way to the heart").isTrue();

            assertThat(greet(thesee, MINOTOROR_HEART, LORKOS)).startsWith("DQ3208").contains("2837");
            answer(thesee, 3208, 2837, 3209);
            List<String> room = teleportedBy(thesee, 3209, 2838, 9880);
            assertThat(carried(thesee, MOMINOTOR_RELIC) + carried(thesee, DEMINOBOULE_RELIC)).isZero();
            winTheRoom(thesee, 9880, room);
            assertThat(mapOf(thesee)).isEqualTo(9877);
            assertThat(greet(thesee, 9877, LORKOS)).startsWith("DQ3210");
        }
    }

    @Test
    void theDragonPigIsReachedThroughItsMovingDoors() throws Exception {
        try (TestPlayer player = newPlayer("Porcher", IOP)) {
            player.command("ITEM " + PIG_MAZE_KEY + " 1").command("ITEM " + PIG_LAIR_KEY + " 1");
            greet(player, 9397, FWOUED);
            teleportedBy(player, 3216, 2847, 9396);
            assertThat(passes(player, 9396, 251, 251)).as("a slab of the hall").isTrue();

            Random choice = new Random(129);
            int room = mapOf(player);
            for (int crossed = 0; room != PIG_HEART; crossed++) {
                assertThat(crossed).as("rooms crossed").isLessThan(MANY_ROOMS);
                List<Integer> open = openDoors(goTo(player, room, 238));
                Map<Integer, Integer> exits = exitsByDoor(room);
                if (!exits.isEmpty()) {
                    exits.keySet().retainAll(open);
                }
                Map<Integer, Integer> ways = exits.isEmpty() ? freeExits(room) : exits;
                assertThat(ways).as("ways out of room " + room).isNotEmpty();
                int door = List.copyOf(ways.keySet()).get(choice.nextInt(ways.size()));
                assertThat(passes(player, room, door, ways.get(door))).as("door " + door + " of room " + room)
                        .isTrue();
                room = mapOf(player);
            }
            greet(player, PIG_HEART, FWOUED);
            List<String> arrival = teleportedBy(player, 3223, 2856, 8541);
            for (int lair : List.of(8541, 8542, PIG_CROSSROADS, 8543, 8544, 8546)) {
                assertThat(mapOf(player)).isEqualTo(lair);
                winTheRoom(player, lair, arrival);
                arrival = enterMap(player);
            }
            assertThat(passes(player, PIG_CROSSROADS, 158, 158)).as("the way opened by the four rooms").isTrue();
            for (int lair : List.of(8547, 8548, 8549)) {
                assertThat(mapOf(player)).isEqualTo(lair);
                winTheRoom(player, lair, enterMap(player));
            }
            assertThat(mapOf(player)).as("the Dragon Pig is beaten").isEqualTo(9989);
        }
    }

    private void askForTheGraveyard(TestPlayer player) throws Exception {
        assertThat(greet(player, 9876, LORKOS)).startsWith("DQ3201");
        answer(player, 3201, 2830, 3202);
        answer(player, 3202, 2831, 3203);
        answer(player, 3203, 2846, 3215);
    }

    private static void teleportNowhere(TestPlayer player) throws Exception {
        answer(player, 3215, 7656, 6789);
    }

    /** Donne cette réponse, qui mène à cette carte. @return ce qui s'y trouve */
    private static List<String> teleportedBy(TestPlayer player, int question, int answer, int map) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|" + map + '|');
        return enterMap(player);
    }

    private static List<String> enterMap(TestPlayer player) throws Exception {
        player.client().send("GI");
        return player.readThrough("GDK");
    }

    private int mapOf(TestPlayer player) {
        return database("test.db").queryForObject("SELECT map_id FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }

    /** Les portes de cette salle et la sortie que chacune cache ; vide dans les salles des dalles. */
    private Map<Integer, Integer> exitsByDoor(int map) {
        Map<Integer, Integer> exits = new TreeMap<>();
        world.query("SELECT door_cell_id, exit_cell_id FROM maze_doors WHERE map_id = ?",
                row -> { exits.put(row.getInt(1), row.getInt(2)); }, map);
        return exits;
    }

    private Map<Integer, Integer> freeExits(int map) {
        Map<Integer, Integer> exits = new TreeMap<>();
        assertThat(exitsByDoor(map)).as("room " + map + " has doors, all closed").isEmpty();
        world.queryForList("SELECT cell_id FROM map_exits WHERE map_id = ?", Integer.class, map)
                .forEach(cell -> exits.put(cell, cell));
        return exits;
    }

    private static int stepBefore(int door, int exit) {
        return 2 * door - exit;
    }

    /** Les portes ouvertes que montre la carte. */
    private static List<Integer> openDoors(List<String> arrival) {
        return arrival.stream().filter(message -> message.startsWith("GDC"))
                .flatMap(message -> Arrays.stream(message.substring("GDC".length()).split("\\|")))
                .filter(cell -> cell.contains(";aaG")).map(cell -> Integer.valueOf(cell.split(";")[0])).toList();
    }

    /** Marche jusqu'à cette sortie par cette porte (la sortie elle-même s'il n'y en a pas). @return vrai s'il sort */
    private boolean passes(TestPlayer player, int map, int door, int exit) throws Exception {
        MapLayout layout = layoutOf(map);
        int start = door == exit ? neighbourOf(layout, exit) : stepBefore(door, exit);
        while (true) {
            goTo(player, map, start);
            if (!walk(player, start, exit)) {
                return false;
            }
            player.client().send("GKK0", "BD");
            List<String> after = player.readThrough("BD");
            if (after.stream().anyMatch(message -> message.startsWith("GDM|"))) {
                return true;
            }
            // Un groupe agressif l'a surpris : il s'en défait et repart.
            assertThat(after).anyMatch(message -> message.startsWith("GJK"));
            win(player);
        }
    }

    /** @return faux si le joueur ne va pas jusqu'au bout du chemin */
    private static boolean walk(TestPlayer player, int from, int cell) throws Exception {
        int step = Math.abs(cell - from) > 15 ? (cell - from) / 2 : cell - from;
        String path = PathCodec.encode(List.of(new PathCodec.Segment(DIRECTIONS.get(step), cell)));
        player.client().send("GA001" + path);
        String reply;
        do {
            reply = player.client().read();
        } while (!reply.startsWith("GA"));
        return reply.startsWith("GA0;1;" + player.id()) && reply.endsWith(PathCodec.encodeCell(cell));
    }

    private MapLayout layoutOf(int map) {
        return MapLayout.of(maps.findById(map).orElseThrow());
    }

    private static int neighbourOf(MapLayout layout, int cell) {
        return DIRECTIONS.keySet().stream().map(step -> cell - step)
                .filter(from -> layout.isWalkable(from) && layout.areNeighbours(from, cell)).findFirst().orElseThrow();
    }

    /** Cherche ce gardien dans les salles qui entourent le centre et le vainc. */
    private void defeatGuardian(TestPlayer player, int guardian) throws Exception {
        for (int room : List.of(9575, 9576, 9577, 9556, 9561, 9562, 9563)) {
            List<String> arrival = goTo(player, room, 238);
            for (String[] group : groupsIn(arrival)) {
                if (List.of(group[4].split(",")).contains(String.valueOf(guardian))) {
                    attack(player, room, Integer.parseInt(group[0].substring(1)));
                    return;
                }
            }
        }
        throw new AssertionError("Guardian " + guardian + " is not in the maze");
    }

    private void winTheRoom(TestPlayer player, int room, List<String> arrival) throws Exception {
        List<String[]> groups = groupsIn(arrival);
        assertThat(groups).as("monsters of room " + room).isNotEmpty();
        attack(player, room, Integer.parseInt(groups.getFirst()[0].substring(1)));
    }

    /** « +cellule;orientation;bonus;id;modèles;-3;… » */
    private static List<String[]> groupsIn(List<String> arrival) {
        List<String[]> groups = new ArrayList<>();
        arrival.stream().filter(message -> message.startsWith("GM"))
                .flatMap(message -> Arrays.stream(message.split("\\|"))).map(actor -> actor.split(";"))
                .filter(actor -> actor.length > 5 && actor[5].equals("-3")).forEach(groups::add);
        return groups;
    }

    private void attack(TestPlayer player, int room, int cell) throws Exception {
        int start = neighbourOf(layoutOf(room), cell);
        goTo(player, room, start);
        assertThat(walk(player, start, cell)).as("step to the monsters of room " + room).isTrue();
        player.client().send("GKK0");
        readUntilPrefix(player.client(), "GJK");
        win(player);
    }

    /** Gagne dès la phase de placement : aucun monstre n'a le temps de jouer. */
    private static void win(TestPlayer player) throws Exception {
        player.command("WIN");
    }
}
