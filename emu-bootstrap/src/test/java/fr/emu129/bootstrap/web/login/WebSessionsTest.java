package fr.emu129.bootstrap.web.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.WebSessionStore;
import fr.emu129.domain.account.AccountId;

class WebSessionsTest {

    private Instant now = Instant.parse("2026-12-19T12:00:00Z");
    private final InMemoryStore store = new InMemoryStore();
    private final Clock clock = new Clock() {
        @Override
        public ZoneOffset getZone() {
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
    };
    private final WebSessions sessions = new WebSessions(store, clock);

    @Test
    void aTokenLeadsToItsAccountUntilClosed() {
        String token = sessions.open(new AccountId(7));

        assertThat(sessions.resolve(token)).contains(new AccountId(7));
        assertThat(sessions.resolve("other")).isEmpty();
        assertThat(sessions.resolve(null)).isEmpty();

        sessions.close(token);
        assertThat(sessions.resolve(token)).isEmpty();
    }

    @Test
    void expiresAfterThirtyDaysWithoutActivityButEachUseExtendsIt() {
        String token = sessions.open(new AccountId(7));

        now = now.plus(Duration.ofDays(20));
        assertThat(sessions.resolve(token)).isPresent();
        now = now.plus(Duration.ofDays(20));
        assertThat(sessions.resolve(token)).isPresent();
        now = now.plus(Duration.ofDays(31));
        assertThat(sessions.resolve(token)).isEmpty();
    }

    @Test
    void survivesARestartAndKeepsOnlyTheHashOfTheToken() {
        String token = sessions.open(new AccountId(7));

        assertThat(new WebSessions(store, clock).resolve(token)).contains(new AccountId(7));
        assertThat(store.sessions).hasSize(1).doesNotContainKey(token);
        assertThat(sessions.resolve(store.sessions.keySet().iterator().next())).isEmpty();
    }

    @Test
    void isExtendedAtMostOnceAnHour() {
        String token = sessions.open(new AccountId(7));

        now = now.plus(Duration.ofMinutes(59));
        sessions.resolve(token);
        assertThat(store.extensions).isZero();
        now = now.plus(Duration.ofMinutes(1));
        sessions.resolve(token);
        sessions.resolve(token);
        assertThat(store.extensions).isEqualTo(1);
    }

    @Test
    void closesEveryOtherSessionOfAnAccount() {
        String kept = sessions.open(new AccountId(7));
        String other = sessions.open(new AccountId(7));
        String stranger = sessions.open(new AccountId(8));

        sessions.closeAll(new AccountId(7), kept);

        assertThat(sessions.resolve(kept)).isPresent();
        assertThat(sessions.resolve(other)).isEmpty();
        assertThat(sessions.resolve(stranger)).isPresent();
    }

    private static final class InMemoryStore implements WebSessionStore {

        private final Map<String, StoredSession> sessions = new HashMap<>();
        private int extensions;

        @Override
        public void add(AccountId accountId, String tokenHash, Instant expiresAt) {
            sessions.put(tokenHash, new StoredSession(accountId, expiresAt));
        }

        @Override
        public Optional<StoredSession> find(String tokenHash, Instant now) {
            return Optional.ofNullable(sessions.get(tokenHash)).filter(session -> session.expiresAt().isAfter(now));
        }

        @Override
        public void extend(String tokenHash, Instant expiresAt) {
            extensions++;
            sessions.computeIfPresent(tokenHash,
                    (hash, session) -> new StoredSession(session.accountId(), expiresAt));
        }

        @Override
        public void remove(String tokenHash) {
            sessions.remove(tokenHash);
        }

        @Override
        public void removeAllExcept(AccountId accountId, String keptTokenHash) {
            sessions.entrySet().removeIf(entry -> entry.getValue().accountId().equals(accountId)
                    && !entry.getKey().equals(keptTokenHash));
        }

        @Override
        public void removeExpired(Instant now) {
            sessions.values().removeIf(session -> !session.expiresAt().isAfter(now));
        }
    }
}
