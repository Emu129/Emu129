package fr.emu129.domain.calendar;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Quand un événement a lieu.
 *
 * @param mode   suivre la saison, ou s'en passer
 * @param season les jours où il a lieu chaque année
 */
public record EventSchedule(Mode mode, EventSeason season) {

    public enum Mode {
        /** Pendant sa saison. */
        AUTO,
        /** Tout le temps. */
        ON,
        /** Jamais. */
        OFF
    }

    public EventSchedule {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(season, "season");
    }

    public EventSchedule withMode(Mode chosen) {
        return new EventSchedule(chosen, season);
    }

    public boolean runsOn(LocalDate date) {
        return switch (mode) {
            case AUTO -> season.includes(date);
            case ON -> true;
            case OFF -> false;
        };
    }
}
