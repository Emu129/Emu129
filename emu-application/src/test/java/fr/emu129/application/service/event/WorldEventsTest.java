package fr.emu129.application.service.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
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
    void anEventLaunchedForAWhileGoesBackToItsSetting() {
        WorldEvents events = events();
        events.choose(WorldEvent.HALLOWEEN, EventSchedule.Mode.OFF);

        events.launch(WorldEvent.HALLOWEEN, Duration.ofHours(1));
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isTrue();
        assertThat(events.remaining(WorldEvent.HALLOWEEN)).hasValue(Duration.ofHours(1));
        assertThat(scheduler.delays()).containsExactly(Duration.ofHours(1));

        clock.now = clock.now.plus(Duration.ofMinutes(59));
        events.refresh();
        assertThat(changes).hasSize(1);

        clock.now = clock.now.plus(Duration.ofMinutes(1));
        scheduler.runNext();
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isFalse();
        assertThat(events.remaining(WorldEvent.HALLOWEEN)).isEmpty();
        assertThat(events.schedules().get(WorldEvent.HALLOWEEN).mode()).isEqualTo(EventSchedule.Mode.OFF);
        assertThat(changes).hasSize(2);
    }

    @Test
    void anotherLaunchReplacesTheTimeLeft() {
        WorldEvents events = events();
        events.launch(WorldEvent.HALLOWEEN, Duration.ofMinutes(10));
        events.launch(WorldEvent.HALLOWEEN, Duration.ofMinutes(30));

        clock.now = clock.now.plus(Duration.ofMinutes(10));
        scheduler.runNext();
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).as("the first timer no longer counts").isTrue();

        events.choose(WorldEvent.HALLOWEEN, EventSchedule.Mode.AUTO);
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).as("ended early").isFalse();
        assertThat(events.remaining(WorldEvent.HALLOWEEN)).isEmpty();
    }

    @Test
    void anEventLaunchedJustBeforeItsSeasonGoesOn() {
        clock.now = Instant.parse("2026-10-19T21:30:00Z");
        WorldEvents events = events();
        events.launch(WorldEvent.HALLOWEEN, Duration.ofHours(1));

        clock.now = Instant.parse("2026-10-19T22:30:00Z");
        scheduler.runNext();
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isTrue();
        assertThat(changes).as("never stopped").hasSize(1);
    }

    @Test
    void anEventWithoutScheduleNeverHappens() {
        WorldEvents events = new WorldEvents(Map.of(), clock, scheduler);
        events.choose(WorldEvent.HALLOWEEN, EventSchedule.Mode.ON);
        events.launch(WorldEvent.HALLOWEEN, Duration.ofHours(1));

        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isFalse();
        assertThat(scheduler.delays()).isEmpty();
        assertThat(events.schedules()).isEmpty();
    }
}
