package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.fight.AddedMap;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Les cartes de la tour, dessinées pour la saison (tower_maps.csv) : ses salles, et le lac où elle se dresse, que le jeu a
 * sans elle. Le client reçoit une version à lui de chacune ; elles ne sont pas chiffrées.
 */
final class TowerMaps {

    private static final int CANIA = 8;
    private static final String CANIA_NAME = "Plaine de Cania";
    private static final String CONTINENT = "Continent Amaknien";
    private static final String NO_KEY = "";

    private TowerMaps() {
    }

    static void install(PluginWorld world) {
        SeasonTable.read(TowerMaps.class, "tower_maps.csv").forEach(row -> world.addMap(map(row)));
    }

    private static AddedMap map(Map<String, String> row) {
        int subArea = number(row, "sub_area");
        GameMap map = new GameMap(number(row, "id"), row.get("version"), NO_KEY, number(row, "width"),
                number(row, "height"), new MapCoordinates(number(row, "x"), number(row, "y"), subArea), row.get("cells"));
        return new AddedMap(new MapPlace(map, CANIA_NAME, CANIA_NAME, CONTINENT), CANIA,
                new MapCapabilities(number(row, "capabilities")), row.get("challengers").isEmpty() ? Optional.empty()
                        : Optional.of(new FightPlaces(cells(row, "challengers"), cells(row, "defenders"))));
    }

    private static List<Integer> cells(Map<String, String> row, String column) {
        return Arrays.stream(row.get(column).split(",")).map(Integer::valueOf).toList();
    }

    private static int number(Map<String, String> row, String column) {
        return Integer.parseInt(row.get(column));
    }
}
