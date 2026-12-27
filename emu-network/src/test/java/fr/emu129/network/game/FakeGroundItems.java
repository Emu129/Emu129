package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.in.item.DropItemsUseCase;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.GroundItem;

/** Rien au sol tant que le test n'y met rien ; chaque issue est celle que le test choisit. */
class FakeGroundItems implements DropItemsUseCase {

    final List<GroundItem> lying = new ArrayList<>();
    final List<String> dropped = new ArrayList<>();
    InventoryResult dropping = new InventoryResult.Done();
    InventoryResult pickingUp = new InventoryResult.Done();

    @Override
    public InventoryResult drop(CharacterId characterId, long itemId, int quantity) {
        dropped.add(itemId + "x" + quantity);
        return dropping;
    }

    @Override
    public InventoryResult pickUp(CharacterId characterId) {
        return pickingUp;
    }

    @Override
    public List<GroundItem> itemsAround(CharacterId characterId) {
        return lying;
    }
}
