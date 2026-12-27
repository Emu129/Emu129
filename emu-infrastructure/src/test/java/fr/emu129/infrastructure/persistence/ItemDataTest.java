package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.item.ItemConditions;

/** Les objets des données ne demandent rien que le serveur ne sache faire ou n'ait écarté pour une raison écrite. */
class ItemDataTest {

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource(new SQLiteConfig());
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
    }

    @Test
    void everyItemConditionIsCheckedOrKnownAsNotApplicable() {
        List<String> expressions = jdbc.queryForList("SELECT expression FROM item_template_conditions", String.class);

        assertThat(expressions).isNotEmpty()
                .allSatisfy(expression -> assertThat(ItemConditions.parse(expression).unknownCriteria()).isEmpty());
    }
}
