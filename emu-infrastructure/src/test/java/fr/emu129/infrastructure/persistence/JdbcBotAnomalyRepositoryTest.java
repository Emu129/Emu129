package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.bot.BotAnomaly;

class JdbcBotAnomalyRepositoryTest {

    private static final Instant NOON = Instant.parse("2026-12-31T12:00:00Z");

    @TempDir
    Path directory;

    private JdbcBotAnomalyRepository anomalies;

    @BeforeEach
    void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        TestSave.create(dataSource);
        anomalies = new JdbcBotAnomalyRepository(JdbcClient.create(dataSource));
    }

    @Test
    void anAnomalyComesBackAsItWasLastSaved() {
        BotAnomaly stuck = new BotAnomaly(BotAnomaly.Kind.STUCK, "map:1", "Coincé", "un\ndeux", NOON);
        BotAnomaly frozen = new BotAnomaly(BotAnomaly.Kind.FROZEN_FIGHT, "map:1", "Figé", "", NOON.plusSeconds(1));
        anomalies.save(stuck);
        anomalies.save(frozen);
        assertThat(anomalies.findAll()).containsExactly(stuck, frozen);

        BotAnomaly followed = stuck.again(NOON.plusSeconds(60)).followedBy(
                new BotAnomaly.Ticket("EMU129-1", true, NOON.plusSeconds(90)));
        anomalies.save(followed);
        assertThat(anomalies.findAll()).containsExactly(followed, frozen);

        anomalies.remove(frozen);
        assertThat(anomalies.findAll()).containsExactly(followed);
        anomalies.removeAll();
        assertThat(anomalies.findAll()).isEmpty();
    }
}
