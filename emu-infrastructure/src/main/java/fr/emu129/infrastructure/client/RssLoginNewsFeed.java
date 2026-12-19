package fr.emu129.infrastructure.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import fr.emu129.application.port.out.LoginScreenRepository;
import fr.emu129.domain.news.LoginBanner;
import fr.emu129.domain.news.LoginNews;

/**
 * News de l'écran de connexion tirées d'un flux RSS (celui du site, /news.xml), à la place de la table login_news.
 * Le flux est relu au plus toutes les {@code refresh} ; s'il ne répond pas, les dernières news lues restent, et à
 * défaut celles de la base. Les encarts du bas viennent toujours de la base.
 */
public final class RssLoginNewsFeed implements LoginScreenRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(RssLoginNewsFeed.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    /** Lit le texte du flux. */
    @FunctionalInterface
    public interface Source {
        String read() throws IOException, InterruptedException;
    }

    private final LoginScreenRepository fallback;
    private final Source source;
    private final Clock clock;
    private final Duration refresh;

    private List<LoginNews> cached;
    private Instant readAt = Instant.MIN;

    public RssLoginNewsFeed(LoginScreenRepository fallback, Source source, Clock clock, Duration refresh) {
        this.fallback = Objects.requireNonNull(fallback, "fallback");
        this.source = Objects.requireNonNull(source, "source");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.refresh = Objects.requireNonNull(refresh, "refresh");
    }

    /** Flux lu en HTTP(S), relu toutes les cinq minutes. */
    public static RssLoginNewsFeed fromUrl(LoginScreenRepository fallback, URI feed, Clock clock) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        HttpRequest request = HttpRequest.newBuilder(feed).timeout(TIMEOUT).GET().build();
        Source source = () -> {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode());
            }
            return response.body();
        };
        return new RssLoginNewsFeed(fallback, source, clock, Duration.ofMinutes(5));
    }

    @Override
    public synchronized List<LoginNews> latestNews(int limit) {
        Instant now = clock.instant();
        if (cached == null || !now.isBefore(readAt.plus(refresh))) {
            try {
                cached = parse(source.read());
            } catch (IOException | IllegalArgumentException e) {
                LOGGER.warn("News feed unreadable, keeping the previous news: {}", e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            // Même en échec : on ne relance pas une lecture à chaque écran de connexion.
            readAt = now;
        }
        List<LoginNews> news = cached != null ? cached : fallback.latestNews(limit);
        return news.subList(0, Math.min(limit, news.size()));
    }

    @Override
    public List<LoginBanner> banners() {
        return fallback.banners();
    }

    /** Les éléments item d'un flux RSS 2.0 : title, link, pubDate et icon (facultatif, propre au client 1.29). */
    public static List<LoginNews> parse(String xml) {
        Document document = read(xml);
        NodeList items = document.getElementsByTagName("item");
        List<LoginNews> news = new ArrayList<>();
        for (int index = 0; index < items.getLength(); index++) {
            Element item = (Element) items.item(index);
            String title = text(item, "title");
            if (title.isEmpty()) {
                continue;
            }
            news.add(new LoginNews(title, text(item, "link"), text(item, "icon"), date(text(item, "pubDate"))));
        }
        return List.copyOf(news);
    }

    private static Document read(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Aucun DTD ni entité externe : le flux vient d'ailleurs.
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalArgumentException("invalid RSS: " + e.getMessage(), e);
        }
    }

    private static String text(Element parent, String tag) {
        for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element && tag.equals(element.getTagName())) {
                return element.getTextContent().trim();
            }
        }
        return "";
    }

    private static LocalDate date(String pubDate) {
        try {
            return ZonedDateTime.parse(pubDate, DateTimeFormatter.RFC_1123_DATE_TIME)
                    .withZoneSameInstant(ZoneOffset.UTC).toLocalDate();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("invalid pubDate: " + pubDate, e);
        }
    }
}
