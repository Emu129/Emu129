package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.TaxCollectorRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.world.MapPosition;

/** Percepteurs, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcTaxCollectorRepository implements TaxCollectorRepository {

    private final JdbcClient jdbc;
    private final StoredItems items;

    public JdbcTaxCollectorRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.items = new StoredItems(jdbc, templates, "tax_collector_items", "tax_collector_item_effects",
                "tax_collector_id");
    }

    @Override
    public Optional<TaxCollector> find(TaxCollectorId id) {
        return jdbc.sql("SELECT * FROM tax_collectors WHERE id = ?").param(id.value())
                .query((row, rowNumber) -> toTaxCollector(row)).optional();
    }

    @Override
    public Optional<TaxCollector> onMap(int mapId) {
        return jdbc.sql("SELECT * FROM tax_collectors WHERE map_id = ?").param(mapId)
                .query((row, rowNumber) -> toTaxCollector(row)).optional();
    }

    @Override
    public List<TaxCollector> ofGuild(GuildId guildId) {
        return jdbc.sql("SELECT * FROM tax_collectors WHERE guild_id = ? ORDER BY id").param(guildId.value())
                .query((row, rowNumber) -> toTaxCollector(row)).list();
    }

    private static TaxCollector toTaxCollector(ResultSet row) throws SQLException {
        return new TaxCollector(new TaxCollectorId(row.getLong("id")), new GuildId(row.getLong("guild_id")),
                new TaxCollectorName(row.getInt("first_name"), row.getInt("last_name")),
                new CharacterId(row.getLong("owner_id")), row.getString("owner_name"),
                new MapPosition(row.getInt("map_id"), row.getInt("cell_id")),
                Instant.ofEpochMilli(row.getLong("hired_at")), row.getLong("experience"), row.getLong("kamas"));
    }

    @Override
    public TaxCollector add(GuildId guildId, TaxCollectorName name, PlayerCharacter owner, MapPosition position,
                            Instant hiredAt) {
        jdbc.sql("""
                        INSERT INTO tax_collectors (guild_id, first_name, last_name, owner_id, owner_name, map_id,
                                                    cell_id, hired_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?)""")
                .params(guildId.value(), name.first(), name.last(), owner.id().value(), owner.name().value(),
                        position.mapId(), position.cellId(), hiredAt.toEpochMilli())
                .update();
        return onMap(position.mapId()).orElseThrow();
    }

    @Override
    public void remove(TaxCollectorId id) {
        jdbc.sql("DELETE FROM tax_collectors WHERE id = ?").param(id.value()).update();
    }

    @Override
    public void updateGains(TaxCollectorId id, long experience, long kamas) {
        jdbc.sql("UPDATE tax_collectors SET experience = ?, kamas = ? WHERE id = ?")
                .params(experience, kamas, id.value()).update();
    }

    @Override
    public Inventory itemsOf(TaxCollectorId id) {
        return items.load(id.value());
    }

    @Override
    public Item addItem(TaxCollectorId id, ItemDraft draft) {
        return items.add(id.value(), draft);
    }

    @Override
    public void updateItemQuantity(ItemId id, int quantity) {
        items.updateQuantity(id, quantity);
    }

    @Override
    public void removeItem(ItemId id) {
        items.delete(id);
    }

    @Override
    public Optional<Instant> restEndOn(int mapId) {
        return jdbc.sql("SELECT ends_at FROM tax_collector_rests WHERE map_id = ?").param(mapId)
                .query(Long.class).optional().map(Instant::ofEpochMilli);
    }

    @Override
    public void restOn(int mapId, Instant until) {
        jdbc.sql("""
                        INSERT INTO tax_collector_rests (map_id, ends_at) VALUES (?, ?)
                        ON CONFLICT (map_id) DO UPDATE SET ends_at = excluded.ends_at""")
                .params(mapId, until.toEpochMilli()).update();
    }
}
