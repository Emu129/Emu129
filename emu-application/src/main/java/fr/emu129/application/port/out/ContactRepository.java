package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.social.ContactKind;

/** Listes d'amis et d'ennemis, rattachées au compte (comme sur les serveurs officiels). */
public interface ContactRepository {

    /** Les comptes de la liste, dans l'ordre où ils ont été ajoutés. */
    List<AccountId> findContacts(AccountId owner, ContactKind kind);

    boolean isContact(AccountId owner, AccountId contact, ContactKind kind);

    void add(AccountId owner, AccountId contact, ContactKind kind);

    /** @return faux si le compte n'était pas dans la liste */
    boolean remove(AccountId owner, AccountId contact, ContactKind kind);
}
