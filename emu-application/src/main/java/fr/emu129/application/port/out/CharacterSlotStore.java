package fr.emu129.application.port.out;

import fr.emu129.domain.account.AccountId;

/** Les emplacements de personnage que des comptes ont achetés sur ce serveur, en plus de ceux que tout compte a. */
public interface CharacterSlotStore {

    int boughtBy(AccountId accountId);

    void addOne(AccountId accountId);
}
