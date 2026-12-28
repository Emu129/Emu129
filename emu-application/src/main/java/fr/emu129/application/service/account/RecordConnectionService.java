package fr.emu129.application.service.account;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.RecordConnectionUseCase;
import fr.emu129.application.port.out.AccountConnectionStore;
import fr.emu129.domain.account.AccountConnection;
import fr.emu129.domain.account.AccountId;

public final class RecordConnectionService implements RecordConnectionUseCase {

    private final AccountConnectionStore connections;
    private final Clock clock;

    public RecordConnectionService(AccountConnectionStore connections, Clock clock) {
        this.connections = Objects.requireNonNull(connections, "connections");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<AccountConnection> recordConnection(AccountId accountId, String maskedAddress) {
        Optional<AccountConnection> previous = connections.findLast(accountId);
        connections.saveLast(accountId, new AccountConnection(clock.instant(), maskedAddress));
        return previous;
    }
}
