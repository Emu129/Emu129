package fr.emu129.domain.fight.challenge;

import java.util.Objects;
import java.util.OptionalLong;

/**
 * Un challenge du combat, tel que les joueurs le voient.
 *
 * @param target cible désignée, s'il en a une en ce moment
 * @param bonus  bonus en pour cent (expérience et prospection) s'il est réussi
 */
public record Challenge(ChallengeType type, OptionalLong target, int bonus, Status status) {

    public Challenge {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(status, "status");
    }

    public enum Status {
        RUNNING,
        SUCCEEDED,
        FAILED
    }
}
