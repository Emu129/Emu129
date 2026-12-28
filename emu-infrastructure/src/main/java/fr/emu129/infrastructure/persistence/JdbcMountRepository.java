package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.mount.Ancestry;
import fr.emu129.domain.mount.Breeding;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountGauges;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountParent;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.Pregnancy;

/**
 * Dragodindes des personnages, dans la sauvegarde ; leurs races viennent de la base monde. SQL standard
 * uniquement : identique sur SQLite et PostgreSQL.
 */
public final class JdbcMountRepository implements MountRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcMountRepository.class);
    private static final String COLUMNS = """
            id, character_id, model_id, name, gender, level, experience, place, park_map_id, ridden, abilities,
            park_cell_id, energy, maturity, stamina, love, serenity, tiredness, tired_since,
            castrated, reproductions, ancestors, pregnant_since, father_model_id, father_ancestors,
            father_abilities""";

    private final JdbcClient jdbc;
    private final MountCatalog catalog;

    public JdbcMountRepository(JdbcClient jdbc, MountCatalog catalog) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Override
    public Optional<Mount> findById(MountId id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM mounts WHERE id = ?")
                .param(id.value())
                .query((row, rowNumber) -> toMount(row))
                .optional()
                .flatMap(mount -> mount);
    }

    @Override
    public Optional<Mount> findEquipped(CharacterId owner) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM mounts WHERE character_id = ? AND place = 'EQUIPPED'")
                .param(owner.value())
                .query((row, rowNumber) -> toMount(row))
                .optional()
                .flatMap(mount -> mount);
    }

    @Override
    public List<Mount> findStabled(CharacterId owner, int parkMapId) {
        return jdbc.sql("SELECT " + COLUMNS + """
                         FROM mounts WHERE character_id = ? AND place = 'STABLE' AND park_map_id = ?
                          AND park_cell_id IS NULL
                        ORDER BY id""")
                .params(owner.value(), parkMapId)
                .query((row, rowNumber) -> toMount(row))
                .list().stream()
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public List<Mount> findParked(int parkMapId) {
        return jdbc.sql("SELECT " + COLUMNS + """
                         FROM mounts WHERE place = 'STABLE' AND park_map_id = ? AND park_cell_id IS NOT NULL
                        ORDER BY id""")
                .param(parkMapId)
                .query((row, rowNumber) -> toMount(row))
                .list().stream()
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public List<Mount> findLeftInParks(CharacterId owner) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM mounts WHERE character_id = ? AND place = 'STABLE' ORDER BY id")
                .param(owner.value())
                .query((row, rowNumber) -> toMount(row))
                .list().stream()
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public Set<Integer> findParksInUse() {
        return jdbc.sql("""
                        SELECT DISTINCT park_map_id FROM mounts
                        WHERE place = 'STABLE' AND park_cell_id IS NOT NULL""")
                .query(Integer.class).set();
    }

    @Override
    public Mount create(CharacterId owner, MountModel model, Gender gender, MountPlace place) {
        if (place == MountPlace.STABLE || place == MountPlace.PARK) {
            throw new IllegalArgumentException("A new mount cannot be created in a stable or a park");
        }
        long id = jdbc.sql("""
                        INSERT INTO mounts (character_id, model_id, name, gender, level, experience, place, ridden)
                        VALUES (?, ?, ?, ?, 1, 0, ?, FALSE)
                        RETURNING id""")
                .params(owner.value(), model.id(), Mount.DEFAULT_NAME, gender.id(), place.name())
                .query(Long.class)
                .single();
        return new Mount(new MountId(id), owner, model, Mount.DEFAULT_NAME, gender, 1, 0, place, OptionalInt.empty(),
                false);
    }

    @Override
    public void update(Mount mount) {
        Optional<Pregnancy> pregnancy = mount.breeding().pregnancy();
        jdbc.sql("""
                        UPDATE mounts SET character_id = ?, name = ?, level = ?, experience = ?, place = ?,
                            park_map_id = ?, ridden = ?, abilities = ?, park_cell_id = ?, energy = ?, maturity = ?,
                            stamina = ?, love = ?, serenity = ?, tiredness = ?, tired_since = ?,
                            castrated = ?, reproductions = ?, ancestors = ?, pregnant_since = ?, father_model_id = ?,
                            father_ancestors = ?, father_abilities = ?
                        WHERE id = ?""")
                .params(mount.owner().value(), mount.name(), mount.level(), mount.experience(), storedPlace(mount.place()),
                        orNull(mount.parkMapId()), mount.ridden(), write(mount.abilities()), orNull(mount.parkCellId()),
                        mount.gauges().energy(), mount.gauges().maturity(), mount.gauges().stamina(),
                        mount.gauges().love(), mount.gauges().serenity(), mount.gauges().tiredness(),
                        mount.gauges().tiredSince().getEpochSecond(), mount.breeding().castrated(),
                        mount.breeding().reproductions(), write(mount.breeding().ancestry()),
                        pregnancy.map(expected -> expected.since().getEpochSecond()).orElse(null),
                        pregnancy.map(expected -> expected.father().race()).orElse(null),
                        pregnancy.map(expected -> write(expected.father().ancestry())).orElse(null),
                        pregnancy.map(expected -> write(expected.father().abilities())).orElse(""), mount.id().value())
                .update();
    }

    /** L'enclos est gardé comme l'étable, avec une cellule en plus : la table n'a pas à être refaite. */
    private static String storedPlace(MountPlace place) {
        return (place == MountPlace.PARK ? MountPlace.STABLE : place).name();
    }

    private static Integer orNull(OptionalInt value) {
        return value.isPresent() ? value.getAsInt() : null;
    }

    @Override
    public void delete(MountId id) {
        jdbc.sql("DELETE FROM mounts WHERE id = ?").param(id.value()).update();
    }

    @Override
    public ExperienceShare experienceShare(CharacterId owner) {
        return jdbc.sql("SELECT experience_share FROM character_mount_settings WHERE character_id = ?")
                .param(owner.value())
                .query(Integer.class)
                .optional()
                .map(ExperienceShare::new)
                .orElse(ExperienceShare.NONE);
    }

    @Override
    public void saveExperienceShare(CharacterId owner, ExperienceShare share) {
        jdbc.sql("""
                        INSERT INTO character_mount_settings (character_id, experience_share) VALUES (?, ?)
                        ON CONFLICT (character_id) DO UPDATE SET experience_share = excluded.experience_share""")
                .params(owner.value(), share.percent())
                .update();
    }

    /** Vide si la race n'existe plus dans la base monde : la dragodinde est alors ignorée. */
    private Optional<Mount> toMount(ResultSet row) throws SQLException {
        long id = row.getLong("id");
        int modelId = row.getInt("model_id");
        Optional<MountModel> model = catalog.findModel(modelId);
        if (model.isEmpty()) {
            LOGGER.warn("Mount {} ignored: model {} is not in the world database", id, modelId);
            return Optional.empty();
        }
        OptionalInt park = optionalInt(row, "park_map_id");
        OptionalInt parkCell = optionalInt(row, "park_cell_id");
        MountPlace place = parkCell.isPresent() ? MountPlace.PARK : MountPlace.valueOf(row.getString("place"));
        MountGauges gauges = new MountGauges(row.getInt("energy"), row.getInt("maturity"), row.getInt("stamina"),
                row.getInt("love"), row.getInt("serenity"), row.getInt("tiredness"),
                Instant.ofEpochSecond(row.getLong("tired_since")));
        return Optional.of(new Mount(new MountId(id), new CharacterId(row.getLong("character_id")), model.get(),
                row.getString("name"), Gender.fromId(row.getInt("gender")).orElse(Gender.MALE), row.getInt("level"),
                row.getLong("experience"), place, park,
                row.getBoolean("ridden"), readAbilities(row.getString("abilities")), parkCell, gauges, toBreeding(row)));
    }

    private static Breeding toBreeding(ResultSet row) throws SQLException {
        long since = row.getLong("pregnant_since");
        Optional<Pregnancy> pregnancy = row.wasNull() ? Optional.empty()
                : Optional.of(new Pregnancy(Instant.ofEpochSecond(since), new MountParent(row.getInt("father_model_id"),
                read(row.getString("father_ancestors")), readAbilities(row.getString("father_abilities")))));
        return new Breeding(row.getBoolean("castrated"), row.getInt("reproductions"), read(row.getString("ancestors")),
                pregnancy);
    }

    private static String write(Ancestry ancestry) {
        return ancestry.equals(Ancestry.UNKNOWN) ? null
                : ancestry.races().stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static String write(Set<MountAbility> abilities) {
        return abilities.stream().sorted().map(ability -> String.valueOf(ability.id())).collect(Collectors.joining(","));
    }

    private static Set<MountAbility> readAbilities(String ids) {
        return ids.isEmpty() ? Set.of() : Arrays.stream(ids.split(",")).map(Integer::valueOf)
                .flatMap(id -> MountAbility.fromId(id).stream()).collect(Collectors.toUnmodifiableSet());
    }

    private static Ancestry read(String races) {
        return races == null ? Ancestry.UNKNOWN
                : new Ancestry(Arrays.stream(races.split(",")).map(Integer::valueOf).toList());
    }

    private static OptionalInt optionalInt(ResultSet row, String column) throws SQLException {
        int value = row.getInt(column);
        return row.wasNull() ? OptionalInt.empty() : OptionalInt.of(value);
    }
}
