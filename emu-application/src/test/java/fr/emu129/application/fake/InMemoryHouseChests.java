package fr.emu129.application.fake;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import fr.emu129.application.port.out.HouseChestRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.house.AccessCode;
import fr.emu129.domain.house.HouseChest;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

public final class InMemoryHouseChests implements HouseChestRepository {

    private final Map<Long, HouseChest> chests = new TreeMap<>();
    /** Le contenu de chaque coffre, rangé comme celui d'un compte qui aurait son numéro. */
    private final InMemoryBankRepository contents = new InMemoryBankRepository();
    private long nextId = 1;

    @Override
    public Optional<HouseChest> find(MapPosition position) {
        return chests.values().stream().filter(chest -> chest.position().equals(position)).findFirst();
    }

    @Override
    public List<HouseChest> findByHouse(int houseId) {
        return chests.values().stream().filter(chest -> chest.houseId() == houseId).toList();
    }

    @Override
    public HouseChest add(int houseId, MapPosition position) {
        HouseChest chest = new HouseChest(nextId++, houseId, position, AccessCode.NONE);
        chests.put(chest.id(), chest);
        return chest;
    }

    @Override
    public void updateCode(long chestId, AccessCode code) {
        chests.computeIfPresent(chestId,
                (id, chest) -> new HouseChest(id, chest.houseId(), chest.position(), code));
    }

    @Override
    public void deleteByHouse(int houseId) {
        chests.values().removeIf(chest -> chest.houseId() == houseId);
    }

    @Override
    public Bank loadContent(long chestId) {
        return contents.load(new AccountId(chestId));
    }

    @Override
    public Item addItem(long chestId, ItemDraft draft) {
        return contents.add(new AccountId(chestId), draft);
    }

    @Override
    public void updateItemQuantity(ItemId id, int quantity) {
        contents.updateQuantity(id, quantity);
    }

    @Override
    public void deleteItem(ItemId id) {
        contents.delete(id);
    }

    @Override
    public void updateKamas(long chestId, Kamas kamas) {
        contents.updateKamas(new AccountId(chestId), kamas);
    }
}
