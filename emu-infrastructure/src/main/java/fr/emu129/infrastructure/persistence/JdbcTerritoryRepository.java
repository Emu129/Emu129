package fr.emu129.infrastructure.persistence;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.TerritoryRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.conquest.Territories;
import fr.emu129.domain.conquest.Village;
import fr.emu129.domain.conquest.VillageHeart;

/** Zones à conquérir et villages, dans la base monde. */
public final class JdbcTerritoryRepository implements TerritoryRepository {

    private final JdbcTemplate jdbc;

    public JdbcTerritoryRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Territories load() {
        Map<Integer, Set<Integer>> neighbours = new HashMap<>();
        jdbc.query("SELECT sub_area_id FROM conquest_territories",
                row -> { neighbours.put(row.getInt("sub_area_id"), new HashSet<>()); });
        jdbc.query("SELECT sub_area_id, neighbour_id FROM conquest_neighbours",
                row -> { neighbours.get(row.getInt("sub_area_id")).add(row.getInt("neighbour_id")); });
        Map<Integer, Set<MapPosition>> doors = new HashMap<>();
        jdbc.query("SELECT sub_area_id, map_id, cell_id FROM conquest_village_doors",
                row -> { doors.computeIfAbsent(row.getInt("sub_area_id"), id -> new HashSet<>())
                        .add(new MapPosition(row.getInt("map_id"), row.getInt("cell_id"))); });
        List<Village> villages = jdbc.query("SELECT * FROM conquest_villages ORDER BY sub_area_id",
                (row, rowNumber) -> new Village(row.getInt("sub_area_id"),
                        new VillageHeart(new MapPosition(row.getInt("heart_map_id"), row.getInt("heart_cell_id")),
                                row.getInt("bonta_heart_id"), row.getInt("brakmar_heart_id")),
                        row.getInt("door_map_id"), doors.getOrDefault(row.getInt("sub_area_id"), Set.of()),
                        new MapPosition(row.getInt("arrival_map_id"), row.getInt("arrival_cell_id")),
                        Alignment.fromId(row.getInt("founder")).orElseThrow()));
        return new Territories(pairs("SELECT id, area_id FROM sub_areas"), neighbours, villages,
                pairs("SELECT bonta_monster_id, brakmar_monster_id FROM conquest_village_guards"));
    }

    private Map<Integer, Integer> pairs(String sql) {
        Map<Integer, Integer> pairs = new HashMap<>();
        jdbc.query(sql, row -> { pairs.put(row.getInt(1), row.getInt(2)); });
        return pairs;
    }
}
