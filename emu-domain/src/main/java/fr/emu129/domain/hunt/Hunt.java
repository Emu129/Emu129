package fr.emu129.domain.hunt;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import fr.emu129.domain.character.CharacterId;

/** Un contrat de traque : ce chasseur doit battre cette cible dans une agression. */
public record Hunt(CharacterId hunterId, CharacterId targetId, Instant startedAt, Outcome outcome) {

    /** Le même joueur n'est donné deux fois au même chasseur qu'après ce délai. */
    public static final Duration SAME_TARGET_REST = Duration.ofDays(1);
    /** Un chasseur n'obtient de nouveau contrat qu'après ce délai, quelle qu'ait été l'issue du précédent. */
    public static final Duration CONTRACT_REST = Duration.ofMinutes(10);

    /** Où en est le contrat. */
    public enum Outcome { RUNNING, WON, LOST, ABANDONED }

    public Hunt {
        Objects.requireNonNull(hunterId, "hunterId");
        Objects.requireNonNull(targetId, "targetId");
        Objects.requireNonNull(startedAt, "startedAt");
        Objects.requireNonNull(outcome, "outcome");
        if (hunterId.equals(targetId)) {
            throw new IllegalArgumentException("Nobody hunts themselves: " + hunterId);
        }
    }

    public static Hunt starting(CharacterId hunterId, CharacterId targetId, Instant now) {
        return new Hunt(hunterId, targetId, now, Outcome.RUNNING);
    }

    public boolean isRunning() {
        return outcome == Outcome.RUNNING;
    }

    public Hunt ended(Outcome end) {
        return new Hunt(hunterId, targetId, startedAt, end);
    }

    /** Sa cible ne peut pas encore lui être redonnée. */
    public boolean restsTarget(Instant now) {
        return now.isBefore(startedAt.plus(SAME_TARGET_REST));
    }

    /** Ce qu'il lui reste à attendre avant un autre contrat ; zéro s'il n'attend plus. */
    public Duration untilNextContract(Instant now) {
        Duration left = Duration.between(now, startedAt.plus(CONTRACT_REST));
        return left.isNegative() ? Duration.ZERO : left;
    }
}
