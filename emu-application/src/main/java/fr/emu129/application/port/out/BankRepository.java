package fr.emu129.application.port.out;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

/**
 * Coffres en banque des comptes, dans la sauvegarde. Les objets du coffre ont leurs propres identifiants,
 * distincts de ceux des sacs.
 */
public interface BankRepository {

    /** Coffre vide pour un compte qui n'y a jamais rien déposé ; les objets au modèle disparu sont ignorés. */
    Bank load(AccountId owner);

    Item add(AccountId owner, ItemDraft draft);

    void updateQuantity(ItemId id, int quantity);

    void delete(ItemId id);

    void updateKamas(AccountId owner, Kamas kamas);
}
