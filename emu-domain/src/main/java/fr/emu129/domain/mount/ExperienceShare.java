package fr.emu129.domain.mount;

/**
 * Part de l'expérience de combat que le cavalier donne à sa dragodinde, réglée de 0 à 90 % dans sa fiche.
 * Formule des serveurs 1.29 : le cavalier perd la part donnée ; la dragodinde reçoit (part + 20 %) de
 * l'expérience gagnée, multiplié par un coefficient qui baisse avec l'écart de niveau entre eux.
 */
public record ExperienceShare(int percent) {

    public static final ExperienceShare NONE = new ExperienceShare(0);
    public static final int MAX_PERCENT = 90;
    private static final double MOUNT_BASE_SHARE = 0.2;
    private static final double[] COEFFICIENTS = {0.1, 0.08, 0.06, 0.04, 0.03, 0.02, 0.015};
    private static final double FAR_COEFFICIENT = 0.01;
    private static final int LEVELS_PER_STEP = 10;

    public ExperienceShare {
        if (percent < 0 || percent > MAX_PERCENT) {
            throw new IllegalArgumentException("Experience share out of range: " + percent);
        }
    }

    /** Le pourcentage demandé par le client, ramené entre 0 et 90. */
    public static ExperienceShare clamped(int percent) {
        return new ExperienceShare(Math.clamp(percent, 0, MAX_PERCENT));
    }

    /** Répartit l'expérience gagnée en combat par un cavalier. */
    public Split split(long won, int riderLevel, int mountLevel) {
        if (won <= 0) {
            return new Split(Math.max(0, won), 0);
        }
        int step = Math.abs(riderLevel - mountLevel) / LEVELS_PER_STEP;
        double coefficient = step < COEFFICIENTS.length ? COEFFICIENTS[step] : FAR_COEFFICIENT;
        double given = percent / 100.0;
        long kept = won - (long) (won * given);
        long mountGain = Math.round(won * (given + MOUNT_BASE_SHARE) * coefficient);
        return new Split(kept, mountGain);
    }

    /** Ce que garde le cavalier et ce que reçoit sa dragodinde. */
    public record Split(long kept, long mountGain) {
    }
}
