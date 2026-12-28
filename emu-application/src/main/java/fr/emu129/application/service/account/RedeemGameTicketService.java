package fr.emu129.application.service.account;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.RedeemGameTicketUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.GameTicket;
import fr.emu129.application.port.out.GameTicketRedeemer;
import fr.emu129.domain.account.Account;

public final class RedeemGameTicketService implements RedeemGameTicketUseCase {

    private final GameTicketRedeemer tickets;
    private final AccountRepository accounts;

    public RedeemGameTicketService(GameTicketRedeemer tickets, AccountRepository accounts) {
        this.tickets = Objects.requireNonNull(tickets, "tickets");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
    }

    @Override
    public Optional<Account> redeemTicket(GameTicket ticket) {
        return tickets.redeem(ticket)
                .flatMap(accounts::findById)
                .filter(account -> !account.banned());
    }
}
