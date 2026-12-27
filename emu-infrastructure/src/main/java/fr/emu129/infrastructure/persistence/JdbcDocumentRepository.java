package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.DocumentRepository;
import fr.emu129.domain.world.ReadableDocument;

/** Documents du décor de la base monde (tables documents et map_documents). */
public final class JdbcDocumentRepository implements DocumentRepository {

    private final JdbcTemplate jdbc;

    public JdbcDocumentRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Map<Integer, ReadableDocument> findOnMap(int mapId) {
        Map<Integer, ReadableDocument> found = new HashMap<>();
        jdbc.query("SELECT m.cell_id, d.id, d.version, d.quest_id FROM map_documents m "
                        + "JOIN documents d ON d.id = m.document_id WHERE m.map_id = ?",
                row -> {
                    found.put(row.getInt("cell_id"), document(row));
                }, mapId);
        return found;
    }

    static ReadableDocument document(ResultSet row) throws SQLException {
        int questId = row.getInt("quest_id");
        OptionalInt quest = row.wasNull() ? OptionalInt.empty() : OptionalInt.of(questId);
        return new ReadableDocument(row.getInt("id"), row.getString("version"), quest);
    }
}
