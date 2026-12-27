package fr.emu129.application.service.exchange;

import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

/**
 * Un coffre qu'on ouvre dans la fenêtre de la banque : objets et kamas y vont et viennent de la même façon. Deux
 * coffres égaux sont le même coffre : ceux qui l'ont ouvert en voient chaque changement.
 */
interface Vault {

    Bank load();

    Item add(ItemDraft draft);

    void updateQuantity(ItemId id, int quantity);

    void delete(ItemId id);

    void updateKamas(Kamas kamas);
}
