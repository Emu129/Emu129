package fr.emu129.bootstrap.world;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

/** Contre un faux Jira local. */
class JiraBugTrackerTest {

    private final List<String> received = new ArrayList<>();
    private HttpServer jira;
    private JiraBugTracker tracker;
    private int status = 200;
    private String answer = "{}";

    @BeforeEach
    void startJira() throws IOException {
        jira = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        jira.createContext("/", exchange -> {
            received.add(exchange.getRequestMethod() + ' ' + exchange.getRequestURI());
            received.add(exchange.getRequestHeaders().getFirst("Authorization"));
            received.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        jira.start();
        tracker = new JiraBugTracker(access("secret"));
    }

    @AfterEach
    void stopJira() {
        jira.stop(0);
    }

    private JiraBugTracker.Access access(String token) {
        return new JiraBugTracker.Access("http://127.0.0.1:" + jira.getAddress().getPort(), "bot@example.org", token, "EMU129");
    }

    @Test
    void withoutATokenItIsNotReady() {
        assertThat(tracker.isReady()).isTrue();
        assertThat(new JiraBugTracker(access("")).isReady()).isFalse();
        assertThat(access("secret").toString()).doesNotContain("secret");
    }

    @Test
    void itFindsTheBugThatIsStillOpen() {
        answer = "{\"issues\":[{\"key\":\"EMU129-7\"}]}";
        assertThat(tracker.findOpen("bot-1f")).contains("EMU129-7");
        assertThat(URLDecoder.decode(received.getFirst(), StandardCharsets.UTF_8)).startsWith("GET /rest/api/3/search/jql?")
                .contains("project = \"EMU129\" AND labels = \"bot-1f\" AND statusCategory != Done");
        assertThat(received.get(1)).isEqualTo("Basic " + Base64.getEncoder().encodeToString(
                "bot@example.org:secret".getBytes(StandardCharsets.UTF_8)));
        answer = "{\"issues\":[]}";
        assertThat(tracker.findOpen("bot-1f")).isEmpty();
    }

    @Test
    void itOpensABugAndCommentsIt() {
        answer = "{\"key\":\"EMU129-8\"}";
        assertThat(tracker.open("bot-1f", "Un « titre »", "ligne 1\nligne 2")).isEqualTo("EMU129-8");
        assertThat(received.getFirst()).isEqualTo("POST /rest/api/2/issue");
        assertThat(received.get(2)).contains("\"key\":\"EMU129\"", "\"name\":\"Bug\"", "\"bots\",\"bot-1f\"", "Un « titre »",
                "ligne 1\\nligne 2");
        received.clear();
        tracker.comment("EMU129-8", "encore");
        assertThat(received).first().isEqualTo("POST /rest/api/2/issue/EMU129-8/comment");
        assertThat(received.get(2)).isEqualTo("{\"body\":\"encore\"}");
    }

    @Test
    void aRefusalSaysWhyWithoutGivingTheTokenAway() {
        status = 401;
        assertThatThrownBy(() -> tracker.findOpen("bot-1f")).isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("Jira answered 401 to /rest/api/3/search/jql").hasMessageNotContaining("secret");
        status = 200;
        answer = "<html>";
        assertThatThrownBy(() -> tracker.findOpen("bot-1f")).isInstanceOf(UncheckedIOException.class);
        answer = "{}";
        assertThatThrownBy(() -> tracker.open("bot-1f", "", "")).isInstanceOf(UncheckedIOException.class);
    }
}
