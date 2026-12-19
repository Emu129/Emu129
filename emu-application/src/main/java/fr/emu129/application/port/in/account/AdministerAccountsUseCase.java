package fr.emu129.application.port.in.account;

import java.util.List;

import fr.emu129.domain.account.AccountId;

/** L'espace d'administration du site, réservé aux maîtres du jeu. */
public interface AdministerAccountsUseCase {

    List<AccountSummary> list();

    CreateAccountResult create(NewAccountCommand command);

    AccountUpdateResult resetPassword(AccountId target, String newPassword);

    /** Bannir déconnecte le compte s'il est en jeu. {@code actor} est le maître du jeu qui agit. */
    AccountUpdateResult setBanned(AccountId actor, AccountId target, boolean banned);

    AccountUpdateResult setGameMasterLevel(AccountId actor, AccountId target, int gameMasterLevel);
}
