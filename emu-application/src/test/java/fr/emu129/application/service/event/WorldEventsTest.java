package fr.emu129.application.service.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.MonthDay;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.EventSeason;
import fr.emu129.domain.calendar.WorldEvent;

class WorldEventsTest {

    private static final EventSchedule SCHEDULE = new EventSchedule(EventSchedule.Mode.AUTO,
            new EventSeason(MonthDay.of(10, 20), MonthDay.of(11, 3)));

    private final CalendarClock clock = new CalendarClock();
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final List<WorldEvent> changes = new ArrayList<>();

    /** Une horloge dont on choisit l'instant. */
    private static final class CalendarClock extends Clock {
        private Instant now = Instant.parse("2026-10-19T12:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private WorldEvents events() {
        WorldEvents events = new WorldEvents(Map.of(WorldEvent.HALLOWEEN, SCHEDULE), clock, scheduler);
        events.onChange(changes::add);
        return events;
    }

    @Test
    void anEventBeginsAndEndsAtMidnightInFrance() {
        WorldEvents events = events();
        events.watch();
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isFalse();

        clock.now = Instant.parse("2026-10-19T21:59:00Z");
        scheduler.runNext();
        assertThat(changes).isEmpty();

        clock.now = Instant.parse("2026-10-19T22:00:00Z");
        scheduler.runNext();
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isTrue();
        assertThat(changes).containsExactly(WorldEvent.HALLOWEEN);

        scheduler.runNext();
        assertThat(changes).as("nothing new").hasSize(1);

        clock.now = Instant.parse("2026-11-03T23:00:00Z");
        scheduler.runNext();
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isFalse();
        assertThat(changes).hasSize(2);
        assertThat(scheduler.delays()).as("keeps watching").containsExactly(WorldEvents.CHECK_EVERY);
    }

    @Test
    void aServerStartedDuringTheEventHasItAtOnce() {
        clock.now = Instant.parse("2026-10-31T12:00:00Z");

        assertThat(events().isRunning(WorldEvent.HALLOWEEN)).isTrue();
        assertThat(changes).isEmpty();
    }

    @Test
    void aGameMasterRunsAnEventThenGivesItBackItsDates() {
        WorldEvents events = events();

        events.choose(WorldEvent.HALLOWEEN, EventSchedule.Mode.ON);
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isTrue();
        assertThat(events.schedules()).containsEntry(WorldEvent.HALLOWEEN, SCHEDULE.withMode(EventSchedule.Mode.ON));

        events.choose(WorldEvent.HALLOWEEN, EventSchedule.Mode.AUTO);
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isFalse();
        assertThat(changes).hasSize(2);
    }

    @Test
    void anEventWithoutScheduleNeverHappens() {
        WorldEvents events = new WorldEvents(Map.of(), clock, scheduler);
        events.choose(WorldEvent.HALLOWEEN, EventSchedule.Mode.ON);

        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isFalse();
        assertThat(events.schedules()).isEmpty();
    }
}
