package fr.emu129.server.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import fr.emu129.core.character.Breed;
import fr.emu129.core.character.CharacterRepository;
import fr.emu129.core.character.GameCharacter;
import fr.emu129.core.character.NewCharacter;

/** SQL standard uniquement : fonctionne tel quel sur SQLite et PostgreSQL. */
@Repository
public class JdbcCharacterRepository implements CharacterRepository {

    private static final String COLUMNS = "id, account_id, name, breed, sex, level, gfx_id, "
            + "color1, color2, color3, kamas, map_id, cell_id";

    private final JdbcClient jdbc;

    public JdbcCharacterRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<GameCharacter> findByAccount(long accountId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM characters WHERE account_id = ? ORDER BY id")
                .param(accountId)
                .query(JdbcCharacterRepository::map)
                .list();
    }

    @Override
    public Optional<GameCharacter> findById(long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM characters WHERE id = ?")
                .param(id)
                .query(JdbcCharacterRepository::map)
                .optional();
    }

    @Override
    public boolean existsByName(String name) {
        return jdbc.sql("SELECT COUNT(*) FROM characters WHERE LOWER(name) = LOWER(?)")
                .param(name)
                .query(Long.class)
                .single() > 0;
    }

    @Override
    public int countByAccount(long accountId) {
        return jdbc.sql("SELECT COUNT(*) FROM characters WHERE account_id = ?")
                .param(accountId)
                .query(Integer.class)
                .single();
    }

    @Override
    public GameCharacter insert(NewCharacter c) {
        long id = jdbc.sql("""
                        INSERT INTO characters (account_id, name, breed, sex, level, gfx_id,
                                                color1, color2, color3, kamas, map_id, cell_id)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        RETURNING id""")
                .params(c.accountId(), c.name(), c.breed().id(), c.sex(), c.level(), c.gfxId(),
                        c.color1(), c.color2(), c.color3(), c.kamas(), c.mapId(), c.cellId())
                .query(Long.class)
                .single();
        return new GameCharacter(id, c.accountId(), c.name(), c.breed(), c.sex(), c.level(), c.gfxId(),
                c.color1(), c.color2(), c.color3(), c.kamas(), c.mapId(), c.cellId());
    }

    @Override
    public void delete(long id) {
        jdbc.sql("DELETE FROM characters WHERE id = ?").param(id).update();
    }

    private static GameCharacter map(ResultSet rs, int row) throws SQLException {
        return new GameCharacter(
                rs.getLong("id"),
                rs.getLong("account_id"),
                rs.getString("name"),
                Breed.fromId(rs.getInt("breed")).orElseThrow(),
                rs.getInt("sex"),
                rs.getInt("level"),
                rs.getInt("gfx_id"),
                rs.getInt("color1"),
                rs.getInt("color2"),
                rs.getInt("color3"),
                rs.getLong("kamas"),
                rs.getInt("map_id"),
                rs.getInt("cell_id"));
    }
}
