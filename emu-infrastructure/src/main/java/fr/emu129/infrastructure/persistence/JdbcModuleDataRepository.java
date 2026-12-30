package fr.emu129.infrastructure.persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.ModuleDataRepository;
import fr.emu129.domain.character.CharacterId;

/** Données des modules de gameplay, dans la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcModuleDataRepository implements ModuleDataRepository {

    private final JdbcClient jdbc;

    public JdbcModuleDataRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Map<String, String> find(CharacterId owner, String module) {
        Map<String, String> found = new HashMap<>();
        jdbc.sql("SELECT name, value FROM module_data WHERE character_id = ? AND module = ?")
                .params(owner.value(), module)
                .query(row -> {
                    found.put(row.getString("name"), row.getString("value"));
                });
        return Map.copyOf(found);
    }

    @Override
    public void save(CharacterId owner, String module, String name, String value) {
        jdbc.sql("""
                        INSERT INTO module_data (character_id, module, name, value) VALUES (?, ?, ?, ?)
                        ON CONFLICT (character_id, module, name) DO UPDATE SET value = excluded.value""")
                .params(owner.value(), module, name, value).update();
    }

    @Override
    public void delete(CharacterId owner, String module, String name) {
        jdbc.sql("DELETE FROM module_data WHERE character_id = ? AND module = ? AND name = ?")
                .params(owner.value(), module, name).update();
    }

    @Override
    public Map<String, String> findShared(String module) {
        Map<String, String> found = new HashMap<>();
        jdbc.sql("SELECT name, value FROM module_shared_data WHERE module = ?").params(module)
                .query(row -> {
                    found.put(row.getString("name"), row.getString("value"));
                });
        return Map.copyOf(found);
    }

    @Override
    public void saveShared(String module, String name, String value) {
        jdbc.sql("""
                        INSERT INTO module_shared_data (module, name, value) VALUES (?, ?, ?)
                        ON CONFLICT (module, name) DO UPDATE SET value = excluded.value""")
                .params(module, name, value).update();
    }
}
