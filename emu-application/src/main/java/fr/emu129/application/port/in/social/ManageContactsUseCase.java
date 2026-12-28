package fr.emu129.application.port.in.social;

import java.util.List;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.social.ContactKind;

/**
 * Listes d'amis et d'ennemis. Un nom peut désigner un personnage (« %Nom » ou « Nom ») ou un compte
 * (« *Pseudo ») ; à défaut de personnage, un nom seul est aussi cherché parmi les pseudos.
 */
public interface ManageContactsUseCase {

    List<Contact> list(CharacterId characterId, ContactKind kind);

    AddContactResult add(CharacterId characterId, ContactKind kind, String name);

    /** @return faux si personne de ce nom n'est dans la liste */
    boolean remove(CharacterId characterId, ContactKind kind, String name);

    /** Garde ce que le joueur a noté sur ce compte ; rien s'il n'est pas dans la liste. */
    void writeNote(CharacterId characterId, ContactKind kind, String accountNickname, String note);

    /** Ce joueur vient d'entrer en jeu : ceux qui l'ont pour ami l'apprennent, s'ils le veulent. */
    void announceArrival(CharacterId characterId);

    boolean wantsFriendAlerts(AccountId accountId);

    /** Ce joueur veut, ou non, être prévenu quand un ami se connecte. */
    void changeFriendAlerts(CharacterId characterId, boolean wanted);
}
