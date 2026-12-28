package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.domain.social.ContactNote;

/** Listes d'amis et d'ennemis, rattachées au compte (comme sur les serveurs officiels). */
public interface ContactRepository {

    /** Les comptes de la liste, dans l'ordre où ils ont été ajoutés. */
    List<AccountId> findContacts(AccountId owner, ContactKind kind);

    boolean isContact(AccountId owner, AccountId contact, ContactKind kind);

    void add(AccountId owner, AccountId contact, ContactKind kind);

    /** La note personnelle du joueur sur ce contact ; {@link ContactNote#NONE} s'il n'est pas dans la liste. */
    ContactNote noteOf(AccountId owner, AccountId contact, ContactKind kind);

    /** @return faux si le compte n'est pas dans la liste */
    boolean changeNote(AccountId owner, AccountId contact, ContactKind kind, ContactNote note);

    /** Ce joueur veut-il être prévenu quand un ami se connecte ? Oui tant qu'il ne l'a pas refusé. */
    boolean wantsFriendAlerts(AccountId owner);

    void changeFriendAlerts(AccountId owner, boolean wanted);

    /** @return faux si le compte n'était pas dans la liste */
    boolean remove(AccountId owner, AccountId contact, ContactKind kind);
}
