package fr.emu129.infrastructure.persistence;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.ClassStatueRepository;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.world.ClassStatue;
import fr.emu129.domain.world.MapPosition;

/** Statues de classe de la base monde (table class_statues). */
public final class JdbcClassStatueRepository implements ClassStatueRepository {

    private final JdbcTemplate jdbc;

    public JdbcClassStatueRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Map<Breed, ClassStatue> findAll() {
        Map<Breed, ClassStatue> statues = new EnumMap<>(Breed.class);
        jdbc.query("SELECT * FROM class_statues", row -> {
            statues.put(Breed.fromId(row.getInt("breed_id")).orElseThrow(), new ClassStatue(
                    new MapPosition(row.getInt("incarnam_map_id"), row.getInt("incarnam_cell_id")),
                    new MapPosition(row.getInt("astrub_map_id"), row.getInt("astrub_cell_id"))));
        });
        return statues;
    }
}
