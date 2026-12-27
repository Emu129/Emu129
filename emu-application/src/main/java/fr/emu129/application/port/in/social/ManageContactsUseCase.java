package fr.emu129.application.port.in.social;

import java.util.List;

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
}
