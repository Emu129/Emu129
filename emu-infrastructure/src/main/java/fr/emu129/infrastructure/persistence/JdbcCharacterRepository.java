package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;

/** SQL standard uniquement : identique sur SQLite et PostgreSQL. Couleur par défaut stockée -1. */
public final class JdbcCharacterRepository implements CharacterRepository {

    private static final String COLUMNS = "id, account_id, name, breed, gender, level, "
            + "experience, characteristic_points, spell_points, "
            + "primary_color, secondary_color, tertiary_color, kamas, map_id, cell_id";
    private static final int DEFAULT_COLOR = -1;

    private final JdbcClient jdbc;

    public JdbcCharacterRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<PlayerCharacter> findByAccount(AccountId accountId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM characters WHERE account_id = ? ORDER BY id")
                .param(accountId.value())
                .query(JdbcCharacterRepository::toCharacter)
                .list();
    }

    @Override
    public Optional<PlayerCharacter> findById(CharacterId id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM characters WHERE id = ?")
                .param(id.value())
                .query(JdbcCharacterRepository::toCharacter)
                .optional();
    }

    @Override
    public boolean existsByName(CharacterName name) {
        return jdbc.sql("SELECT COUNT(*) FROM characters WHERE LOWER(name) = LOWER(?)")
                .param(name.value())
                .query(Long.class)
                .single() > 0;
    }

    @Override
    public int countByAccount(AccountId accountId) {
        return jdbc.sql("SELECT COUNT(*) FROM characters WHERE account_id = ?")
                .param(accountId.value())
                .query(Integer.class)
                .single();
    }

    @Override
    public PlayerCharacter add(CharacterDraft draft) {
        long id = jdbc.sql("""
                        INSERT INTO characters (account_id, name, breed, gender, level,
                                                experience, characteristic_points, spell_points,
                                                primary_color, secondary_color, tertiary_color,
                                                kamas, map_id, cell_id)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        RETURNING id""")
                .params(draft.accountId().value(), draft.name().value(), draft.breed().id(), draft.gender().id(),
                        draft.level().value(), draft.progress().experience(),
                        draft.progress().characteristicPoints(), draft.progress().spellPoints(),
                        toColumn(draft.colors().primary()), toColumn(draft.colors().secondary()),
                        toColumn(draft.colors().tertiary()),
                        draft.kamas().amount(), draft.position().mapId(), draft.position().cellId())
                .query(Long.class)
                .single();
        return draft.withId(new CharacterId(id));
    }

    @Override
    public void remove(CharacterId id) {
        jdbc.sql("DELETE FROM characters WHERE id = ?").param(id.value()).update();
    }

    @Override
    public void updatePosition(CharacterId id, MapPosition position) {
        jdbc.sql("UPDATE characters SET map_id = ?, cell_id = ? WHERE id = ?")
                .params(position.mapId(), position.cellId(), id.value())
                .update();
    }

    private static int toColumn(Color color) {
        return color.rgb().orElse(DEFAULT_COLOR);
    }

    private static PlayerCharacter toCharacter(ResultSet row, int rowNumber) throws SQLException {
        return new PlayerCharacter(
                new CharacterId(row.getLong("id")),
                new AccountId(row.getLong("account_id")),
                new CharacterName(row.getString("name")),
                Breed.fromId(row.getInt("breed")).orElseThrow(() -> new SQLException("Unknown breed")),
                Gender.fromId(row.getInt("gender")).orElseThrow(() -> new SQLException("Unknown gender")),
                new Level(row.getInt("level")),
                new Progress(row.getLong("experience"), row.getInt("characteristic_points"),
                        row.getInt("spell_points")),
                new Colors(Color.of(row.getInt("primary_color")), Color.of(row.getInt("secondary_color")),
                        Color.of(row.getInt("tertiary_color"))),
                new Kamas(row.getLong("kamas")),
                new MapPosition(row.getInt("map_id"), row.getInt("cell_id")));
    }
}
