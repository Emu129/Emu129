package fr.emu129.application.service.account;

import java.util.Objects;

import fr.emu129.application.port.in.account.IssueGameTicketUseCase;
import fr.emu129.application.port.out.GameTicket;
import fr.emu129.application.port.out.GameTicketStore;
import fr.emu129.domain.account.AccountId;

public final class IssueGameTicketService implements IssueGameTicketUseCase {

    private final GameTicketStore tickets;

    public IssueGameTicketService(GameTicketStore tickets) {
        this.tickets = Objects.requireNonNull(tickets, "tickets");
    }

    @Override
    public GameTicket issueTicket(AccountId accountId) {
        return tickets.issue(accountId);
    }
}
