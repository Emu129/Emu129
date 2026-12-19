package fr.emu129.application.port.in.account;

import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/** L'espace joueur du site : voir son compte, changer son mot de passe et sa question secrète. */
public interface ManageOwnAccountUseCase {

    Optional<AccountOverview> overview(AccountId accountId);

    AccountUpdateResult changePassword(AccountId accountId, String currentPassword, String newPassword);

    AccountUpdateResult changeSecretChallenge(AccountId accountId, String currentPassword, String question,
                                              String answer);
}
