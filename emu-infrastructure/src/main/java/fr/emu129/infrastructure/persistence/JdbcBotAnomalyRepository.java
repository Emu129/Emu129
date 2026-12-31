package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.BotAnomalyRepository;
import fr.emu129.domain.bot.BotAnomaly;

/** Les anomalies relevées par les bots. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcBotAnomalyRepository implements BotAnomalyRepository {

    private final JdbcClient jdbc;

    public JdbcBotAnomalyRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<BotAnomaly> findAll() {
        return jdbc.sql("""
                        SELECT kind, subject, summary, journal, first_seen, last_seen, occurrences, ticket, ticket_opened,
                               reported_at
                        FROM bot_anomalies ORDER BY first_seen, subject""")
                .query(JdbcBotAnomalyRepository::toAnomaly).list();
    }

    private static BotAnomaly toAnomaly(ResultSet row, int rowNumber) throws SQLException {
        Optional<BotAnomaly.Ticket> ticket = Optional.empty();
        String key = row.getString("ticket");
        if (key != null) {
            ticket = Optional.of(new BotAnomaly.Ticket(key, row.getBoolean("ticket_opened"),
                    Instant.ofEpochMilli(row.getLong("reported_at"))));
        }
        return new BotAnomaly(BotAnomaly.Kind.valueOf(row.getString("kind")), row.getString("subject"),
                row.getString("summary"), row.getString("journal"), Instant.ofEpochMilli(row.getLong("first_seen")),
                Instant.ofEpochMilli(row.getLong("last_seen")), row.getLong("occurrences"), ticket);
    }

    @Override
    public void save(BotAnomaly anomaly) {
        Optional<BotAnomaly.Ticket> ticket = anomaly.ticket();
        jdbc.sql("""
                        INSERT INTO bot_anomalies (kind, subject, summary, journal, first_seen, last_seen, occurrences,
                                                   ticket, ticket_opened, reported_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (kind, subject) DO UPDATE SET last_seen = excluded.last_seen,
                                                                  occurrences = excluded.occurrences,
                                                                  ticket = excluded.ticket,
                                                                  ticket_opened = excluded.ticket_opened,
                                                                  reported_at = excluded.reported_at""")
                .params(anomaly.kind().name(), anomaly.subject(), anomaly.summary(), anomaly.extract(),
                        anomaly.firstSeen().toEpochMilli(), anomaly.lastSeen().toEpochMilli(), anomaly.occurrences(),
                        ticket.map(BotAnomaly.Ticket::key).orElse(null),
                        ticket.map(BotAnomaly.Ticket::openedByUs).orElse(false),
                        ticket.map(known -> known.reportedAt().toEpochMilli()).orElse(0L))
                .update();
    }

    @Override
    public void remove(BotAnomaly anomaly) {
        jdbc.sql("DELETE FROM bot_anomalies WHERE kind = ? AND subject = ?")
                .params(anomaly.kind().name(), anomaly.subject()).update();
    }

    @Override
    public void removeAll() {
        jdbc.sql("DELETE FROM bot_anomalies").update();
    }
}
