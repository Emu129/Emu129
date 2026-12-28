package fr.emu129.domain.prison;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.alignment.Alignment;

/**
 * Les prisons du monde et la peine de chaque grade.
 *
 * @param sentences par grade ; un grade sans peine n'est délivré que par un compatriote
 */
public record PenalCode(Collection<Prison> prisons, Map<Integer, Sentence> sentences) {

    public PenalCode {
        prisons = List.copyOf(prisons);
        sentences = Map.copyOf(sentences);
    }

    public Optional<Prison> prisonOf(Alignment city) {
        return prisons.stream().filter(prison -> prison.city() == city).findFirst();
    }

    public Optional<Prison> prisonOn(int mapId) {
        return prisons.stream().filter(prison -> prison.isOn(mapId)).findFirst();
    }

    /** Ce que le gardien de sa prison dit à ce prisonnier. */
    public Optional<Integer> questionFor(Prisoner prisoner) {
        return prisonOf(prisoner.city()).map(prison -> Optional.ofNullable(sentences.get(prisoner.grade()))
                .map(Sentence::questionId).orElse(prison.hopelessQuestionId()));
    }

    /** Ce qu'il lui reste à purger, zéro s'il peut sortir ; vide si le temps ne le libérera pas. */
    public Optional<Duration> remaining(Prisoner prisoner, Instant now) {
        return Optional.ofNullable(sentences.get(prisoner.grade()))
                .map(sentence -> Duration.between(now, prisoner.since().plus(sentence.duration())))
                .map(left -> left.isNegative() ? Duration.ZERO : left);
    }
}
