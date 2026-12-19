package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.TitleRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Title;

/** Titres des personnages, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcTitleRepository implements TitleRepository {

    private final JdbcClient jdbc;

    public JdbcTitleRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Title> owned(CharacterId characterId) {
        return jdbc.sql("SELECT title_id, parameter FROM character_titles WHERE character_id = ? ORDER BY title_id")
                .param(characterId.value())
                .query((row, rowNumber) -> new Title(row.getInt("title_id"), row.getString("parameter")))
                .list();
    }

    @Override
    public Optional<Title> worn(CharacterId characterId) {
        return jdbc.sql("SELECT title_id, parameter FROM character_titles WHERE character_id = ? AND worn")
                .param(characterId.value())
                .query((row, rowNumber) -> new Title(row.getInt("title_id"), row.getString("parameter")))
                .optional();
    }

    @Override
    public void grantAndWear(CharacterId characterId, Title title) {
        // L'ancien titre porté d'abord : un seul titre porté par personnage (index unique).
        takeOff(characterId);
        jdbc.sql("""
                INSERT INTO character_titles (character_id, title_id, parameter, worn) VALUES (?, ?, ?, TRUE)
                ON CONFLICT (character_id, title_id) DO UPDATE SET parameter = excluded.parameter, worn = TRUE""")
                .params(characterId.value(), title.id(), title.parameter())
                .update();
    }

    @Override
    public void wear(CharacterId characterId, Optional<Integer> titleId) {
        takeOff(characterId);
        titleId.ifPresent(id -> jdbc.sql(
                        "UPDATE character_titles SET worn = TRUE WHERE character_id = ? AND title_id = ?")
                .params(characterId.value(), id)
                .update());
    }

    @Override
    public boolean revoke(CharacterId characterId, int titleId) {
        return jdbc.sql("DELETE FROM character_titles WHERE character_id = ? AND title_id = ?")
                .params(characterId.value(), titleId)
                .update() > 0;
    }

    private void takeOff(CharacterId characterId) {
        jdbc.sql("UPDATE character_titles SET worn = FALSE WHERE character_id = ? AND worn")
                .param(characterId.value())
                .update();
    }
}
