package fr.emu129.domain.monster;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Étoiles d'un groupe de monstres : plus un groupe attend sur la carte sans être attaqué, plus il rapporte.
 * Chaque palier de temps écoulé ajoute un bonus en pour cent (une étoile vaut 20 %), jusqu'à un plafond. Le
 * bonus s'ajoute à l'expérience et à la prospection de l'équipe qui bat le groupe.
 *
 * @param step           temps à attendre pour chaque palier
 * @param percentPerStep bonus gagné à chaque palier
 * @param maxPercent     bonus maximal
 */
public record GroupStars(Duration step, int percentPerStep, int maxPercent) {

    /** Une étoile vaut ce bonus, dans l'affichage du client. */
    public static final int PERCENT_PER_STAR = 20;
    /** Une étoile par heure, dix étoiles au plus (200 %). */
    public static final GroupStars DEFAULT = new GroupStars(Duration.ofHours(1), PERCENT_PER_STAR, 200);

    public GroupStars {
        Objects.requireNonNull(step, "step");
        if (step.isZero() || step.isNegative() || percentPerStep < 0 || maxPercent < 0) {
            throw new IllegalArgumentException("Invalid star rules " + step + ", " + percentPerStep + ", "
                    + maxPercent);
        }
    }

    /** Bonus en pour cent du groupe à cet instant ; 0 pour un groupe sans date ou à peine apparu. */
    public int bonusOf(MonsterGroup group, Instant now) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(now, "now");
        if (group.spawnedAt().equals(MonsterGroup.UNDATED) || !now.isAfter(group.spawnedAt())) {
            return 0;
        }
        long steps = Duration.between(group.spawnedAt(), now).dividedBy(step);
        return (int) Math.min(maxPercent, steps * percentPerStep);
    }
}
