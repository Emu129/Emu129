package fr.emu129.domain.mount;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Une gestation en cours. Le père est gardé tel qu'il était : il a pu s'enfuir ou changer de main depuis. */
public record Pregnancy(Instant since, int fatherRace, Ancestry fatherAncestry) {

    /** Passé ce délai après le terme, il est trop tard pour assister la mère : ses petits ne survivent pas. */
    private static final Duration PATIENCE = Duration.ofDays(7);

    public Pregnancy {
        Objects.requireNonNull(since, "since");
        Objects.requireNonNull(fatherAncestry, "fatherAncestry");
    }

    public Stage stageAt(Instant now, Duration gestation) {
        Instant term = since.plus(gestation);
        if (now.isBefore(term)) {
            return Stage.GESTATION;
        }
        return now.isBefore(term.plus(PATIENCE)) ? Stage.DUE : Stage.TOO_LATE;
    }

    public enum Stage {
        GESTATION,
        DUE,
        TOO_LATE
    }
}
