package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.news.LoginBanner;
import fr.emu129.domain.news.LoginNews;

class JdbcLoginScreenRepositoryTest {

    @TempDir
    Path directory;

    private JdbcClient jdbc;
    private JdbcLoginScreenRepository repository;

    @BeforeEach
    void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("test.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        jdbc = JdbcClient.create(dataSource);
        repository = new JdbcLoginScreenRepository(jdbc);
    }

    @Test
    void startsWithAWelcomeNews() {
        assertThat(repository.latestNews(20)).singleElement()
                .satisfies(news -> assertThat(news.title()).startsWith("Bienvenue sur Emu129"))
                .satisfies(news -> assertThat(news.publishedOn()).isEqualTo(LocalDate.now(ZoneOffset.UTC)));
    }

    @Test
    void readsTheLatestNewsFirst() {
        jdbc.sql("DELETE FROM login_news").update();
        jdbc.sql("INSERT INTO login_news (title, link, icon, published_on) VALUES (?, ?, ?, ?)")
                .params("Ancienne", "", "", "2026-01-02").update();
        jdbc.sql("INSERT INTO login_news (title, link, icon, published_on) VALUES (?, ?, ?, ?)")
                .params("Nouvelle", "https://example.org", "https://example.org/i.png", "2026-12-18").update();

        assertThat(repository.latestNews(1)).containsExactly(new LoginNews("Nouvelle", "https://example.org",
                "https://example.org/i.png", LocalDate.of(2026, 12, 18)));
        assertThat(repository.latestNews(20)).extracting(LoginNews::title).containsExactly("Nouvelle", "Ancienne");
    }

    @Test
    void readsTheBannersInTheirOrder() {
        jdbc.sql("INSERT INTO login_banners (position, image, description, link) VALUES (2, 'abra.swf', 'B', '')")
                .update();
        jdbc.sql("INSERT INTO login_banners (position, image) VALUES (1, 'dragodinde.swf')").update();

        assertThat(repository.banners()).containsExactly(new LoginBanner("dragodinde.swf", "", ""),
                new LoginBanner("abra.swf", "B", ""));
    }
}
