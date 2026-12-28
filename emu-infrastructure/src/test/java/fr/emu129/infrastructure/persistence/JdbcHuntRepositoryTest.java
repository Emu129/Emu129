package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.hunt.Hunt;

/** Les contrats de traque d'une vraie sauvegarde SQLite. */
class JdbcHuntRepositoryTest {

    @Test
    void contractsAreKept(@TempDir Path directory) {
        // Sans clefs étrangères : les personnages ne sont pas créés.
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        JdbcHuntRepository hunts = new JdbcHuntRepository(JdbcClient.create(dataSource));
        Instant noon = Instant.parse("2026-12-28T12:00:00Z");
        CharacterId hunter = new CharacterId(1);
        Hunt first = Hunt.starting(hunter, new CharacterId(2), noon);
        Hunt second = Hunt.starting(hunter, new CharacterId(3), noon.plusSeconds(700));

        hunts.save(first);
        hunts.save(second);
        hunts.save(Hunt.starting(new CharacterId(2), hunter, noon));
        assertThat(hunts.findByHunter(hunter)).containsExactly(second, first);
        Hunt again = Hunt.starting(hunter, new CharacterId(2), noon.plusSeconds(90_000)).ended(Hunt.Outcome.WON);
        hunts.save(again);
        assertThat(hunts.findByHunter(hunter)).containsExactly(again, second);
        hunts.forget(hunter);
        assertThat(hunts.findByHunter(hunter)).isEmpty();
        assertThat(hunts.findByHunter(new CharacterId(2))).hasSize(1);
    }
}
