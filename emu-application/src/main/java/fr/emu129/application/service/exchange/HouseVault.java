package fr.emu129.application.service.exchange;

import fr.emu129.application.port.out.HouseChestRepository;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

/** Le coffre d'une maison. */
record HouseVault(HouseChestRepository chests, long chestId, int houseId) implements Vault {

    @Override
    public Bank load() {
        return chests.loadContent(chestId);
    }

    @Override
    public Item add(ItemDraft draft) {
        return chests.addItem(chestId, draft);
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        chests.updateItemQuantity(id, quantity);
    }

    @Override
    public void delete(ItemId id) {
        chests.deleteItem(id);
    }

    @Override
    public void updateKamas(Kamas kamas) {
        chests.updateKamas(chestId, kamas);
    }
}
