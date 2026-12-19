package fr.emu129.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.LoginScreenRepository;
import fr.emu129.domain.news.LoginBanner;
import fr.emu129.domain.news.LoginNews;

class RssLoginNewsFeedTest {

    private static final String FEED = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel><title>Emu129</title><link>https://example.org/</link>
            <item><title>Le site ouvre &amp; co</title><link>https://example.org/news/site/</link>
            <guid>https://example.org/news/site/</guid><pubDate>Sat, 19 Dec 2026 00:00:00 GMT</pubDate>
            <icon>https://example.org/img/i.png</icon><description>Résumé</description></item>
            <item><title>Métiers</title><link>https://example.org/news/jobs/</link>
            <pubDate>Fri, 4 Dec 2026 00:00:00 GMT</pubDate></item>
            </channel></rss>
            """;

    private static final LoginNews DATABASE_NEWS = new LoginNews("Depuis la base", "", "", LocalDate.of(2026, 1, 1));
    private static final LoginBanner BANNER = new LoginBanner("abra.swf", "Abra", "");

    private final LoginScreenRepository database = new LoginScreenRepository() {
        @Override
        public List<LoginNews> latestNews(int limit) {
            return List.of(DATABASE_NEWS);
        }

        @Override
        public List<LoginBanner> banners() {
            return List.of(BANNER);
        }
    };

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-19T12:00:00Z"));

    @Test
    void readsTitleLinkIconAndDateOfEachItem() {
        assertThat(RssLoginNewsFeed.parse(FEED)).containsExactly(
                new LoginNews("Le site ouvre & co", "https://example.org/news/site/", "https://example.org/img/i.png",
                        LocalDate.of(2026, 12, 19)),
                new LoginNews("Métiers", "https://example.org/news/jobs/", "", LocalDate.of(2026, 12, 4)));
    }

    @Test
    void refusesDoctypes() {
        assertThatThrownBy(() -> RssLoginNewsFeed.parse(
                "<?xml version=\"1.0\"?><!DOCTYPE r [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><rss>&x;</rss>"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void servesTheFeedUpToTheLimitAndKeepsTheBannersOfTheDatabase() {
        RssLoginNewsFeed feed = new RssLoginNewsFeed(database, () -> FEED, clock, Duration.ofMinutes(5));

        assertThat(feed.latestNews(1)).extracting(LoginNews::title).containsExactly("Le site ouvre & co");
        assertThat(feed.latestNews(20)).hasSize(2);
        assertThat(feed.banners()).containsExactly(BANNER);
    }

    @Test
    void readsTheFeedAgainOnlyAfterTheRefreshDelay() {
        Deque<String> answers = new ArrayDeque<>(List.of(FEED, FEED.replace("Métiers", "Forgemagie")));
        RssLoginNewsFeed feed = new RssLoginNewsFeed(database, answers::pop, clock, Duration.ofMinutes(5));

        assertThat(feed.latestNews(20)).extracting(LoginNews::title).contains("Métiers");
        clock.advance(Duration.ofMinutes(4));
        assertThat(feed.latestNews(20)).extracting(LoginNews::title).contains("Métiers");
        clock.advance(Duration.ofMinutes(1));
        assertThat(feed.latestNews(20)).extracting(LoginNews::title).contains("Forgemagie");
    }

    @Test
    void keepsThePreviousNewsWhenTheFeedFails() {
        Deque<Object> answers = new ArrayDeque<>(List.of(FEED, new IOException("down")));
        RssLoginNewsFeed feed = new RssLoginNewsFeed(database, () -> {
            Object answer = answers.pop();
            if (answer instanceof IOException failure) {
                throw failure;
            }
            return (String) answer;
        }, clock, Duration.ofMinutes(5));

        feed.latestNews(20);
        clock.advance(Duration.ofMinutes(5));
        assertThat(feed.latestNews(20)).hasSize(2);
    }

    @Test
    void fallsBackToTheDatabaseWhenTheFeedWasNeverRead() {
        RssLoginNewsFeed feed = new RssLoginNewsFeed(database, () -> "not xml", clock, Duration.ofMinutes(5));

        assertThat(feed.latestNews(20)).containsExactly(DATABASE_NEWS);
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
