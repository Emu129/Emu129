package fr.emu129.domain.job;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntFunction;

import org.junit.jupiter.api.Test;

class CharacterJobsTest {

    private static final Job LUMBERJACK = new Job(2, "Bûcheron");
    private static final Job MINER = new Job(24, "Mineur");
    private static final Job FARMER = new Job(28, "Paysan");
    private static final Job FISHERMAN = new Job(36, "Pêcheur");
    private static final Job DAGGER_SMITH = new Job(17, "Forgeur de Dagues");
    private static final Job DAGGER_SMITHMAGUS = new Job(43, "Forgemage de Dagues", OptionalInt.of(17));
    private static final Map<Integer, Job> CATALOG = Map.of(2, LUMBERJACK, 24, MINER, 28, FARMER, 36, FISHERMAN,
            17, DAGGER_SMITH, 43, DAGGER_SMITHMAGUS);
    private static final IntFunction<Optional<Job>> JOBS = id -> Optional.ofNullable(CATALOG.get(id));

    private static CharacterJob job(int jobId, int level) {
        return new CharacterJob(jobId, level, 0, JobOptions.DEFAULT);
    }

    @Test
    void aFirstJobCanAlwaysBeLearned() {
        assertThat(CharacterJobs.NONE.refusalToLearn(LUMBERJACK, JOBS)).isEmpty();
    }

    @Test
    void aJobIsLearnedOnce() {
        CharacterJobs jobs = CharacterJobs.NONE.with(CharacterJob.learned(2));

        assertThat(jobs.refusalToLearn(LUMBERJACK, JOBS)).contains(CharacterJobs.Refusal.ALREADY_KNOWN);
    }

    @Test
    void anotherJobNeedsLevelThirtyInEveryJob() {
        CharacterJobs jobs = new CharacterJobs(List.of(job(2, 29)));

        assertThat(jobs.refusalToLearn(MINER, JOBS)).contains(CharacterJobs.Refusal.OTHER_JOBS_TOO_LOW);
        assertThat(jobs.with(job(2, 30)).refusalToLearn(MINER, JOBS)).isEmpty();
    }

    @Test
    void aFourthBaseJobCanBeLearned() {
        CharacterJobs jobs = new CharacterJobs(List.of(job(2, 30), job(24, 30),
                job(28, 30)));

        assertThat(jobs.refusalToLearn(FISHERMAN, JOBS)).isEmpty();
    }

    @Test
    void everyJobAndEverySpecializationCanBeLearned() {
        Map<Integer, Job> catalog = new HashMap<>();
        for (int id = 1; id <= 11; id++) {
            catalog.put(id, new Job(id, "Base " + id));
            catalog.put(100 + id, new Job(100 + id, "Specialization " + id, OptionalInt.of(id)));
        }
        IntFunction<Optional<Job>> jobs = id -> Optional.ofNullable(catalog.get(id));
        CharacterJobs learned = CharacterJobs.NONE;
        for (int offset : new int[] {0, 100}) {
            for (int id = 1; id <= 11; id++) {
                assertThat(learned.refusalToLearn(catalog.get(offset + id), jobs)).isEmpty();
                learned = learned.with(job(offset + id, offset == 0 ? 65 : 1));
            }
        }
        assertThat(learned.all()).hasSize(22);
    }

    @Test
    void aSpecializationNeedsItsBaseJobAtLevelSixtyFive() {
        assertThat(CharacterJobs.NONE.refusalToLearn(DAGGER_SMITHMAGUS, JOBS))
                .contains(CharacterJobs.Refusal.BASE_JOB_TOO_LOW);
        CharacterJobs trained = new CharacterJobs(List.of(job(17, 65)));

        assertThat(trained.refusalToLearn(DAGGER_SMITHMAGUS, JOBS)).isEmpty();
    }

    @Test
    void specializationsDoNotCountAsBaseJobs() {
        CharacterJobs jobs = new CharacterJobs(List.of(job(17, 65), job(43, 1),
                job(2, 30)));

        assertThat(jobs.refusalToLearn(MINER, JOBS)).isEmpty();
    }

    @Test
    void jobsKeepTheirLearningOrder() {
        CharacterJobs jobs = CharacterJobs.NONE.with(CharacterJob.learned(24)).with(CharacterJob.learned(2))
                .with(new CharacterJob(24, 5, 100, JobOptions.DEFAULT));

        assertThat(jobs.all()).extracting(CharacterJob::jobId).containsExactly(24, 2);
        assertThat(jobs.indexOf(2)).hasValue(1);
        assertThat(jobs.without(24).indexOf(2)).hasValue(0);
    }

    @Test
    void eachJobLevelGivesFivePodsAndALevelHundredAThousandMore() {
        CharacterJobs jobs = new CharacterJobs(List.of(job(2, 10), job(24, 100)));

        assertThat(jobs.pods()).isEqualTo(50 + 500 + 1000);
    }
}
