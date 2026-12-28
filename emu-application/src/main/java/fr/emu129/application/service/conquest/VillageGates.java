package fr.emu129.application.service.conquest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.conquest.Village;

/**
 * Les portes des villages. Ceux de son camp y passent toujours ; les autres doivent battre les gardiens de la porte, qui
 * s'ouvre alors un moment. Quand elle se referme, c'est la salle du prisme qui s'ouvre, moitié moins longtemps.
 */
public final class VillageGates {

    public static final Duration DOOR_TIME = Duration.ofMinutes(10);
    public static final Duration PRISM_TIME = DOOR_TIME.dividedBy(2);

    private final Dominion dominion;
    private final Clock clock;
    /** Quand la porte de chaque village s'est ouverte. */
    private final Map<Integer, Instant> openings = new ConcurrentHashMap<>();

    public VillageGates(Dominion dominion, Clock clock) {
        this.dominion = Objects.requireNonNull(dominion, "dominion");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    boolean isDoorOpen(Village village) {
        return isNeutral(village) || opened(village, Duration.ZERO, DOOR_TIME);
    }

    boolean isPrismOpen(Village village) {
        return isNeutral(village) || opened(village, DOOR_TIME, DOOR_TIME.plus(PRISM_TIME));
    }

    private boolean isNeutral(Village village) {
        return dominion.ownerOf(village.subAreaId()) == Alignment.NEUTRAL;
    }

    private boolean opened(Village village, Duration from, Duration until) {
        Instant now = clock.instant();
        return Optional.ofNullable(openings.get(village.subAreaId()))
                .filter(opened -> !now.isBefore(opened.plus(from)) && now.isBefore(opened.plus(until))).isPresent();
    }

    /** @return faux si la porte, ou la salle du prisme, est déjà ouverte */
    boolean open(Village village) {
        if (isDoorOpen(village) || isPrismOpen(village)) {
            return false;
        }
        openings.put(village.subAreaId(), clock.instant());
        return true;
    }

    /** Ses gardiens sont tombés, et ni la prise du village ni le temps n'ont encore tout refermé. */
    boolean isUnderAttack(Village village) {
        return openings.containsKey(village.subAreaId());
    }

    /** Le village change de camp : tout se referme derrière les vainqueurs. */
    void close(Village village) {
        openings.remove(village.subAreaId());
    }

    /** Pourquoi ce passage est fermé à quelqu'un de ce camp ; vide s'il peut passer. */
    public Optional<String> obstacleTo(Alignment side, MapPosition from, MapPosition to) {
        for (Village village : dominion.territories().villages()) {
            boolean door = village.doors().contains(from);
            if (!door && !village.leadsToPrism(from, to)) {
                continue;
            }
            boolean open = dominion.ownerOf(village.subAreaId()) == side
                    || (door ? isDoorOpen(village) : isPrismOpen(village));
            return open ? Optional.empty() : Optional.of(door
                    ? "La porte du village est fermée : ses gardiens doivent d'abord être vaincus."
                    : "La salle du prisme est fermée : elle s'ouvre quand la porte du village se referme.");
        }
        return Optional.empty();
    }
}
