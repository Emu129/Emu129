package fr.emu129.application.service.account;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import fr.emu129.application.port.in.account.VipMembershipUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.VipMembershipStore;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.VipMembership;

/** Qui est VIP : les maîtres du jeu sans limite de temps, les autres jusqu'à la fin de leur abonnement. */
public final class VipMemberships implements VipMembershipUseCase {

    private final VipMembershipStore store;
    private final AccountRepository accounts;
    private final Clock clock;

    public VipMemberships(VipMembershipStore store, AccountRepository accounts, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public VipMembership membershipOf(AccountId accountId) {
        if (accounts.findById(accountId).filter(Account::isGameMaster).isPresent()) {
            return VipMembership.UNLIMITED;
        }
        Instant now = clock.instant();
        return store.findExpiry(accountId).filter(now::isBefore)
                .map(expiry -> new VipMembership(Math.max(1, Duration.between(now, expiry).toMillis())))
                .orElse(VipMembership.NONE);
    }

    /** Ceux de ces joueurs en jeu qui sont VIP. */
    public List<OnlinePlayer> among(List<OnlinePlayer> players) {
        Set<AccountId> active = store.findActive(clock.instant());
        return players.stream()
                .filter(player -> player.gameMaster() || active.contains(player.character().accountId())).toList();
    }
}
