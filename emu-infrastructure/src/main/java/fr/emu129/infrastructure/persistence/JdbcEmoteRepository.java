package fr.emu129.infrastructure.persistence;

import java.util.Objects;
import java.util.Set;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.EmoteRepository;
import fr.emu129.domain.character.CharacterId;

/** Attitudes apprises, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcEmoteRepository implements EmoteRepository {

    private final JdbcClient jdbc;

    public JdbcEmoteRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Set<Integer> learned(CharacterId characterId) {
        return jdbc.sql("SELECT emote_id FROM character_emotes WHERE character_id = ?")
                .param(characterId.value())
                .query((row, rowNumber) -> row.getInt("emote_id"))
                .set();
    }

    @Override
    public boolean learn(CharacterId characterId, int emoteId) {
        return jdbc.sql("INSERT INTO character_emotes (character_id, emote_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(characterId.value(), emoteId)
                .update() > 0;
    }
}
