package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.LongStream;

import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.domain.job.Job;
import fr.emu129.domain.job.JobExperienceTable;
import fr.emu129.domain.job.JobSkill;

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
                new JobSkill(6, LUMBERJACK, JobSkill.Kind.HARVEST, 1, 1, 2, true, 10),
                new JobSkill(39, LUMBERJACK, JobSkill.Kind.HARVEST, 10, 1, 2, true, 15),
                JobSkill.craft(101, LUMBERJACK))));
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
    public JobExperienceTable experience() {
        return new JobExperienceTable(LongStream.range(0, 100).map(level -> level * 100).boxed().toList());
    }

    @Override
    public boolean isTool(int jobId, int itemTemplateId) {
        return jobId == LUMBERJACK && itemTemplateId == LUMBERJACK_AXE;
    }
}
