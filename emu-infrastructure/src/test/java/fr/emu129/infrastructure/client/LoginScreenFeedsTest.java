package fr.emu129.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.news.LoginBanner;
import fr.emu129.domain.news.LoginNews;

class LoginScreenFeedsTest {

    @Test
    void writesTheNewsAsTheRssTheClientReads() {
        String rss = LoginScreenFeeds.rss("Emu 1.29", List.of(
                new LoginNews("Mise à jour <1.2> & co", "https://example.org/?a=1&b=2", "", LocalDate.of(2026, 12, 4)),
                new LoginNews("Avec image", "", "https://example.org/i.png", LocalDate.of(2026, 1, 20))));

        assertThat(rss).startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<rss version=\"2.0\"><channel>")
                .contains("<title>Emu 1.29</title>")
                .contains("<item><title>Mise à jour &lt;1.2&gt; &amp; co</title>"
                        + "<link>https://example.org/?a=1&amp;b=2</link>"
                        + "<pubDate>Fri, 4 Dec 2026 00:00:00 GMT</pubDate></item>")
                .contains("<pubDate>Tue, 20 Jan 2026 00:00:00 GMT</pubDate><icon>https://example.org/i.png</icon>")
                .endsWith("</channel></rss>\n");
    }

    @Test
    void writesTheBannersAsLoadVars() {
        assertThat(LoginScreenFeeds.banners(List.of())).isEqualTo("c=0");
        assertThat(LoginScreenFeeds.banners(List.of(new LoginBanner("dragodinde.swf", "Dragodinde à gagner !", ""),
                new LoginBanner("abra.swf", "Abra", "https://example.org/?a=1&b=2"))))
                .isEqualTo("c=2&d1=Dragodinde%20%C3%A0%20gagner%20%21&u1=&g1=dragodinde.swf"
                        + "&d2=Abra&u2=https%3A%2F%2Fexample.org%2F%3Fa%3D1%26b%3D2&g2=abra.swf");
    }
}
