package fr.emu129.application.port.in.account;

import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.AccountId;

public interface IssueGameTicketUseCase {

    GameTicket issueTicket(AccountId accountId);
}
