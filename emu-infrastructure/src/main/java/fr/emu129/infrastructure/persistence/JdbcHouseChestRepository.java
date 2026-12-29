package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.HouseChestRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.house.AccessCode;
import fr.emu129.domain.house.HouseChest;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.world.MapPosition;

/** Coffres des maisons, dans la sauvegarde. */
public final class JdbcHouseChestRepository implements HouseChestRepository {

    private static final String COLUMNS = "SELECT id, house_id, map_id, cell_id, code FROM house_chests ";

    private final JdbcClient jdbc;
    private final StoredItems items;

    public JdbcHouseChestRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.items = new StoredItems(jdbc, templates, "house_chest_items", "house_chest_item_effects", "chest_id");
    }

    @Override
    public Optional<HouseChest> find(MapPosition position) {
        return jdbc.sql(COLUMNS + "WHERE map_id = ? AND cell_id = ?").params(position.mapId(), position.cellId())
                .query((row, rowNumber) -> chest(row)).optional();
    }

    @Override
    public List<HouseChest> findByHouse(int houseId) {
        return jdbc.sql(COLUMNS + "WHERE house_id = ? ORDER BY id").param(houseId)
                .query((row, rowNumber) -> chest(row)).list();
    }

    @Override
    public HouseChest add(int houseId, MapPosition position) {
        long id = jdbc.sql("INSERT INTO house_chests (house_id, map_id, cell_id) VALUES (?, ?, ?) RETURNING id")
                .params(houseId, position.mapId(), position.cellId())
                .query(Long.class)
                .single();
        return new HouseChest(id, houseId, position, AccessCode.NONE);
    }

    @Override
    public void updateCode(long chestId, AccessCode code) {
        jdbc.sql("UPDATE house_chests SET code = ? WHERE id = ?").params(code.symbols(), chestId).update();
    }

    /** Les objets et leurs effets partent avec leur coffre. */
    @Override
    public void deleteByHouse(int houseId) {
        jdbc.sql("DELETE FROM house_chests WHERE house_id = ?").param(houseId).update();
    }

    @Override
    public Bank loadContent(long chestId) {
        long kamas = jdbc.sql("SELECT kamas FROM house_chests WHERE id = ?").param(chestId)
                .query(Long.class).optional().orElse(0L);
        return new Bank(items.load(chestId), new Kamas(kamas));
    }

    @Override
    public Item addItem(long chestId, ItemDraft draft) {
        return items.add(chestId, draft);
    }

    @Override
    public void updateItemQuantity(ItemId id, int quantity) {
        items.updateQuantity(id, quantity);
    }

    @Override
    public void deleteItem(ItemId id) {
        items.delete(id);
    }

    @Override
    public void updateKamas(long chestId, Kamas kamas) {
        jdbc.sql("UPDATE house_chests SET kamas = ? WHERE id = ?").params(kamas.amount(), chestId).update();
    }

    private static HouseChest chest(ResultSet row) throws SQLException {
        return new HouseChest(row.getLong("id"), row.getInt("house_id"),
                new MapPosition(row.getInt("map_id"), row.getInt("cell_id")), new AccessCode(row.getString("code")));
    }
}
