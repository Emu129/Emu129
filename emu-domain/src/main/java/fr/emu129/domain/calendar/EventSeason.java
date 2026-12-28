package fr.emu129.domain.calendar;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Objects;

/**
 * Les jours de l'année où un événement a lieu, premier et dernier compris. Une saison peut passer le nouvel an.
 *
 * @param from premier jour
 * @param to   dernier jour
 */
public record EventSeason(MonthDay from, MonthDay to) {

    public EventSeason {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
    }

    public boolean includes(LocalDate date) {
        MonthDay day = MonthDay.from(date);
        return from.isAfter(to) ? !day.isBefore(from) || !day.isAfter(to) : !day.isBefore(from) && !day.isAfter(to);
    }
}
