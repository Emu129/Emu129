package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;

import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/** Un dragon derrière la grille d'un étage : qui a relevé le défi ne l'y voit plus. Il ne parle pas. */
record CagedDragon(int floor, String name, int gfx) {

    private static final int DRAGONS = 20850;
    private static final int CAGE = 107;

    static List<CagedDragon> readAll() {
        return SeasonTable.read(CagedDragon.class, "caged_dragons.csv").stream().map(row -> new CagedDragon(
                Integer.parseInt(row.get("floor")), row.get("name"), Integer.parseInt(row.get("gfx")))).toList();
    }

    int id() {
        return DRAGONS + floor;
    }

    void install(PluginWorld world, PluginPlayers players) {
        world.addNpc(TowerInhabitant.of(Map.of("id", String.valueOf(id()), "name", name, "gfx", String.valueOf(gfx),
                "colors", "", "artwork", "", "question", "0")));
        world.placeNpc(new NpcSpawn(id(), new MapPosition(TowerRoom.ofFloor(floor).mapId(), CAGE), Orientation.SOUTH_EAST));
        world.veilNpc(id(), player -> players.finishedQuests(player).contains(TowerFloor.idOf(floor)));
    }

    String npcTexts() {
        return "N.d[%d] = {n: \"%s\", a: []};%n".formatted(id(), name);
    }
}
