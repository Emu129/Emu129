package fr.emu129.domain.job;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntFunction;

/**
 * Les métiers d'un personnage, dans l'ordre où il les a appris (celui du livre des métiers du client), avec les
 * règles de la 1.29 : trois métiers de base, et trois spécialisations ; un nouveau métier de base demande le
 * niveau 30 dans tous les autres, une spécialisation le niveau 65 dans son métier de base.
 */
public final class CharacterJobs {

    public static final CharacterJobs NONE = new CharacterJobs(List.of());

    public static final int MAX_BASE_JOBS = 3;
    public static final int MAX_SPECIALIZATIONS = 3;
    /** Niveau à atteindre dans chacun de ses métiers de base pour en apprendre un autre. */
    public static final int LEVEL_FOR_ANOTHER_JOB = 30;
    /** Niveau à atteindre dans le métier de base pour apprendre sa spécialisation. */
    public static final int LEVEL_FOR_SPECIALIZATION = 65;
    /** Pods gagnés par niveau de métier, et en plus au niveau 100. */
    public static final int PODS_PER_LEVEL = 5;
    public static final int PODS_AT_MAX_LEVEL = 1000;

    private final List<CharacterJob> jobs;

    public CharacterJobs(List<CharacterJob> jobs) {
        this.jobs = List.copyOf(jobs);
        if (this.jobs.stream().map(CharacterJob::jobId).distinct().count() != this.jobs.size()) {
            throw new IllegalArgumentException("A job is learned only once: " + jobs);
        }
    }

    /** Pourquoi un métier ne peut pas être appris. */
    public enum Refusal {
        ALREADY_KNOWN,
        /** Trois métiers de base, ou trois spécialisations, déjà appris. */
        TOO_MANY_JOBS,
        /** Un de ses métiers de base n'a pas atteint le niveau 30. */
        OTHER_JOBS_TOO_LOW,
        /** Le métier de base de la spécialisation n'est pas appris ou n'a pas atteint le niveau 65. */
        BASE_JOB_TOO_LOW
    }

    public List<CharacterJob> all() {
        return jobs;
    }

    public boolean isEmpty() {
        return jobs.isEmpty();
    }

    public Optional<CharacterJob> find(int jobId) {
        return jobs.stream().filter(job -> job.jobId() == jobId).findFirst();
    }

    /** Place du métier dans le livre des métiers du client. */
    public OptionalInt indexOf(int jobId) {
        for (int index = 0; index < jobs.size(); index++) {
            if (jobs.get(index).jobId() == jobId) {
                return OptionalInt.of(index);
            }
        }
        return OptionalInt.empty();
    }

    /**
     * Ce qui empêche d'apprendre ce métier ; vide s'il peut l'être.
     *
     * @param catalog les métiers du jeu, pour savoir lesquels de ses métiers sont des spécialisations
     */
    public Optional<Refusal> refusalToLearn(Job job, IntFunction<Optional<Job>> catalog) {
        if (find(job.id()).isPresent()) {
            return Optional.of(Refusal.ALREADY_KNOWN);
        }
        List<CharacterJob> sameKind = jobs.stream()
                .filter(known -> catalog.apply(known.jobId()).map(Job::isSpecialization).orElse(false)
                        == job.isSpecialization())
                .toList();
        if (sameKind.size() >= (job.isSpecialization() ? MAX_SPECIALIZATIONS : MAX_BASE_JOBS)) {
            return Optional.of(Refusal.TOO_MANY_JOBS);
        }
        if (job.isSpecialization()) {
            int baseJobId = job.baseJobId().getAsInt();
            boolean trained = find(baseJobId).filter(base -> base.level() >= LEVEL_FOR_SPECIALIZATION).isPresent();
            return trained ? Optional.empty() : Optional.of(Refusal.BASE_JOB_TOO_LOW);
        }
        return sameKind.stream().anyMatch(known -> known.level() < LEVEL_FOR_ANOTHER_JOB)
                ? Optional.of(Refusal.OTHER_JOBS_TOO_LOW)
                : Optional.empty();
    }

    /** Avec ce métier appris en dernier, ou mis à jour à sa place s'il l'est déjà. */
    public CharacterJobs with(CharacterJob job) {
        List<CharacterJob> updated = new ArrayList<>(jobs);
        OptionalInt index = indexOf(job.jobId());
        if (index.isPresent()) {
            updated.set(index.getAsInt(), job);
        } else {
            updated.add(job);
        }
        return new CharacterJobs(updated);
    }

    public CharacterJobs without(int jobId) {
        return new CharacterJobs(jobs.stream().filter(job -> job.jobId() != jobId).toList());
    }

    /** Pods que rapportent les métiers : 5 par niveau, et 1 000 de plus pour un métier au niveau 100. */
    public int pods() {
        return jobs.stream()
                .mapToInt(job -> job.level() * PODS_PER_LEVEL
                        + (job.level() == CharacterJob.MAX_LEVEL ? PODS_AT_MAX_LEVEL : 0))
                .sum();
    }
}
