package fr.emu129.application.service.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.VipMembershipStore;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.VipMembership;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class VipMembershipsTest {

    private static final Instant NOW = Instant.parse("2026-12-29T14:00:00Z");

    private final Map<AccountId, Instant> expiries = new HashMap<>();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final VipMemberships memberships = new VipMemberships(new VipMembershipStore() {
        @Override
        public Optional<Instant> findExpiry(AccountId accountId) {
            return Optional.ofNullable(expiries.get(accountId));
        }

        @Override
        public Set<AccountId> findActive(Instant now) {
            return expiries.entrySet().stream().filter(entry -> entry.getValue().isAfter(now))
                    .map(Map.Entry::getKey).collect(Collectors.toSet());
        }
    }, accounts, Clock.fixed(NOW, ZoneOffset.UTC));

    private AccountId account(String name, int gameMasterLevel) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("x"), name,
                new SecretChallenge("Q ?", "A"), gameMasterLevel)).id();
    }

    private OnlinePlayer player(String name, AccountId account, boolean gameMaster) {
        return new OnlinePlayer(characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100))), Orientation.SOUTH_EAST, new RecordingConnection(), gameMaster);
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

    @Test
    void keepsTheVipsAmongPlayers() {
        OnlinePlayer admin = player("Admin", account("admin", 1), true);
        OnlinePlayer subscriber = player("Abonne", account("subscriber", 0), false);
        OnlinePlayer former = player("Ancien", account("former", 0), false);
        OnlinePlayer other = player("Autre", account("other", 0), false);
        expiries.put(subscriber.character().accountId(), NOW.plusSeconds(1));
        expiries.put(former.character().accountId(), NOW.minusSeconds(1));

        assertThat(memberships.among(List.of(admin, subscriber, former, other))).containsExactly(admin, subscriber);
    }
}
