package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.BaseCharacteristics;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;

/** SQL standard uniquement : identique sur SQLite et PostgreSQL. Couleur par défaut stockée NULL. */
public final class JdbcCharacterRepository implements CharacterRepository {

    static final String COLUMNS = "id, account_id, name, breed, gender, level, "
            + "experience, characteristic_points, spell_points, "
            + "color_1, color_2, color_3, kamas, map_id, cell_id, "
            + "strength, vitality, wisdom, chance, agility, intelligence, "
            + "scrolled_strength, scrolled_vitality, scrolled_wisdom, scrolled_chance, scrolled_agility, "
            + "scrolled_intelligence, life_lost, energy, life_state, "
            + "alignment, alignment_level, honour, disgrace, wings_shown, specialization";
    private static final String SCROLLED_PREFIX = "scrolled_";

    private final JdbcClient jdbc;

    public JdbcCharacterRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<PlayerCharacter> findByAccount(AccountId accountId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM characters WHERE account_id = ? AND deleted_at IS NULL ORDER BY id")
                .param(accountId.value())
                .query(JdbcCharacterRepository::toCharacter)
                .list();
    }

    @Override
    public Optional<PlayerCharacter> findById(CharacterId id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM characters WHERE id = ? AND deleted_at IS NULL")
                .param(id.value())
                .query(JdbcCharacterRepository::toCharacter)
                .optional();
    }

    @Override
    public Optional<PlayerCharacter> findByName(String name) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM characters WHERE LOWER(name) = LOWER(?) AND deleted_at IS NULL")
                .param(name)
                .query(JdbcCharacterRepository::toCharacter)
                .optional();
    }

    @Override
    public boolean existsByName(CharacterName name) {
        return jdbc.sql("SELECT COUNT(*) FROM characters WHERE LOWER(name) = LOWER(?) AND deleted_at IS NULL")
                .param(name.value())
                .query(Long.class)
                .single() > 0;
    }

    @Override
    public int countByAccount(AccountId accountId) {
        return jdbc.sql("SELECT COUNT(*) FROM characters WHERE account_id = ? AND deleted_at IS NULL")
                .param(accountId.value())
                .query(Integer.class)
                .single();
    }

    @Override
    public Map<AccountId, Integer> countByAccounts() {
        Map<AccountId, Integer> counts = new HashMap<>();
        jdbc.sql("""
                SELECT account_id, COUNT(*) AS characters FROM characters
                WHERE deleted_at IS NULL GROUP BY account_id""").query(row -> {
            counts.put(new AccountId(row.getLong("account_id")), row.getInt("characters"));
        });
        return counts;
    }

    @Override
    public PlayerCharacter add(CharacterDraft draft) {
        long id = jdbc.sql("""
                        INSERT INTO characters (account_id, name, breed, gender, level,
                                                experience, characteristic_points, spell_points,
                                                color_1, color_2, color_3,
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

    @Override
    public void updateName(CharacterId id, CharacterName name) {
        jdbc.sql("UPDATE characters SET name = ? WHERE id = ?").params(name.value(), id.value()).update();
    }

    @Override
    public void updateAppearance(CharacterId id, Gender gender, Colors colors) {
        jdbc.sql("UPDATE characters SET gender = ?, color_1 = ?, color_2 = ?, color_3 = ? WHERE id = ?")
                .params(Arrays.asList(gender.id(), toColumn(colors.primary()), toColumn(colors.secondary()),
                        toColumn(colors.tertiary()), id.value())).update();
    }

    @Override
    public void updateBreed(CharacterId id, Breed breed) {
        jdbc.sql("UPDATE characters SET breed = ? WHERE id = ?").params(breed.id(), id.value()).update();
    }

    @Override
    public void updateKamas(CharacterId id, Kamas kamas) {
        jdbc.sql("UPDATE characters SET kamas = ? WHERE id = ?").params(kamas.amount(), id.value()).update();
    }

    @Override
    public void updateProgression(PlayerCharacter character) {
        BaseCharacteristics base = character.baseCharacteristics();
        jdbc.sql("""
                        UPDATE characters SET level = ?, experience = ?, characteristic_points = ?, spell_points = ?,
                                              strength = ?, vitality = ?, wisdom = ?, chance = ?, agility = ?,
                                              intelligence = ?, scrolled_strength = ?, scrolled_vitality = ?,
                                              scrolled_wisdom = ?, scrolled_chance = ?, scrolled_agility = ?,
                                              scrolled_intelligence = ?, life_lost = ?
                        WHERE id = ?""")
                .params(character.level().value(), character.progress().experience(),
                        character.progress().characteristicPoints(), character.progress().spellPoints(),
                        base.get(Characteristic.STRENGTH), base.get(Characteristic.VITALITY),
                        base.get(Characteristic.WISDOM), base.get(Characteristic.CHANCE),
                        base.get(Characteristic.AGILITY), base.get(Characteristic.INTELLIGENCE),
                        base.scrolled(Characteristic.STRENGTH), base.scrolled(Characteristic.VITALITY),
                        base.scrolled(Characteristic.WISDOM), base.scrolled(Characteristic.CHANCE),
                        base.scrolled(Characteristic.AGILITY), base.scrolled(Characteristic.INTELLIGENCE),
                        character.lifeLost(), character.id().value())
                .update();
    }

    @Override
    public void updateLifeLost(CharacterId id, int lifeLost) {
        jdbc.sql("UPDATE characters SET life_lost = ? WHERE id = ?").params(lifeLost, id.value()).update();
    }

    @Override
    public void updateEnergy(CharacterId id, Energy energy) {
        jdbc.sql("UPDATE characters SET energy = ?, life_state = ? WHERE id = ?")
                .params(energy.points(), energy.state().name(), id.value()).update();
    }

    @Override
    public void updateAllegiance(CharacterId id, Allegiance allegiance) {
        jdbc.sql("""
                        UPDATE characters SET alignment = ?, alignment_level = ?, honour = ?, disgrace = ?,
                                              wings_shown = ?, specialization = ?
                        WHERE id = ?""")
                .params(allegiance.alignment().id(), allegiance.level(), allegiance.honour(), allegiance.disgrace(),
                        allegiance.wingsShown(), allegiance.specialization(), id.value())
                .update();
    }

    @Override
    public Optional<Instant> findAlignmentChange(CharacterId id) {
        return jdbc.sql("SELECT aligned_at FROM characters WHERE id = ? AND aligned_at IS NOT NULL")
                .param(id.value())
                .query((row, index) -> Instant.ofEpochMilli(row.getLong("aligned_at")))
                .optional();
    }

    @Override
    public void updateAlignmentChange(CharacterId id, Instant when) {
        jdbc.sql("UPDATE characters SET aligned_at = ? WHERE id = ?").params(when.toEpochMilli(), id.value()).update();
    }

    @Override
    public int countByAlignment(Alignment alignment) {
        return jdbc.sql("SELECT COUNT(*) FROM characters WHERE alignment = ? AND deleted_at IS NULL")
                .param(alignment.id())
                .query(Integer.class)
                .single();
    }

    @Override
    public Optional<Instant> findRestStart(CharacterId id) {
        return jdbc.sql("SELECT rest_since FROM characters WHERE id = ? AND rest_since IS NOT NULL")
                .param(id.value())
                .query((row, index) -> Instant.ofEpochMilli(row.getLong("rest_since")))
                .optional();
    }

    @Override
    public void updateRestStart(CharacterId id, Optional<Instant> since) {
        jdbc.sql("UPDATE characters SET rest_since = ? WHERE id = ?")
                .params(since.map(Instant::toEpochMilli).orElse(null), id.value())
                .update();
    }

    @Override
    public Optional<MapPosition> findSavePoint(CharacterId id) {
        return jdbc.sql("SELECT save_map_id, save_cell_id FROM characters WHERE id = ? AND save_map_id IS NOT NULL")
                .param(id.value())
                .query((row, index) -> new MapPosition(row.getInt("save_map_id"), row.getInt("save_cell_id")))
                .optional();
    }

    @Override
    public void updateSavePoint(CharacterId id, MapPosition position) {
        jdbc.sql("UPDATE characters SET save_map_id = ?, save_cell_id = ? WHERE id = ?")
                .params(position.mapId(), position.cellId(), id.value()).update();
    }

    @Override
    public boolean isExperienceLocked(CharacterId id) {
        return jdbc.sql("SELECT experience_locked FROM characters WHERE id = ?")
                .param(id.value())
                .query((row, index) -> row.getBoolean("experience_locked"))
                .optional().orElse(false);
    }

    @Override
    public void updateExperienceLock(CharacterId id, boolean locked) {
        jdbc.sql("UPDATE characters SET experience_locked = ? WHERE id = ?").params(locked, id.value()).update();
    }

    private static BaseCharacteristics baseCharacteristics(ResultSet row) throws SQLException {
        Map<Characteristic, Integer> values = new EnumMap<>(Characteristic.class);
        Map<Characteristic, Integer> scrolled = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            String column = characteristic.name().toLowerCase(Locale.ROOT);
            values.put(characteristic, row.getInt(column));
            scrolled.put(characteristic, row.getInt(SCROLLED_PREFIX + column));
        }
        return BaseCharacteristics.of(values, scrolled);
    }

    private static Integer toColumn(Color color) {
        return color.rgb().isPresent() ? color.rgb().getAsInt() : null;
    }

    private static Color color(ResultSet row, String column) throws SQLException {
        int rgb = row.getInt(column);
        return row.wasNull() ? Color.DEFAULT : Color.of(rgb);
    }

    private static Allegiance allegiance(ResultSet row) throws SQLException {
        return new Allegiance(alignment(row.getInt("alignment")), row.getInt("alignment_level"),
                row.getInt("honour"), row.getInt("disgrace"), row.getBoolean("wings_shown"),
                row.getInt("specialization"));
    }

    private static Alignment alignment(int id) throws SQLException {
        return Alignment.fromId(id).orElseThrow(() -> new SQLException("Unknown alignment " + id));
    }

    static PlayerCharacter toCharacter(ResultSet row, int rowNumber) throws SQLException {
        return new PlayerCharacter(
                new CharacterId(row.getLong("id")),
                new AccountId(row.getLong("account_id")),
                new CharacterName(row.getString("name")),
                Breed.fromId(row.getInt("breed")).orElseThrow(() -> new SQLException("Unknown breed")),
                Gender.fromId(row.getInt("gender")).orElseThrow(() -> new SQLException("Unknown gender")),
                new Level(row.getInt("level")),
                new Progress(row.getLong("experience"), row.getInt("characteristic_points"),
                        row.getInt("spell_points")),
                new Colors(color(row, "color_1"), color(row, "color_2"), color(row, "color_3")),
                new Kamas(row.getLong("kamas")),
                new MapPosition(row.getInt("map_id"), row.getInt("cell_id")),
                baseCharacteristics(row),
                row.getInt("life_lost"),
                new Energy(row.getInt("energy"), LifeState.valueOf(row.getString("life_state"))),
                allegiance(row));
    }
}
