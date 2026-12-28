package fr.emu129.domain.prison;

import java.time.Duration;

/**
 * Ce que risque un joueur d'un certain grade.
 *
 * @param duration   temps à passer en prison
 * @param questionId ce que lui dit le gardien, qui propose d'attendre ou de payer
 */
public record Sentence(Duration duration, int questionId) {

    public Sentence {
        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException("Invalid duration: " + duration);
        }
    }
}
