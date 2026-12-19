package fr.emu129.application.port.in.account;

import fr.emu129.domain.account.Account;

public sealed interface CreateAccountResult {

    record Created(Account account) implements CreateAccountResult {
    }

    /** Nom de compte vide, trop long ou avec d'autres caractères que lettres, chiffres, - et _. */
    record InvalidUsername() implements CreateAccountResult {
    }

    record UsernameTaken() implements CreateAccountResult {
    }

    record InvalidPassword() implements CreateAccountResult {
    }

    /** Pseudo de 3 à 20 caractères, commençant par une lettre. */
    record InvalidNickname() implements CreateAccountResult {
    }

    record NicknameTaken() implements CreateAccountResult {
    }

    record InvalidGameMasterLevel() implements CreateAccountResult {
    }
}
