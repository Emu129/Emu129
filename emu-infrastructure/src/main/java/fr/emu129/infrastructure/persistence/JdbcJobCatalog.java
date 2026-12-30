package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.domain.job.ForgePotion;
import fr.emu129.domain.job.ForgeRune;
import fr.emu129.domain.job.Job;
import fr.emu129.domain.job.JobExperienceTable;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.job.Recipe;

/** Métiers, compétences, outils et expérience des métiers, lus une fois dans la base monde. */
public final class JdbcJobCatalog implements JobCatalog {

    private final JdbcTemplate jdbc;
    private volatile Catalog cached;

    public JdbcJobCatalog(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Job> jobs() {
        return List.copyOf(catalog().jobs().values());
    }

    @Override
    public Optional<Job> job(int jobId) {
        return Optional.ofNullable(catalog().jobs().get(jobId));
    }

    @Override
    public List<JobSkill> skillsOf(int jobId) {
        return catalog().skills().getOrDefault(jobId, List.of());
    }

    @Override
    public Optional<JobSkill> skill(int skillId) {
        return Optional.ofNullable(catalog().skillsById().get(skillId));
    }

    @Override
    public List<Integer> resourcesOf(int skillId) {
        return catalog().resources().getOrDefault(skillId, List.of());
    }

    @Override
    public OptionalInt protectorOf(int resourceId) {
        Integer protector = catalog().protectors().get(resourceId);
        return protector == null ? OptionalInt.empty() : OptionalInt.of(protector);
    }

    @Override
    public OptionalInt recipe(int skillId, Map<Integer, Integer> ingredients) {
        Integer item = catalog().recipes().getOrDefault(skillId, Map.of()).get(ingredients);
        return item == null ? OptionalInt.empty() : OptionalInt.of(item);
    }

    @Override
    public List<Recipe> recipesOf(int skillId) {
        return catalog().recipes().getOrDefault(skillId, Map.of()).entrySet().stream()
                .map(recipe -> new Recipe(recipe.getValue(), recipe.getKey()))
                .sorted(Comparator.comparingInt(Recipe::templateId)).toList();
    }

    @Override
    public List<Integer> toolsOf(int jobId) {
        return catalog().tools().stream().filter(tool -> tool.jobId() == jobId).map(Tool::itemTemplateId).sorted().toList();
    }

    @Override
    public boolean isOpenToAll(int skillId) {
        return catalog().openToAll().contains(skillId);
    }

    @Override
    public OptionalInt forgedItemType(int skillId) {
        Integer type = catalog().forge().itemTypes().get(skillId);
        return type == null ? OptionalInt.empty() : OptionalInt.of(type);
    }

    @Override
    public List<ForgeRune> runes() {
        return List.copyOf(catalog().forge().runes().values());
    }

    @Override
    public Optional<ForgeRune> rune(int templateId) {
        return Optional.ofNullable(catalog().forge().runes().get(templateId));
    }

    @Override
    public Optional<ForgePotion> potion(int templateId) {
        return Optional.ofNullable(catalog().forge().potions().get(templateId));
    }

    @Override
    public JobExperienceTable experience() {
        return catalog().experience();
    }

    @Override
    public boolean isTool(int jobId, int itemTemplateId) {
        return catalog().tools().contains(new Tool(jobId, itemTemplateId));
    }

    private Catalog catalog() {
        Catalog catalog = cached;
        if (catalog == null) {
            catalog = load();
            cached = catalog;
        }
        return catalog;
    }

    private Catalog load() {
        Map<Integer, Job> jobs = new LinkedHashMap<>();
        jdbc.query("SELECT id, name, base_job_id FROM jobs ORDER BY id", row -> {
            // wasNull() ne vaut que pour la dernière colonne lue : base_job_id doit être lue juste avant.
            int base = row.getInt("base_job_id");
            OptionalInt baseJobId = row.wasNull() ? OptionalInt.empty() : OptionalInt.of(base);
            jobs.put(row.getInt("id"), new Job(row.getInt("id"), row.getString("name"), baseJobId));
        });
        Map<Integer, List<JobSkill>> skills = new HashMap<>();
        jdbc.query("""
                SELECT skill_id, job_id, kind, min_level, min_quantity, max_quantity, quantity_grows, experience
                FROM job_skills""", row -> {
            JobSkill skill = new JobSkill(row.getInt("skill_id"), row.getInt("job_id"),
                    JobSkill.Kind.valueOf(row.getString("kind")), row.getInt("min_level"), row.getInt("min_quantity"),
                    row.getInt("max_quantity"), row.getBoolean("quantity_grows"), row.getInt("experience"));
            skills.computeIfAbsent(skill.jobId(), id -> new ArrayList<>()).add(skill);
        });
        Map<Integer, JobSkill> skillsById = new HashMap<>();
        skills.values().forEach(list -> list.forEach(skill -> skillsById.put(skill.skillId(), skill)));
        Map<Integer, List<Integer>> resources = new HashMap<>();
        jdbc.query("SELECT skill_id, item_template_id FROM fishing_catches ORDER BY skill_id, item_template_id",
                row -> {
                    resources.computeIfAbsent(row.getInt("skill_id"), skill -> new ArrayList<>())
                            .add(row.getInt("item_template_id"));
                });
        jdbc.query("""
                SELECT job_skills.skill_id, skills.item_template_id
                FROM job_skills JOIN skills ON skills.id = job_skills.skill_id
                WHERE job_skills.kind = 'HARVEST' AND skills.item_template_id IS NOT NULL""",
                row -> {
                    resources.putIfAbsent(row.getInt("skill_id"), List.of(row.getInt("item_template_id")));
                });
        Map<Integer, Integer> protectors = new HashMap<>();
        jdbc.query("SELECT item_template_id, monster_id FROM resource_protectors", row -> {
            protectors.put(row.getInt("item_template_id"), row.getInt("monster_id"));
        });
        Map<Integer, Map<Integer, Integer>> ingredients = new HashMap<>();
        jdbc.query("SELECT item_template_id, ingredient_template_id, quantity FROM recipe_ingredients", row -> {
            ingredients.computeIfAbsent(row.getInt("item_template_id"), item -> new HashMap<>())
                    .put(row.getInt("ingredient_template_id"), row.getInt("quantity"));
        });
        Map<Integer, Map<Map<Integer, Integer>, Integer>> recipes = new HashMap<>();
        jdbc.query("""
                SELECT skill_id, item_template_id FROM skill_recipes
                UNION ALL SELECT skill_id, item_template_id FROM open_workshop_recipes""", row -> {
            int item = row.getInt("item_template_id");
            recipes.computeIfAbsent(row.getInt("skill_id"), skill -> new HashMap<>())
                    .putIfAbsent(Map.copyOf(ingredients.getOrDefault(item, Map.of())), item);
        });
        Set<Integer> openToAll = Set.copyOf(jdbc.queryForList(
                "SELECT DISTINCT skill_id FROM open_workshop_recipes", Integer.class));
        Map<Integer, List<JobSkill>> sorted = new HashMap<>();
        skills.forEach((jobId, list) -> sorted.put(jobId, list.stream()
                .sorted(Comparator.comparing(JobSkill::kind).thenComparingInt(JobSkill::minLevel)
                        .thenComparingInt(JobSkill::skillId))
                .toList()));
        List<Long> floors = jdbc.query("SELECT experience FROM job_experience_levels ORDER BY level",
                (row, rowNumber) -> row.getLong("experience"));
        Set<Tool> tools = new HashSet<>(jdbc.query("SELECT job_id, item_template_id FROM job_tools",
                (row, rowNumber) -> new Tool(row.getInt("job_id"), row.getInt("item_template_id"))));
        return new Catalog(jobs, sorted, skillsById, resources, protectors, recipes, openToAll, loadForge(),
                new JobExperienceTable(floors), tools);
    }

    private Forge loadForge() {
        Map<Integer, Integer> itemTypes = new HashMap<>();
        jdbc.query("SELECT skill_id, item_type_id FROM forge_skills",
                row -> {
                    itemTypes.put(row.getInt("skill_id"), row.getInt("item_type_id"));
                });
        Map<Integer, ForgeRune> runes = new LinkedHashMap<>();
        jdbc.query("SELECT item_template_id, effect_id, amount, weight FROM forge_runes ORDER BY item_template_id",
                row -> {
                    runes.put(row.getInt("item_template_id"), new ForgeRune(row.getInt("item_template_id"),
                            row.getInt("effect_id"), row.getInt("amount"), row.getInt("weight")));
                });
        Map<Integer, ForgePotion> potions = new HashMap<>();
        jdbc.query("""
                SELECT forge_potions.item_template_id, forge_potions.effect_id, item_templates.level
                FROM forge_potions JOIN item_templates ON item_templates.id = forge_potions.item_template_id""",
                row -> {
                    potions.put(row.getInt("item_template_id"), new ForgePotion(row.getInt("item_template_id"),
                            row.getInt("effect_id"), row.getInt("level")));
                });
        return new Forge(itemTypes, runes, potions);
    }

    private record Tool(int jobId, int itemTemplateId) {
    }

    private record Forge(Map<Integer, Integer> itemTypes, Map<Integer, ForgeRune> runes,
                         Map<Integer, ForgePotion> potions) {
    }

    private record Catalog(Map<Integer, Job> jobs, Map<Integer, List<JobSkill>> skills,
                           Map<Integer, JobSkill> skillsById, Map<Integer, List<Integer>> resources,
                           Map<Integer, Integer> protectors,
                           Map<Integer, Map<Map<Integer, Integer>, Integer>> recipes, Set<Integer> openToAll,
                           Forge forge, JobExperienceTable experience, Set<Tool> tools) {
    }
}
