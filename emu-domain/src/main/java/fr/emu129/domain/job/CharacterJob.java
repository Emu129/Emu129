package fr.emu129.domain.job;

/**
 * Un métier exercé par un personnage.
 *
 * @param options options d'artisan choisies dans le livre des métiers (masque du client : payant, gratuit en cas
 *                d'échec, ressources fournies)
 */
public record CharacterJob(int jobId, int level, long experience, int options) {

    public static final int MAX_LEVEL = 100;

    public CharacterJob {
        if (jobId <= 0 || level < 1 || level > MAX_LEVEL || experience < 0 || options < 0) {
            throw new IllegalArgumentException("Invalid character job " + jobId + " level " + level);
        }
    }

    /** Un métier qu'on vient d'apprendre : niveau 1, sans expérience. */
    public static CharacterJob learned(int jobId) {
        return new CharacterJob(jobId, 1, 0, 0);
    }

    /** Le même métier avec de l'expérience en plus ; au niveau 100, il n'en gagne plus. */
    public CharacterJob gain(long gained, JobExperienceTable table) {
        if (level >= table.maxLevel() || gained <= 0) {
            return this;
        }
        long total = experience + gained;
        return at(table.levelFor(total), total);
    }

    /** Le même métier, à ce niveau, avec l'expérience minimale de ce niveau. */
    public CharacterJob atLevel(int newLevel, JobExperienceTable table) {
        return at(newLevel, table.floorOf(newLevel));
    }

    /** Le même métier, à ce niveau et avec cette expérience. */
    public CharacterJob at(int newLevel, long newExperience) {
        return new CharacterJob(jobId, newLevel, newExperience, options);
    }
}
