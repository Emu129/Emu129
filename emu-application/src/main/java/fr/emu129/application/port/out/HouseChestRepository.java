package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.house.AccessCode;
import fr.emu129.domain.house.HouseChest;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

/**
 * Les coffres des maisons, dans la sauvegarde. Comme ceux de la banque, leurs objets ont leurs propres identifiants.
 */
public interface HouseChestRepository {

    Optional<HouseChest> find(MapPosition position);

    List<HouseChest> findByHouse(int houseId);

    /** Un coffre vide et sans code, dans une maison possédée. */
    HouseChest add(int houseId, MapPosition position);

    void updateCode(long chestId, AccessCode code);

    /** Retire les coffres de la maison, avec ce qu'ils contiennent encore. */
    void deleteByHouse(int houseId);

    Bank loadContent(long chestId);

    Item addItem(long chestId, ItemDraft draft);

    void updateItemQuantity(ItemId id, int quantity);

    void deleteItem(ItemId id);

    void updateKamas(long chestId, Kamas kamas);
}
