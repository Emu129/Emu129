package fr.emu129.bootstrap.world;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.BugTracker;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Les bugs dans Jira Cloud, au nom du compte dont on a donné le jeton. Sans jeton, rien n'est envoyé. */
public final class JiraBugTracker implements BugTracker {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final int OK = 200;
    private static final int REDIRECTION = 300;

    /**
     * @param url     adresse du site, sans / final : https://exemple.atlassian.net
     * @param email   compte qui ouvre les tickets
     * @param token   jeton d'API de ce compte
     * @param project clé du projet
     */
    public record Access(String url, String email, String token, String project) {
        public Access {
            Objects.requireNonNull(url, "url");
            Objects.requireNonNull(email, "email");
            Objects.requireNonNull(token, "token");
            Objects.requireNonNull(project, "project");
        }

        boolean isComplete() {
            return !url.isBlank() && !email.isBlank() && !token.isBlank() && !project.isBlank();
        }

        @Override
        public String toString() {
            return "Access[url=" + url + ", project=" + project + ", token=***]";
        }
    }

    private final Access access;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final JsonMapper json = JsonMapper.builder().build();

    public JiraBugTracker(Access access) {
        this.access = Objects.requireNonNull(access, "access");
    }

    @Override
    public boolean isReady() {
        return access.isComplete();
    }

    @Override
    public Optional<String> findOpen(String label) {
        String jql = "project = \"" + access.project() + "\" AND labels = \"" + label + "\" AND statusCategory != Done"
                + " ORDER BY created ASC";
        JsonNode found = send("/rest/api/3/search/jql?maxResults=1&fields=summary&jql="
                + URLEncoder.encode(jql, StandardCharsets.UTF_8), Optional.empty());
        return Optional.ofNullable(found.path("issues").path(0).path("key").asString(null));
    }

    @Override
    public String open(String label, String title, String description) {
        JsonNode created = send("/rest/api/2/issue", Optional.of(Map.of("fields", Map.of(
                "project", Map.of("key", access.project()),
                "issuetype", Map.of("name", "Bug"),
                "labels", List.of("bots", label),
                "summary", title,
                "description", description))));
        String key = created.path("key").asString("");
        if (key.isEmpty()) {
            throw new UncheckedIOException(new IOException("Jira created an issue without a key"));
        }
        return key;
    }

    @Override
    public void comment(String key, String text) {
        send("/rest/api/2/issue/" + URLEncoder.encode(key, StandardCharsets.UTF_8) + "/comment",
                Optional.of(Map.of("body", text)));
    }

    private JsonNode send(String path, Optional<Map<String, Object>> body) {
        String credentials = Base64.getEncoder().encodeToString(
                (access.email() + ':' + access.token()).getBytes(StandardCharsets.UTF_8));
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(access.url() + path)).timeout(TIMEOUT)
                .header("Authorization", "Basic " + credentials).header("Accept", "application/json");
        body.ifPresent(content -> request.header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(content))));
        try {
            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < OK || response.statusCode() >= REDIRECTION) {
                throw new IOException("Jira answered " + response.statusCode() + " to " + path.replaceFirst("\\?.*", ""));
            }
            return json.readTree(response.body());
        } catch (JacksonException unreadable) {
            throw new UncheckedIOException(new IOException("Unreadable answer from Jira", unreadable));
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new UncheckedIOException(new IOException("Interrupted while talking to Jira", interrupted));
        }
    }
}
