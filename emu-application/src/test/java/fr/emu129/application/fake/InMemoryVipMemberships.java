package fr.emu129.application.fake;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.VipMembershipStore;
import fr.emu129.domain.account.AccountId;

public final class InMemoryVipMemberships implements VipMembershipStore {

    private final Map<AccountId, Instant> expiries = new HashMap<>();

    public void expireAt(AccountId accountId, Instant expiry) {
        expiries.put(accountId, expiry);
    }

    @Override
    public Optional<Instant> findExpiry(AccountId accountId) {
        return Optional.ofNullable(expiries.get(accountId));
    }

    @Override
    public Instant extend(AccountId accountId, Instant now, Duration duration) {
        return expiries.merge(accountId, now.plus(duration),
                (current, fresh) -> current.isAfter(now) ? current.plus(duration) : fresh);
    }
}
