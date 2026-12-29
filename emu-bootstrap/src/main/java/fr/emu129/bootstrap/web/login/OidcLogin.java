package fr.emu129.bootstrap.web.login;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.bootstrap.config.EmuProperties;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Connexion au site par un fournisseur OpenID Connect (Authelia) : flux « code d'autorisation » avec PKCE, state et
 * nonce. Le serveur échange le code directement auprès du fournisseur, en https : le jeton d'identité reçu ainsi n'a
 * pas besoin d'une vérification de signature (OpenID Connect Core, 3.1.3.7), on contrôle son émetteur, son audience,
 * son expiration et son nonce. Le nom du compte vient ensuite de userinfo.
 */
final class OidcLogin {

    /** Durée laissée au joueur pour s'identifier chez le fournisseur. */
    static final Duration PENDING_TIME_TO_LIVE = Duration.ofMinutes(10);

    private static final Logger LOGGER = LoggerFactory.getLogger(OidcLogin.class);
    private static final int RANDOM_BYTES = 32;
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(10);

    private final EmuProperties.Oidc settings;
    private final HttpClient http;
    private final JsonMapper json;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Pending> pending = new ConcurrentHashMap<>();
    private volatile Discovery discovery;

    OidcLogin(EmuProperties.Oidc settings, HttpClient http, JsonMapper json, Clock clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.http = Objects.requireNonNull(http, "http");
        this.json = Objects.requireNonNull(json, "json");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (settings.enabled()) {
            requireSetting(settings.issuer(), "issuer");
            requireSetting(settings.clientId(), "client-id");
            requireSetting(settings.clientSecret(), "client-secret");
            requireSetting(settings.redirectUri(), "redirect-uri");
            if (!(" " + settings.scopes() + " ").contains(" openid ")) {
                throw new IllegalStateException("emu.web.oidc.scopes must contain openid");
            }
        }
    }

    private static void requireSetting(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("emu.web.oidc." + name + " is required when emu.web.oidc.enabled is true");
        }
    }

    boolean enabled() {
        return settings.enabled();
    }

    String buttonLabel() {
        return settings.buttonLabel();
    }

    boolean createAccounts() {
        return settings.createAccounts();
    }

    /** Le début d'une connexion : l'adresse du fournisseur où envoyer le joueur, et le state à lier à son navigateur. */
    record Start(URI authorizationUri, String state) {
    }

    /**
     * @param silent demande au fournisseur de répondre sans rien afficher (prompt=none) : un joueur qui n'y est pas
     *               connecté revient aussitôt avec une erreur
     */
    Start start(String next, boolean silent) throws OidcException {
        purgeExpired();
        Discovery provider = discovery();
        String state = randomToken();
        String nonce = randomToken();
        String verifier = randomToken();
        pending.put(state, new Pending(verifier, nonce, next, clock.instant()));
        Map<String, String> query = new LinkedHashMap<>();
        query.put("response_type", "code");
        query.put("client_id", settings.clientId());
        query.put("redirect_uri", settings.redirectUri());
        query.put("scope", settings.scopes());
        query.put("state", state);
        query.put("nonce", nonce);
        query.put("code_challenge", challenge(verifier));
        query.put("code_challenge_method", "S256");
        if (silent) {
            query.put("prompt", "none");
        }
        String separator = provider.authorizationEndpoint().contains("?") ? "&" : "?";
        return new Start(URI.create(provider.authorizationEndpoint() + separator + form(query)), state);
    }

    /** Ce que le fournisseur dit du joueur, une fois le code échangé. */
    record Identity(String username, Collection<String> groups) {
    }

    /** Le retour du fournisseur : le state est consommé, un second retour avec lui est refusé. */
    record Completion(Identity identity, String next) {
    }

    Completion complete(String state, String code) throws OidcException {
        Pending started = state == null ? null : pending.remove(state);
        if (started == null || started.isExpiredAt(clock.instant())) {
            throw new OidcException("invalid_state");
        }
        if (code == null || code.isBlank()) {
            throw new OidcException("access_denied");
        }
        Discovery provider = discovery();
        Map<String, String> body = new LinkedHashMap<>();
        body.put("grant_type", "authorization_code");
        body.put("code", code);
        body.put("redirect_uri", settings.redirectUri());
        body.put("code_verifier", started.verifier());
        String basic = Base64.getEncoder().encodeToString(
                (encode(settings.clientId()) + ":" + encode(settings.clientSecret())).getBytes(StandardCharsets.UTF_8));
        JsonNode tokens = send(HttpRequest.newBuilder(URI.create(provider.tokenEndpoint()))
                .timeout(HTTP_TIMEOUT)
                .header("Authorization", "Basic " + basic)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(form(body))).build(), "token");
        String idToken = tokens.path("id_token").asString("");
        String accessToken = tokens.path("access_token").asString("");
        if (idToken.isEmpty() || accessToken.isEmpty()) {
            throw new OidcException("provider_error");
        }
        JsonNode claims = checkIdToken(idToken, provider, started.nonce());
        JsonNode userInfo = provider.userinfoEndpoint() == null ? claims
                : send(HttpRequest.newBuilder(URI.create(provider.userinfoEndpoint()))
                        .timeout(HTTP_TIMEOUT)
                        .header("Authorization", "Bearer " + accessToken)
                        .header("Accept", "application/json")
                        .GET().build(), "userinfo");
        if (!userInfo.path("sub").asString("").equals(claims.path("sub").asString(""))) {
            throw new OidcException("provider_error");
        }
        String username = userInfo.path(settings.usernameClaim()).asString(
                claims.path(settings.usernameClaim()).asString(""));
        JsonNode groupsNode = userInfo.has("groups") ? userInfo.path("groups") : claims.path("groups");
        Collection<String> groups = groupsNode.isArray()
                ? groupsNode.valueStream().map(node -> node.asString("")).collect(Collectors.toSet())
                : Set.of();
        if (!settings.allowedGroup().isBlank() && !groups.contains(settings.allowedGroup())) {
            throw new OidcException("not_in_group");
        }
        if (username.isBlank()) {
            throw new OidcException("no_username");
        }
        return new Completion(new Identity(username, groups), started.next());
    }

    private JsonNode checkIdToken(String idToken, Discovery provider, String nonce) throws OidcException {
        String[] parts = idToken.split("\\.");
        if (parts.length < 2) {
            throw new OidcException("provider_error");
        }
        JsonNode claims;
        try {
            claims = json.readTree(Base64.getUrlDecoder().decode(parts[1]));
        } catch (RuntimeException e) {
            throw new OidcException("provider_error");
        }
        JsonNode audience = claims.path("aud");
        boolean forUs = audience.isArray()
                ? audience.valueStream().anyMatch(node -> settings.clientId().equals(node.asString("")))
                : settings.clientId().equals(audience.asString(""));
        boolean expired = claims.path("exp").asLong(0) < clock.instant().getEpochSecond();
        if (!provider.issuer().equals(claims.path("iss").asString("")) || !forUs || expired
                || !nonce.equals(claims.path("nonce").asString(""))) {
            LOGGER.warn("OpenID Connect: ID token rejected (issuer, audience, expiry or nonce)");
            throw new OidcException("provider_error");
        }
        return claims;
    }

    private Discovery discovery() throws OidcException {
        Discovery known = discovery;
        if (known != null) {
            return known;
        }
        String issuer = settings.issuer().replaceAll("/+$", "");
        JsonNode document = send(HttpRequest.newBuilder(URI.create(issuer + "/.well-known/openid-configuration"))
                .timeout(HTTP_TIMEOUT).header("Accept", "application/json").GET().build(), "discovery");
        String authorization = document.path("authorization_endpoint").asString("");
        String token = document.path("token_endpoint").asString("");
        String userinfo = document.path("userinfo_endpoint").asString("");
        String declaredIssuer = document.path("issuer").asString(issuer);
        if (authorization.isEmpty() || token.isEmpty()) {
            LOGGER.warn("OpenID Connect: discovery of {} has no authorization or token endpoint", issuer);
            throw new OidcException("provider_unavailable");
        }
        known = new Discovery(declaredIssuer, authorization, token, userinfo.isEmpty() ? null : userinfo);
        discovery = known;
        return known;
    }

    private JsonNode send(HttpRequest request, String step) throws OidcException {
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                LOGGER.warn("OpenID Connect: {} answered HTTP {}", step, response.statusCode());
                throw new OidcException("discovery".equals(step) ? "provider_unavailable" : "provider_error");
            }
            return json.readTree(response.body());
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("OpenID Connect: {} failed: {}", step, e.toString());
            throw new OidcException("provider_unavailable");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OidcException("provider_unavailable");
        }
    }

    private void purgeExpired() {
        Instant now = clock.instant();
        pending.values().removeIf(started -> started.isExpiredAt(now));
    }

    private String randomToken() {
        byte[] bytes = new byte[RANDOM_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String challenge(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String form(Map<String, String> values) {
        return values.entrySet().stream().map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private record Discovery(String issuer, String authorizationEndpoint, String tokenEndpoint,
                             String userinfoEndpoint) {
    }

    private record Pending(String verifier, String nonce, String next, Instant startedAt) {

        boolean isExpiredAt(Instant now) {
            return startedAt.plus(PENDING_TIME_TO_LIVE).isBefore(now);
        }
    }

    /** Un échec de connexion, avec un code court que la page Mon compte traduit. */
    static final class OidcException extends Exception {

        private static final long serialVersionUID = 1L;

        private final String code;

        OidcException(String code) {
            super(code);
            this.code = code;
        }

        String code() {
            return code;
        }
    }
}
