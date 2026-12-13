package fr.emu129.application.port.in.account;

import java.util.Optional;

import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.Account;

public interface RedeemGameTicketUseCase {

    Optional<Account> redeemTicket(GameTicket ticket);
}
