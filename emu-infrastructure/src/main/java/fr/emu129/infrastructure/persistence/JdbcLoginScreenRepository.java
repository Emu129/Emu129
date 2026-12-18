package fr.emu129.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.LoginScreenRepository;
import fr.emu129.domain.news.LoginBanner;
import fr.emu129.domain.news.LoginNews;

/** News et encarts de l'écran de connexion. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcLoginScreenRepository implements LoginScreenRepository {

    private final JdbcClient jdbc;

    public JdbcLoginScreenRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<LoginNews> latestNews(int limit) {
        return jdbc.sql("""
                SELECT title, link, icon, published_on FROM login_news
                ORDER BY published_on DESC, id DESC LIMIT ?""")
                .param(limit)
                // La date est lue en texte : SQLite la garde ainsi, PostgreSQL la rend au même format.
                .query((row, rowNumber) -> new LoginNews(row.getString("title"), row.getString("link"),
                        row.getString("icon"), LocalDate.parse(row.getString("published_on").substring(0, 10))))
                .list();
    }

    @Override
    public List<LoginBanner> banners() {
        return jdbc.sql("SELECT image, description, link FROM login_banners ORDER BY position, id")
                .query((row, rowNumber) -> new LoginBanner(row.getString("image"), row.getString("description"),
                        row.getString("link")))
                .list();
    }
}
