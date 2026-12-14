package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.domain.character.BoostCosts;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.SpellTemplate;

/** Progression des classes de la base monde, gardée en mémoire après la première lecture. */
public final class JdbcBreedRepository implements BreedRepository {

    private final JdbcTemplate jdbc;
    private final Map<Breed, BreedProgression> cache = new ConcurrentHashMap<>();

    public JdbcBreedRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public BreedProgression progressionOf(Breed breed) {
        return cache.computeIfAbsent(breed, this::load);
    }

    private BreedProgression load(Breed breed) {
        Map<Integer, String> names = new LinkedHashMap<>();
        Map<Integer, List<Integer>> requiredLevels = new LinkedHashMap<>();
        jdbc.query("""
                        SELECT s.id, s.name, l.required_level
                        FROM breed_spells b
                        JOIN spells s ON s.id = b.spell_id
                        JOIN spell_levels l ON l.spell_id = s.id
                        WHERE b.breed_id = ?
                        ORDER BY b.position, l.grade""",
                row -> {
                    int spellId = row.getInt("id");
                    names.put(spellId, row.getString("name"));
                    requiredLevels.computeIfAbsent(spellId, id -> new ArrayList<>()).add(row.getInt("required_level"));
                }, breed.id());
        List<SpellTemplate> spells = names.entrySet().stream()
                .map(entry -> new SpellTemplate(entry.getKey(), entry.getValue(), requiredLevels.get(entry.getKey())))
                .toList();

        Map<Characteristic, List<BoostCosts.Tier>> tiers = new EnumMap<>(Characteristic.class);
        jdbc.query("""
                        SELECT characteristic, from_value, cost, gain FROM breed_characteristic_costs
                        WHERE breed_id = ? ORDER BY characteristic, from_value""",
                row -> {
                    tiers.computeIfAbsent(Characteristic.valueOf(row.getString("characteristic")),
                            characteristic -> new ArrayList<>())
                            .add(new BoostCosts.Tier(row.getInt("from_value"), row.getInt("cost"), row.getInt("gain")));
                }, breed.id());
        return new BreedProgression(spells, BoostCosts.of(tiers));
    }
}
