package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Données de combat de la base monde. Sorts, armes et monstres ne changent pas en cours de partie : gardés après la
 * première lecture.
 */
public final class JdbcCombatDataRepository implements CombatDataRepository {

    private final JdbcTemplate jdbc;
    private final DropScope dropScope;
    private final Map<Integer, Optional<Spell>> spells = new ConcurrentHashMap<>();
    private final Map<Integer, Optional<WeaponStats>> weapons = new ConcurrentHashMap<>();
    private final Map<Integer, MonsterLoot> loot = new ConcurrentHashMap<>();
    private final Map<Integer, List<MonsterGradeStats>> grades = new ConcurrentHashMap<>();

    public JdbcCombatDataRepository(JdbcTemplate jdbc) {
        this(jdbc, DropScope.PERMANENT);
    }

    /** @param dropScope butins qui comptent */
    public JdbcCombatDataRepository(JdbcTemplate jdbc, DropScope dropScope) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.dropScope = Objects.requireNonNull(dropScope, "dropScope");
    }

    @Override
    public Optional<Spell> findSpell(int spellId) {
        return spells.computeIfAbsent(spellId, this::loadSpell);
    }

    private Optional<Spell> loadSpell(int spellId) {
        List<String> names = jdbc.queryForList("SELECT name FROM spells WHERE id = ?", String.class, spellId);
        if (names.isEmpty()) {
            return Optional.empty();
        }
        SpellAnimation animation = jdbc.queryForObject("SELECT sprite_id, sprite_infos FROM spells WHERE id = ?",
                (row, rowNumber) -> new SpellAnimation(row.getInt("sprite_id"), row.getString("sprite_infos")),
                spellId);
        Map<Integer, List<SpellEffect>> effects = new HashMap<>();
        Map<Integer, List<SpellEffect>> criticalEffects = new HashMap<>();
        jdbc.query("""
                        SELECT grade, critical, effect_id, param_1, param_2, param_3, duration, chance, dice,
                               zone_shape, zone_size, targets
                        FROM spell_effects WHERE spell_id = ? ORDER BY grade, critical, position""",
                row -> {
                    (row.getBoolean("critical") ? criticalEffects : effects)
                            .computeIfAbsent(row.getInt("grade"), grade -> new ArrayList<>()).add(toEffect(row));
                }, spellId);
        Map<Integer, Set<Integer>> required = new HashMap<>();
        Map<Integer, Set<Integer>> forbidden = new HashMap<>();
        jdbc.query("SELECT grade, state_id, required FROM spell_level_states WHERE spell_id = ?",
                row -> {
                    (row.getBoolean("required") ? required : forbidden)
                            .computeIfAbsent(row.getInt("grade"), grade -> new HashSet<>()).add(row.getInt("state_id"));
                }, spellId);
        List<SpellLevel> levels = jdbc.query("SELECT * FROM spell_levels WHERE spell_id = ? ORDER BY grade",
                (row, rowNumber) -> {
                    int grade = row.getInt("grade");
                    return new SpellLevel(spellId, grade, row.getInt("required_level"), row.getInt("action_points"),
                            new SpellLevel.CastRange(row.getInt("min_range"), row.getInt("max_range"),
                                    row.getBoolean("boostable_range"), row.getBoolean("line_only"),
                                    row.getBoolean("line_of_sight"), row.getBoolean("free_cell")),
                            row.getInt("critical_hit_rate"), row.getInt("critical_failure_rate"),
                            row.getBoolean("critical_failure_ends_turn"),
                            new SpellLevel.CastLimits(row.getInt("max_casts_per_turn"),
                                    row.getInt("max_casts_per_target"), row.getInt("cooldown")),
                            effects.getOrDefault(grade, List.of()), criticalEffects.getOrDefault(grade, List.of()),
                            required.getOrDefault(grade, Set.of()), forbidden.getOrDefault(grade, Set.of()));
                }, spellId);
        return Optional.of(new Spell(spellId, names.getFirst(), levels, animation));
    }

    private static SpellEffect toEffect(ResultSet row) throws SQLException {
        String dice = row.getString("dice");
        String shape = row.getString("zone_shape");
        return new SpellEffect(row.getInt("effect_id"), row.getInt("param_1"), row.getInt("param_2"),
                row.getInt("param_3"), row.getInt("duration"), row.getInt("chance"), dice == null ? "" : dice,
                new AreaOfEffect(shape == null || shape.isEmpty() ? 'P' : shape.charAt(0), row.getInt("zone_size")),
                new EffectTargets(row.getInt("targets")));
    }

    @Override
    public Optional<WeaponStats> findWeapon(int templateId) {
        return weapons.computeIfAbsent(templateId, id -> jdbc.query("""
                        SELECT action_point_cost, min_range, max_range, critical_hit_rate, critical_failure_rate,
                               critical_hit_bonus, line_only, line_of_sight
                        FROM weapon_templates WHERE template_id = ?""",
                (row, rowNumber) -> new WeaponStats(row.getInt("action_point_cost"), row.getInt("min_range"),
                        row.getInt("max_range"), row.getInt("critical_hit_rate"),
                        row.getInt("critical_failure_rate"), row.getInt("critical_hit_bonus"),
                        row.getBoolean("line_only"), row.getBoolean("line_of_sight")), id)
                .stream().findFirst());
    }

    @Override
    public MonsterLoot findMonsterLoot(int monsterId) {
        return loot.computeIfAbsent(monsterId, this::loadMonsterLoot);
    }

    private MonsterLoot loadMonsterLoot(int monsterId) {
        List<long[]> kamas = jdbc.query("SELECT min_kamas, max_kamas FROM monsters WHERE id = ?",
                (row, rowNumber) -> new long[] {row.getLong("min_kamas"), row.getLong("max_kamas")}, monsterId);
        if (kamas.isEmpty()) {
            return MonsterLoot.none(monsterId);
        }
        Map<Integer, Set<Integer>> maps = new HashMap<>();
        jdbc.query("SELECT item_template_id, map_id FROM monster_drop_maps WHERE monster_id = ?",
                row -> {
                    maps.computeIfAbsent(row.getInt("item_template_id"), item -> new HashSet<>())
                            .add(row.getInt("map_id"));
                }, monsterId);
        List<MonsterLoot.Drop> drops = jdbc.query("""
                        SELECT item_template_id, percent, threshold, max_per_fight, drop_condition, condition_value
                        FROM monster_drops
                        WHERE monster_id = ? AND\040""" + dropScope.condition() + " ORDER BY item_template_id",
                (row, rowNumber) -> new MonsterLoot.Drop(row.getInt("item_template_id"), row.getDouble("percent"),
                        row.getInt("threshold"), row.getInt("max_per_fight"), toCondition(row),
                        maps.getOrDefault(row.getInt("item_template_id"), Set.of())), monsterId);
        long min = Math.max(0, kamas.getFirst()[0]);
        return new MonsterLoot(monsterId, min, Math.max(min, kamas.getFirst()[1]), drops);
    }

    private static DropCondition toCondition(ResultSet row) throws SQLException {
        int value = row.getInt("condition_value");
        return switch (row.getString("drop_condition")) {
            case "NONE" -> new DropCondition.None();
            case "HUNTER_LEVEL" -> new DropCondition.HunterLevel(value);
            case "ONGOING_QUEST" -> new DropCondition.OngoingQuest(value);
            case "CARRIED_ITEM" -> new DropCondition.CarriedItem(value);
            case "FIRST_COPY" -> new DropCondition.FirstCopy();
            default -> throw new IllegalStateException("Unknown drop condition " + row.getString("drop_condition"));
        };
    }

    @Override
    public List<MonsterGradeStats> findMonsterGrades(int monsterId) {
        return grades.computeIfAbsent(monsterId, this::loadMonsterGrades);
    }

    private List<MonsterGradeStats> loadMonsterGrades(int monsterId) {
        Map<Integer, List<MonsterGradeStats.MonsterSpell>> spellsByGrade = new HashMap<>();
        jdbc.query("""
                        SELECT grade, spell_id, spell_level FROM monster_grade_spells
                        WHERE monster_id = ? ORDER BY grade, position""",
                row -> {
                    spellsByGrade.computeIfAbsent(row.getInt("grade"), grade -> new ArrayList<>())
                            .add(new MonsterGradeStats.MonsterSpell(row.getInt("spell_id"), row.getInt("spell_level")));
                }, monsterId);
        return List.copyOf(jdbc.query("SELECT * FROM monster_grades WHERE monster_id = ? ORDER BY grade",
                (row, rowNumber) -> {
                    int grade = row.getInt("grade");
                    return new MonsterGradeStats(monsterId, grade, row.getInt("level"), row.getInt("life"),
                            row.getInt("action_points"), row.getInt("movement_points"), row.getInt("initiative"),
                            row.getInt("experience"),
                            new MonsterGradeStats.MonsterCharacteristics(row.getInt("strength"), row.getInt("wisdom"),
                                    row.getInt("intelligence"), row.getInt("chance"), row.getInt("agility"),
                                    row.getInt("damage"), row.getInt("damage_percent"), row.getInt("heals")),
                            new Resistances(row.getInt("resist_neutral"), row.getInt("resist_earth"),
                                    row.getInt("resist_fire"), row.getInt("resist_water"), row.getInt("resist_air"),
                                    row.getInt("dodge_action_points"), row.getInt("dodge_movement_points")),
                            spellsByGrade.getOrDefault(grade, List.of()));
                }, monsterId));
    }
}
