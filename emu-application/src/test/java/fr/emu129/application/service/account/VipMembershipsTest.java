package fr.emu129.application.service.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.port.out.VipMembershipStore;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.VipMembership;

class VipMembershipsTest {

    private static final Instant NOW = Instant.parse("2026-12-29T14:00:00Z");

    private final Map<AccountId, Instant> expiries = new HashMap<>();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final VipMemberships memberships = new VipMemberships(new VipMembershipStore() {
        @Override
        public Optional<Instant> findExpiry(AccountId accountId) {
            return Optional.ofNullable(expiries.get(accountId));
        }
    }, accounts, Clock.fixed(NOW, ZoneOffset.UTC));

    private AccountId account(String name, int gameMasterLevel) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("x"), name,
                new SecretChallenge("Q ?", "A"), gameMasterLevel)).id();
    }

    @Test
    void aGameMasterIsVipWithoutLimit() {
        AccountId admin = account("admin", 1);
        expiries.put(admin, NOW.minusSeconds(1));

        assertThat(memberships.membershipOf(admin)).isEqualTo(VipMembership.UNLIMITED);
        assertThat(VipMembership.UNLIMITED.isActive()).isTrue();
    }

    @Test
    void aPlayerIsVipUntilTheEndOfTheSubscription() {
        AccountId player = account("player", 0);
        assertThat(memberships.membershipOf(player)).isEqualTo(VipMembership.NONE);

        expiries.put(player, NOW.plus(Duration.ofDays(7)));
        assertThat(memberships.membershipOf(player)).isEqualTo(new VipMembership(Duration.ofDays(7).toMillis()));
        assertThat(memberships.membershipOf(player).isActive()).isTrue();

        expiries.put(player, NOW.plusNanos(10));
        assertThat(memberships.membershipOf(player).remainingMillis()).as("never 0 before the end").isEqualTo(1);

        expiries.put(player, NOW);
        assertThat(memberships.membershipOf(player).isActive()).isFalse();
    }
}
