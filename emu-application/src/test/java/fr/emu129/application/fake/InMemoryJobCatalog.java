package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.LongStream;

import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.domain.job.ForgePotion;
import fr.emu129.domain.job.ForgeRune;
import fr.emu129.domain.job.Job;
import fr.emu129.domain.job.JobExperienceTable;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.job.Recipe;

/** Bûcheron, mineur, paysan, pêcheur, forgeur et forgemage de dagues ; 100 XP par niveau. */
public final class InMemoryJobCatalog implements JobCatalog {

    public static final int LUMBERJACK = 2;
    public static final int MINER = 24;
    public static final int FARMER = 28;
    public static final int FISHERMAN = 36;
    public static final int DAGGER_SMITH = 17;
    public static final int DAGGER_SMITHMAGUS = 43;
    /** Hache de l'apprenti bûcheron. */
    public static final int LUMBERJACK_AXE = 454;
    /** Couper un frêne (niveau 1) et un châtaignier (niveau 10). */
    public static final int CUT_ASH = 6;
    public static final int CUT_CHESTNUT = 39;
    /** Scier (atelier du bûcheron) : deux bois de frêne donnent une planche agglomérée. */
    public static final int SAW = 101;
    public static final int PLANK = 2_000;
    /** Reforger une dague (forgemage de dagues), et son outil. */
    public static final int REFORGE_DAGGER = 1;
    public static final int DAGGER_TYPE = 5;
    /** Réparer une dague, et l'outil du forgeur de dagues. */
    public static final int REPAIR_DAGGER = 142;
    public static final int SMITH_HAMMER = 494;
    public static final int SMITHMAGUS_HAMMER = 1520;
    /** Rune Fo (+1 force, poids 1) et potion d'étincelle (dégâts feu, niveau 1). */
    public static final ForgeRune FO = new ForgeRune(1519, 118, 1, 1);
    public static final ForgePotion SPARK = new ForgePotion(1333, 99, 1);
    /** Bois de frêne et de châtaignier. */
    public static final int ASH_WOOD = 303;
    public static final int CHESTNUT_WOOD = 473;
    /** Frêne Ensorcelé, le protecteur du bois de frêne. */
    public static final int ENCHANTED_ASH = 711;

    private final Map<Integer, Job> jobs = new LinkedHashMap<>();
    private final Map<Integer, List<JobSkill>> skills = new LinkedHashMap<>();

    public InMemoryJobCatalog() {
        jobs.put(LUMBERJACK, new Job(LUMBERJACK, "Bûcheron"));
        jobs.put(MINER, new Job(MINER, "Mineur"));
        jobs.put(FARMER, new Job(FARMER, "Paysan"));
        jobs.put(FISHERMAN, new Job(FISHERMAN, "Pêcheur"));
        jobs.put(DAGGER_SMITH, new Job(DAGGER_SMITH, "Forgeur de Dagues"));
        jobs.put(DAGGER_SMITHMAGUS, new Job(DAGGER_SMITHMAGUS, "Forgemage de Dagues",
                OptionalInt.of(DAGGER_SMITH)));
        skills.put(LUMBERJACK, new ArrayList<>(List.of(
                new JobSkill(CUT_ASH, LUMBERJACK, JobSkill.Kind.HARVEST, 1, 1, 2, true, 10),
                new JobSkill(CUT_CHESTNUT, LUMBERJACK, JobSkill.Kind.HARVEST, 10, 1, 2, true, 15),
                JobSkill.craft(SAW, LUMBERJACK))));
        skills.put(DAGGER_SMITH, new ArrayList<>(List.of(JobSkill.craft(REPAIR_DAGGER, DAGGER_SMITH))));
        skills.put(DAGGER_SMITHMAGUS, new ArrayList<>(List.of(JobSkill.craft(REFORGE_DAGGER, DAGGER_SMITHMAGUS))));
    }

    @Override
    public List<Job> jobs() {
        return List.copyOf(jobs.values());
    }

    @Override
    public Optional<Job> job(int jobId) {
        return Optional.ofNullable(jobs.get(jobId));
    }

    @Override
    public List<JobSkill> skillsOf(int jobId) {
        return skills.getOrDefault(jobId, List.of());
    }

    @Override
    public Optional<JobSkill> skill(int skillId) {
        return skills.values().stream().flatMap(List::stream).filter(skill -> skill.skillId() == skillId)
                .findFirst();
    }

    @Override
    public List<Integer> resourcesOf(int skillId) {
        return switch (skillId) {
            case CUT_ASH -> List.of(ASH_WOOD);
            case CUT_CHESTNUT -> List.of(CHESTNUT_WOOD);
            default -> List.of();
        };
    }

    @Override
    public OptionalInt protectorOf(int resourceId) {
        return resourceId == ASH_WOOD ? OptionalInt.of(ENCHANTED_ASH) : OptionalInt.empty();
    }

    /** Éplucher : une bûche de frêne donne une planche, sans métier. */
    public static final int PEEL = 22;

    @Override
    public boolean isOpenToAll(int skillId) {
        return skillId == PEEL;
    }

    @Override
    public OptionalInt recipe(int skillId, Map<Integer, Integer> ingredients) {
        if (skillId == PEEL && ingredients.equals(Map.of(ASH_WOOD, 1))) {
            return OptionalInt.of(PLANK);
        }
        return skillId == SAW && ingredients.equals(Map.of(ASH_WOOD, 2)) ? OptionalInt.of(PLANK)
                : OptionalInt.empty();
    }

    @Override
    public List<Recipe> recipesOf(int skillId) {
        return skillId == SAW ? List.of(new Recipe(PLANK, Map.of(ASH_WOOD, 2))) : List.of();
    }

    @Override
    public List<Integer> toolsOf(int jobId) {
        return List.of(LUMBERJACK_AXE, SMITH_HAMMER, SMITHMAGUS_HAMMER).stream().filter(tool -> isTool(jobId, tool))
                .toList();
    }

    @Override
    public OptionalInt forgedItemType(int skillId) {
        return skillId == REFORGE_DAGGER ? OptionalInt.of(DAGGER_TYPE) : OptionalInt.empty();
    }

    @Override
    public List<ForgeRune> runes() {
        return List.of(FO);
    }

    @Override
    public Optional<ForgeRune> rune(int templateId) {
        return templateId == FO.templateId() ? Optional.of(FO) : Optional.empty();
    }

    @Override
    public Optional<ForgePotion> potion(int templateId) {
        return templateId == SPARK.templateId() ? Optional.of(SPARK) : Optional.empty();
    }

    @Override
    public JobExperienceTable experience() {
        return new JobExperienceTable(LongStream.range(0, 100).map(level -> level * 100).boxed().toList());
    }

    @Override
    public boolean isTool(int jobId, int itemTemplateId) {
        return jobId == LUMBERJACK && itemTemplateId == LUMBERJACK_AXE
                || jobId == DAGGER_SMITH && itemTemplateId == SMITH_HAMMER
                || jobId == DAGGER_SMITHMAGUS && itemTemplateId == SMITHMAGUS_HAMMER;
    }
}
