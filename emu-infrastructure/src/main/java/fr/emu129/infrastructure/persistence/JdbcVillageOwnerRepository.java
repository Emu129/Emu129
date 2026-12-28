package fr.emu129.infrastructure.persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.VillageOwnerRepository;
import fr.emu129.domain.alignment.Alignment;

/** Villages pris, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcVillageOwnerRepository implements VillageOwnerRepository {

    private final JdbcClient jdbc;

    public JdbcVillageOwnerRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Map<Integer, Alignment> findAll() {
        Map<Integer, Alignment> owners = new HashMap<>();
        jdbc.sql("SELECT sub_area_id, alignment FROM village_owners").query((row, rowNumber) -> owners.put(
                row.getInt("sub_area_id"), Alignment.fromId(row.getInt("alignment")).orElseThrow())).list();
        return owners;
    }

    @Override
    public void save(int subAreaId, Alignment city) {
        jdbc.sql("""
                        INSERT INTO village_owners (sub_area_id, alignment) VALUES (?, ?)
                        ON CONFLICT (sub_area_id) DO UPDATE SET alignment = excluded.alignment""")
                .params(subAreaId, city.id()).update();
    }
}
