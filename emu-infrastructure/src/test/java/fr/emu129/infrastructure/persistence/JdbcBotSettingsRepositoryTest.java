package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotGrowth;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotPopulation;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotStallMode;
import fr.emu129.domain.bot.BotTalk;
import fr.emu129.domain.bot.BotTopic;
import fr.emu129.domain.bot.BotWatch;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.Breed;

class JdbcBotSettingsRepositoryTest {

    @TempDir
    Path directory;

    private JdbcClient jdbc;
    private JdbcBotSettingsRepository settings;

    @BeforeEach
    void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        TestSave.create(dataSource);
        jdbc = JdbcClient.create(dataSource);
        settings = new JdbcBotSettingsRepository(jdbc);
    }

    @Test
    void aNewServerHasNoBots() {
        assertThat(settings.load()).isEqualTo(BotSettings.DEFAULT);
    }

    @Test
    void everythingComesBackAsItWasSaved() {
        List<Integer> hours = new ArrayList<>(BotPopulation.allDay());
        hours.set(4, 10);
        BotSettings chosen = new BotSettings(true, new BotPopulation(BotPopulation.Mode.RATIO, 3, 150, 60, hours),
                Map.of(BotZone.INCARNAM, 30, BotZone.OTOMAI, 70), Map.of(BotActivity.FIGHT, 5), 12, 130,
                Set.of(Breed.IOP, Breed.PANDAWA), true, new BotHabits(30, 45, 6, false, true, 7, new BotTalk(12,
                        Map.of(BotTopic.MAP, List.of("Salut, toi : ça va ?", "Yop"))),
                        BotStallMode.SELLING, 15), new BotWatch(true, 300, true, 9),
                new BotGrowth(false, 250, true));
        settings.save(BotSettings.DEFAULT);
        settings.save(chosen);
        assertThat(settings.load()).isEqualTo(chosen);
    }

    @Test
    void unreadableSettingsKeepTheBotsOff() {
        settings.save(BotSettings.DEFAULT.switched(true));
        jdbc.sql("UPDATE bot_settings SET value = 'NOWHERE:5' WHERE name = 'zones'").update();
        assertThat(settings.load().enabled()).isFalse();
        jdbc.sql("UPDATE bot_settings SET value = '' WHERE name = 'zones'").update();
        assertThat(settings.load().enabled()).isFalse();
    }
}
