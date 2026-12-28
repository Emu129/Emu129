package fr.emu129.application.service.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.AccountConnectionStore;
import fr.emu129.domain.account.AccountConnection;
import fr.emu129.domain.account.AccountId;

class RecordConnectionServiceTest {

    private static final Instant FIRST = Instant.parse("2026-12-28T12:31:00Z");
    private static final Instant SECOND = Instant.parse("2026-12-28T20:00:00Z");
    private static final AccountId ACCOUNT = new AccountId(1);

    private final Map<AccountId, AccountConnection> saved = new HashMap<>();
    private final AccountConnectionStore store = new AccountConnectionStore() {
        @Override
        public Optional<AccountConnection> findLast(AccountId accountId) {
            return Optional.ofNullable(saved.get(accountId));
        }

        @Override
        public void saveLast(AccountId accountId, AccountConnection connection) {
            saved.put(accountId, connection);
        }
    };

    private Optional<AccountConnection> connect(AccountId account, Instant when, String address) {
        return new RecordConnectionService(store, Clock.fixed(when, ZoneOffset.UTC)).recordConnection(account, address);
    }

    @Test
    void eachConnectionShowsTheOneBeforeOfTheSameAccount() {
        assertThat(connect(ACCOUNT, FIRST, "***.***.***.1")).isEmpty();
        assertThat(connect(new AccountId(2), SECOND, "***.***.***.9")).isEmpty();
        assertThat(connect(ACCOUNT, SECOND, "***.***.***.2")).contains(new AccountConnection(FIRST, "***.***.***.1"));
        assertThat(saved).containsEntry(ACCOUNT, new AccountConnection(SECOND, "***.***.***.2"));
    }
}
