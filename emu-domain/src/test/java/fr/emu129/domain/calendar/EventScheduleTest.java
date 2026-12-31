package fr.emu129.domain.calendar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.MonthDay;

import org.junit.jupiter.api.Test;

class EventScheduleTest {

    private static final EventSeason AUTUMN = new EventSeason(MonthDay.of(10, 20), MonthDay.of(11, 3));
    private static final EventSeason WINTER = new EventSeason(MonthDay.of(12, 1), MonthDay.of(1, 7));

    @Test
    void aSeasonCountsItsFirstAndLastDays() {
        assertThat(AUTUMN.includes(LocalDate.of(2026, 10, 19))).isFalse();
        assertThat(AUTUMN.includes(LocalDate.of(2026, 10, 20))).isTrue();
        assertThat(AUTUMN.includes(LocalDate.of(2027, 11, 3))).isTrue();
        assertThat(AUTUMN.includes(LocalDate.of(2027, 11, 4))).isFalse();
    }

    @Test
    void aSeasonMayRunOverTheNewYear() {
        assertThat(WINTER.includes(LocalDate.of(2026, 11, 30))).isFalse();
        assertThat(WINTER.includes(LocalDate.of(2026, 12, 1))).isTrue();
        assertThat(WINTER.includes(LocalDate.of(2027, 1, 7))).isTrue();
        assertThat(WINTER.includes(LocalDate.of(2027, 1, 8))).isFalse();
    }

    @Test
    void aForcedEventForgetsItsSeason() {
        EventSchedule schedule = new EventSchedule(EventSchedule.Mode.AUTO, AUTUMN);
        LocalDate summer = LocalDate.of(2026, 7, 14);
        LocalDate halloween = LocalDate.of(2026, 10, 31);

        assertThat(schedule.runsOn(summer)).isFalse();
        assertThat(schedule.runsOn(halloween)).isTrue();
        assertThat(schedule.withMode(EventSchedule.Mode.ON).runsOn(summer)).isTrue();
        assertThat(schedule.withMode(EventSchedule.Mode.OFF).runsOn(halloween)).isFalse();
    }

    @Test
    void anEventIsFoundByEitherOfItsNames() {
        assertThat(WorldEvent.named("halloween")).contains(WorldEvent.HALLOWEEN);
        assertThat(WorldEvent.named("HALOUINE")).contains(WorldEvent.HALLOWEEN);
        assertThat(WorldEvent.named("carnaval")).isEmpty();
        assertThat(WorldEvent.HALLOWEEN.title()).isEqualTo("Halouine");
        assertThat(WorldEvent.named("1")).hasValue(WorldEvent.CHRISTMAS);
        assertThat(WorldEvent.named("2")).hasValue(WorldEvent.HALLOWEEN);
        assertThat(WorldEvent.named("3")).hasValue(WorldEvent.GROZILLA);
        assertThat(WorldEvent.named("4")).hasValue(WorldEvent.VALENTINE);
    }

    @Test
    void aMaskNeedsPositiveOdds() {
        assertThatThrownBy(() -> new LuckyMask(1, WorldEvent.HALLOWEEN, 2, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new LuckyMask(1, WorldEvent.HALLOWEEN, 2, 1).oneIn()).isOne();
    }
}
