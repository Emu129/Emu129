package fr.emu129.application.service.bot;

import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.bot.ReportAnomaliesUseCase;
import fr.emu129.application.port.in.bot.WatchBotsUseCase;
import fr.emu129.application.port.out.BotLog;
import fr.emu129.application.port.out.BugTracker;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotAnomaly;
import fr.emu129.domain.bot.BotWatch;

/**
 * Enregistre les anomalies et les signale à l'équipe : un ticket par anomalie, un commentaire par jour au plus quand elle
 * revient, et un nombre limité de nouveaux tickets par jour.
 */
public final class BotReporter implements ReportAnomaliesUseCase, WatchBotsUseCase {

    private static final Duration BETWEEN_COMMENTS = Duration.ofDays(1);
    /** L'outil de suivi ne répond pas : inutile d'insister à chaque passage. */
    private static final Duration BETWEEN_RETRIES = Duration.ofMinutes(15);
    private static final int MAX_TITLE = 200;

    private final BotSettingsStore settings;
    private final BotAnomalies anomalies;
    private final BotWatchman watchman;
    private final BugTracker tracker;
    private final BotLog log;
    private final String serverName;
    private final Clock clock;
    private Instant retryAt = Instant.MIN;

    /**
     * @param serverName le serveur où vivent ces bots
     * @param clock      à l'heure du serveur : elle décide de l'heure à laquelle les tickets du jour repartent de zéro
     */
    public BotReporter(BotSettingsStore settings, BotAnomalies anomalies, BotWatchman watchman, BugTracker tracker, BotLog log,
                       String serverName, Clock clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.anomalies = Objects.requireNonNull(anomalies, "anomalies");
        this.watchman = Objects.requireNonNull(watchman, "watchman");
        this.tracker = Objects.requireNonNull(tracker, "tracker");
        this.log = Objects.requireNonNull(log, "log");
        this.serverName = Objects.requireNonNull(serverName, "serverName");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public synchronized void report() {
        anomalies.save();
        BotWatch watch = settings.current().watch();
        Instant now = clock.instant();
        if (!watch.enabled() || !watch.reporting() || !tracker.isReady() || now.isBefore(retryAt)) {
            return;
        }
        List<BotAnomaly> waiting = anomalies.all().stream().filter(anomaly -> hasNews(anomaly, now))
                .sorted(Comparator.comparing(BotAnomaly::firstSeen)).toList();
        try {
            for (BotAnomaly anomaly : waiting) {
                tell(anomaly, watch.dailyReports(), now);
            }
        } catch (UncheckedIOException unreachable) {
            retryAt = now.plus(BETWEEN_RETRIES);
            log.reportFailed(unreachable);
        }
    }

    /** Jamais signalée, ou revenue depuis hier. */
    private static boolean hasNews(BotAnomaly anomaly, Instant now) {
        return anomaly.ticket().isEmpty() || anomaly.ticket().filter(ticket ->
                anomaly.lastSeen().isAfter(ticket.reportedAt())
                        && !now.isBefore(ticket.reportedAt().plus(BETWEEN_COMMENTS))).isPresent();
    }

    /** L'étiquette vaut pour tous les serveurs : la même anomalie sur deux serveurs n'a qu'un ticket. */
    private void tell(BotAnomaly anomaly, int dailyReports, Instant now) {
        String label = labelOf(anomaly);
        Optional<String> existing = tracker.findOpen(label);
        if (existing.isPresent()) {
            boolean ours = anomaly.ticket().filter(ticket -> ticket.key().equals(existing.get()))
                    .map(BotAnomaly.Ticket::openedByUs).orElse(false);
            tracker.comment(existing.get(), "Toujours là sur " + serverName + " : " + timesSeen(anomaly) + ".");
            anomalies.follow(anomaly, new BotAnomaly.Ticket(existing.get(), ours, now));
        } else if (openedToday(now) < dailyReports) {
            String title = "[Bots] " + anomaly.kind().label() + " : " + anomaly.summary();
            String key = tracker.open(label, title.substring(0, Math.min(MAX_TITLE, title.length())).replace('\n', ' '),
                    describe(anomaly));
            anomalies.follow(anomaly, new BotAnomaly.Ticket(key, true, now));
        }
    }

    private long openedToday(Instant now) {
        LocalDate today = LocalDate.ofInstant(now, clock.getZone());
        return anomalies.all().stream().flatMap(anomaly -> anomaly.ticket().stream()).filter(ticket -> ticket.openedByUs()
                && LocalDate.ofInstant(ticket.reportedAt(), clock.getZone()).equals(today)).count();
    }

    static String labelOf(BotAnomaly anomaly) {
        return "bot-" + Integer.toHexString((anomaly.kind().name() + '|' + anomaly.subject()).hashCode());
    }

    private static String timesSeen(BotAnomaly anomaly) {
        return anomaly.occurrences() + " fois depuis le " + anomaly.firstSeen() + ", la dernière le " + anomaly.lastSeen();
    }

    private String describe(BotAnomaly anomaly) {
        return anomaly.summary() + "\n\nServeur : " + serverName + "\nRelevé par un bot, " + timesSeen(anomaly)
                + "\n\nCe qu'il faisait juste avant :\n{noformat}\n"
                + anomaly.extract().replace("{noformat}", "") + "\n{noformat}";
    }

    @Override
    public List<BotAnomaly> anomalies() {
        return anomalies.all().stream().sorted(Comparator.comparing(BotAnomaly::lastSeen).reversed()).toList();
    }

    @Override
    public void forgetAnomalies() {
        anomalies.forgetAll();
    }

    @Override
    public List<BotAction> journalOf(String botName) {
        return watchman.journalOf(botName);
    }

    @Override
    public boolean canReport() {
        return tracker.isReady();
    }
}
