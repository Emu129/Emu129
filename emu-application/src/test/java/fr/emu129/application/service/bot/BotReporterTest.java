package fr.emu129.application.service.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryBotAnomalies;
import fr.emu129.application.fake.InMemoryBotSettings;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.BotLog;
import fr.emu129.application.port.out.BugTracker;
import fr.emu129.domain.bot.BotAnomaly;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotWatch;

class BotReporterTest {

    private final TestClock clock = new TestClock();
    private final InMemoryBotAnomalies saved = new InMemoryBotAnomalies();
    private final BotAnomalies anomalies = new BotAnomalies(saved);
    private final BotSettingsStore settings = new BotSettingsStore(new InMemoryBotSettings());
    private final Map<String, String> openBugs = new HashMap<>();
    private final List<String> titles = new ArrayList<>();
    private final List<String> descriptions = new ArrayList<>();
    private final List<String> comments = new ArrayList<>();
    private final List<RuntimeException> failures = new ArrayList<>();
    private boolean ready = true;
    private boolean down;
    private int calls;
    private final BugTracker tracker = new BugTracker() {
        @Override
        public boolean isReady() {
            return ready;
        }

        @Override
        public Optional<String> findOpen(String label) {
            calls++;
            if (down) {
                throw new UncheckedIOException(new IOException("down"));
            }
            return Optional.ofNullable(openBugs.get(label));
        }

        @Override
        public String open(String label, String title, String description) {
            titles.add(title);
            descriptions.add(description);
            openBugs.put(label, "EMU-" + titles.size());
            return openBugs.get(label);
        }

        @Override
        public void comment(String key, String text) {
            comments.add(key + " " + text);
        }
    };
    private final BotLog log = new BotLog() {
        @Override
        public void started(int target) {
        }

        @Override
        public void stopped(int removed) {
        }

        @Override
        public void failed(String botName, RuntimeException failure) {
        }

        @Override
        public void reportFailed(RuntimeException failure) {
            failures.add(failure);
        }
    };
    private final BotReporter reporter = new BotReporter(settings, anomalies,
            new BotWatchman(new InMemoryPresence(), bot -> List.of(), anomalies, new InMemoryCombatData(), clock),
            tracker, log, "Lithiniel", clock);

    @BeforeEach
    void switchOn() {
        watch(true, 5);
    }

    private void watch(boolean reporting, int daily) {
        settings.save(BotSettings.DEFAULT.watched(new BotWatch(true, 100, reporting, daily)));
    }

    private void seen(int map) {
        anomalies.seen(BotAnomaly.Kind.STUCK, "map:" + map, "Coincé sur " + map, () -> "ligne 1\nligne 2", clock.instant());
    }

    @Test
    void aNewAnomalyGetsOneTicketWithTheJournal() {
        seen(1);
        reporter.report();
        reporter.report();
        assertThat(titles).containsExactly("[Bots] Bot bloqué : Coincé sur 1");
        assertThat(descriptions.getFirst()).contains("Lithiniel", "ligne 1\nligne 2");
        assertThat(comments).isEmpty();
        assertThat(reporter.anomalies()).singleElement().satisfies(anomaly ->
                assertThat(anomaly.ticket().orElseThrow().key()).isEqualTo("EMU-1"));
        assertThat(saved.findAll()).as("known after a restart").isEqualTo(reporter.anomalies());
    }

    @Test
    void whenItComesBackItIsCommentedOnceADay() {
        seen(1);
        reporter.report();
        clock.advance(Duration.ofHours(23));
        seen(1);
        reporter.report();
        assertThat(comments).isEmpty();
        clock.advance(Duration.ofHours(1));
        reporter.report();
        reporter.report();
        assertThat(comments).singleElement().satisfies(comment -> assertThat(comment).startsWith("EMU-1 ")
                .contains("2 fois"));
        clock.advance(Duration.ofDays(3));
        reporter.report();
        assertThat(comments).as("not seen since").hasSize(1);
        assertThat(titles).hasSize(1);
    }

    @Test
    void aBugKnownOnAnotherServerIsNotOpenedTwice() {
        seen(1);
        openBugs.put(BotReporter.labelOf(anomalies.all().iterator().next()), "EMU-99");
        reporter.report();
        assertThat(titles).isEmpty();
        assertThat(comments).singleElement().satisfies(comment -> assertThat(comment).startsWith("EMU-99 "));
    }

    @Test
    void aFixedBugThatComesBackGetsANewTicket() {
        seen(1);
        reporter.report();
        openBugs.clear();
        clock.advance(Duration.ofDays(2));
        seen(1);
        reporter.report();
        assertThat(titles).hasSize(2);
    }

    @Test
    void ticketsAreLimitedEachDay() {
        watch(true, 2);
        for (int map = 0; map < 5; map++) {
            seen(map);
        }
        reporter.report();
        reporter.report();
        assertThat(titles).hasSize(2);
        clock.advance(Duration.ofDays(1));
        reporter.report();
        assertThat(titles).hasSize(4);
    }

    @Test
    void nothingLeavesTheServerUnlessAsked() {
        seen(1);
        watch(false, 5);
        reporter.report();
        ready = false;
        watch(true, 5);
        reporter.report();
        assertThat(reporter.canReport()).isFalse();
        assertThat(calls).isZero();
        assertThat(saved.findAll()).as("but it is kept").hasSize(1);
        reporter.forgetAnomalies();
        assertThat(reporter.anomalies()).isEmpty();
        assertThat(saved.findAll()).isEmpty();
    }

    @Test
    void aSilentTrackerIsTriedAgainLater() {
        down = true;
        seen(1);
        reporter.report();
        down = false;
        reporter.report();
        assertThat(failures).hasSize(1);
        assertThat(calls).isEqualTo(1);
        clock.advance(Duration.ofMinutes(15));
        reporter.report();
        assertThat(titles).hasSize(1);
    }
}
