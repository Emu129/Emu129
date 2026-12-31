package fr.emu129.bootstrap.config.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import fr.emu129.application.service.event.WorldEvents;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.domain.calendar.EventSeason;
import fr.emu129.domain.calendar.WorldEvent;

/** Chaque événement, aussi ceux à venir, n'a lieu qu'à ses dates d'origine (EMU129-357). */
class EventSeasonsTest {

    private static final ZoneId FRANCE = ZoneId.of("Europe/Paris");
    private static final LocalTime LAST_MINUTE = LocalTime.of(23, 59);
    private static final int YEAR = 2027;

    @EnableConfigurationProperties(EmuProperties.class)
    static class Settings {
    }

    private final ApplicationContextRunner server = new ApplicationContextRunner()
            .withUserConfiguration(Settings.class, ServerRulesConfiguration.class);

    @ParameterizedTest
    @EnumSource(WorldEvent.class)
    void anEventLastsFromItsFirstDayToItsLast(WorldEvent event) {
        server.run(context -> {
            ServerRules rules = context.getBean(ServerRules.class);
            assertThat(rules.events()).as("its dates").containsKey(event);
            EventSeason season = rules.events().get(event).season();
            LocalDate first = season.from().atYear(YEAR);
            LocalDate last = season.end(first);

            assertThat(runsAt(rules, event, first.minusDays(1).atTime(LAST_MINUTE))).as("the day before").isFalse();
            assertThat(runsAt(rules, event, first.atStartOfDay())).as("the first day").isTrue();
            assertThat(runsAt(rules, event, last.atTime(LAST_MINUTE))).as("the last day").isTrue();
            assertThat(runsAt(rules, event, last.plusDays(1).atStartOfDay())).as("the day after").isFalse();
        });
    }

    @Test
    void christmasGoesOnThroughTheNewYear() {
        server.run(context -> {
            ServerRules rules = context.getBean(ServerRules.class);
            assertThat(runsAt(rules, WorldEvent.CHRISTMAS, LocalDate.of(YEAR, 12, 31).atTime(LAST_MINUTE))).isTrue();
            assertThat(runsAt(rules, WorldEvent.CHRISTMAS, LocalDate.of(YEAR + 1, 1, 1).atStartOfDay())).isTrue();
        });
    }

    private static boolean runsAt(ServerRules rules, WorldEvent event, LocalDateTime time) {
        Clock clock = Clock.fixed(time.atZone(FRANCE).toInstant(), FRANCE);
        return new WorldEvents(rules.events(), clock, (delay, task) -> {
        }).isRunning(event);
    }
}
