package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.temporis.common.SeasonTable;

/** Un souvenir des héros : le joueur y tient le rôle de l'un d'eux, les autres se battent à ses côtés. */
record FloorScene(MapPosition place, SummonedMonster role, List<SummonedMonster> allies, Optional<FightPlaces> places) {

    FloorScene {
        allies = List.copyOf(allies);
    }

    static Optional<FloorScene> of(String floor) {
        return SeasonTable.read(FloorScene.class, "tower_scenes.csv").stream()
                .filter(row -> row.get("floor").equals(floor)).findFirst().map(FloorScene::of);
    }

    private static FloorScene of(Map<String, String> row) {
        return new FloorScene(new MapPosition(Integer.parseInt(row.get("map")), Integer.parseInt(row.get("cell"))),
                monsters(row.get("role")).getFirst(), monsters(row.get("allies")),
                Optional.of(new FightPlaces(cells(row.get("challengers")), cells(row.get("defenders"))))
                        .filter(places -> places.fits(1, 1)));
    }

    private static List<Integer> cells(String written) {
        return written.isEmpty() ? List.of() : Arrays.stream(written.split(",")).map(Integer::valueOf).toList();
    }

    static List<SummonedMonster> monsters(String written) {
        return TowerFloor.pairs(written).map(pair -> new SummonedMonster(pair[0], pair[1])).toList();
    }

    /** @param back où revient le joueur qui a gagné */
    ArrangedFight.Scene leadingBackTo(MapPosition back) {
        return new ArrangedFight.Scene(place, role, back, places);
    }
}
