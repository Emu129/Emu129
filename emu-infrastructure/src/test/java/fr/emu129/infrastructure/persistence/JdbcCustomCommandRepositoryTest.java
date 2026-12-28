package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.chat.CommandAction;
import fr.emu129.domain.chat.CustomCommand;
import fr.emu129.domain.item.ItemConditions;

class JdbcCustomCommandRepositoryTest {

    private static final CustomCommand SHOP = new CustomCommand("shop", "aller au Duty Free",
            CommandAction.parseAll("TELEPORT 10114 239"), ItemConditions.NONE, 0);

    @TempDir
    Path directory;

    private JdbcClient jdbc;
    private JdbcCustomCommandRepository commands;

    @BeforeEach
    void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        jdbc = JdbcClient.create(dataSource);
        commands = new JdbcCustomCommandRepository(jdbc);
    }

    private void insert(String name, String actions, String conditions) {
        jdbc.sql("INSERT INTO chat_commands (name, description, actions, conditions, price) VALUES (?, '', ?, ?, 5)")
                .params(name, actions, conditions).update();
    }

    @Test
    void shopComesWithTheDatabase() {
        assertThat(commands.findAll()).containsExactly(SHOP);
    }

    @Test
    void changesApplyAtOnce() {
        insert("arene", "MESSAGE Bientôt", "PL>19");
        assertThat(commands.findAll()).containsExactly(new CustomCommand("arene", "",
                CommandAction.parseAll("MESSAGE Bientôt"), ItemConditions.parse("PL>19"), 5), SHOP);

        jdbc.sql("DELETE FROM chat_commands").update();
        assertThat(commands.findAll()).isEmpty();
    }

    @Test
    void aMalformedRowDoesNotHideTheOthers() {
        insert("danse", "DANCE", "");
        insert("vip", "MESSAGE Salut", "(PL>1");
        insert("zone", "MESSAGE Salut", "ZZ=1");
        assertThat(commands.findAll()).containsExactly(SHOP);
    }
}
