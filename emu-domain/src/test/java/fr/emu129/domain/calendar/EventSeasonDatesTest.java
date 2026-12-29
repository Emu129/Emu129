package fr.emu129.domain.calendar;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.MonthDay;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EventSeasonDatesTest {

    private static final EventSeason HALLOWEEN = new EventSeason(MonthDay.of(10, 20), MonthDay.of(11, 3));
    private static final EventSeason CHRISTMAS = new EventSeason(MonthDay.of(12, 1), MonthDay.of(1, 6));

    @ParameterizedTest
    @CsvSource({
        "2026-10-19, 2026-10-20, 2026-11-03",
        "2026-10-20, 2026-10-20, 2026-11-03",
        "2026-11-03, 2026-10-20, 2026-11-03",
        "2026-11-04, 2027-10-20, 2027-11-03",
    })
    void aSeasonIsTheOneUnderWayOrTheNext(LocalDate day, LocalDate from, LocalDate until) {
        assertThat(HALLOWEEN.start(day)).isEqualTo(from);
        assertThat(HALLOWEEN.end(day)).isEqualTo(until);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-11-30, 2026-12-01, 2027-01-06",
        "2026-12-01, 2026-12-01, 2027-01-06",
        "2027-01-06, 2026-12-01, 2027-01-06",
        "2027-01-07, 2027-12-01, 2028-01-06",
    })
    void aSeasonMayCrossTheNewYear(LocalDate day, LocalDate from, LocalDate until) {
        assertThat(CHRISTMAS.start(day)).isEqualTo(from);
        assertThat(CHRISTMAS.end(day)).isEqualTo(until);
    }
}
