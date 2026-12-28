package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.prison.Prisoner;

/** Les prisonniers d'une vraie sauvegarde SQLite. */
class JdbcPrisonerRepositoryTest {

    @Test
    void prisonersAreKeptUntilReleased(@TempDir Path directory) {
        // Sans clefs étrangères : les personnages ne sont pas créés.
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        JdbcPrisonerRepository prisoners = new JdbcPrisonerRepository(JdbcClient.create(dataSource));
        Instant noon = Instant.parse("2026-12-28T12:00:00Z");
        Prisoner first = new Prisoner(new CharacterId(1), Alignment.BONTA, 3, noon);
        Prisoner second = new Prisoner(new CharacterId(2), Alignment.BRAKMAR, 9, noon);

        prisoners.save(first);
        prisoners.save(second);
        assertThat(prisoners.find(first.id())).contains(first);
        assertThat(prisoners.findHeldBy(Alignment.BRAKMAR)).containsExactly(second);

        Prisoner again = new Prisoner(first.id(), Alignment.BONTA, 4, noon.plusSeconds(60));
        prisoners.save(again);
        assertThat(prisoners.findHeldBy(Alignment.BONTA)).containsExactly(again);

        prisoners.release(first.id());
        assertThat(prisoners.find(first.id())).isEmpty();
    }
}
