package fr.emu129.infrastructure.persistence;

import java.util.Objects;
import java.util.Set;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.KnownZaapRepository;
import fr.emu129.domain.character.CharacterId;

/** Zaaps découverts, dans la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcKnownZaapRepository implements KnownZaapRepository {

    private final JdbcClient jdbc;

    public JdbcKnownZaapRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Set<Integer> findKnown(CharacterId id) {
        return jdbc.sql("SELECT map_id FROM character_zaaps WHERE character_id = ?")
                .param(id.value())
                .query(Integer.class)
                .set();
    }

    @Override
    public void add(CharacterId id, int mapId) {
        jdbc.sql("INSERT INTO character_zaaps (character_id, map_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(id.value(), mapId)
                .update();
    }
}
