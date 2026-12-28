package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.OwnedParkRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.mount.OwnedPark;
import fr.emu129.domain.mount.ParkSale;

/** Enclos des guildes, dans la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcOwnedParkRepository implements OwnedParkRepository {

    private static final String COLUMNS = "SELECT map_id, guild_id, sale_price FROM owned_mount_parks ";

    private final JdbcClient jdbc;

    public JdbcOwnedParkRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<OwnedPark> find(int mapId) {
        return jdbc.sql(COLUMNS + "WHERE map_id = ?").param(mapId)
                .query((row, rowNumber) -> ownedPark(row)).optional();
    }

    @Override
    public List<OwnedPark> findByGuild(GuildId guildId) {
        return jdbc.sql(COLUMNS + "WHERE guild_id = ? ORDER BY map_id").param(guildId.value())
                .query((row, rowNumber) -> ownedPark(row)).list();
    }

    @Override
    public void save(OwnedPark park) {
        jdbc.sql("""
                        INSERT INTO owned_mount_parks (map_id, guild_id, sale_price) VALUES (?, ?, ?)
                        ON CONFLICT (map_id) DO UPDATE SET guild_id = excluded.guild_id,
                            sale_price = excluded.sale_price""")
                .params(park.mapId(), park.guildId().value(), park.salePrice())
                .update();
    }

    @Override
    public void deleteByGuild(GuildId guildId) {
        jdbc.sql("DELETE FROM owned_mount_parks WHERE guild_id = ?").param(guildId.value()).update();
    }

    @Override
    public void addSaleNotice(AccountId seller, ParkSale sale) {
        jdbc.sql("INSERT INTO mount_park_sale_notices (account_id, price, guild_name) VALUES (?, ?, ?)")
                .params(seller.value(), sale.price(), sale.buyingGuildName())
                .update();
    }

    @Override
    public List<ParkSale> takeSaleNotices(AccountId seller) {
        List<ParkSale> sales = jdbc.sql(
                        "SELECT price, guild_name FROM mount_park_sale_notices WHERE account_id = ? ORDER BY id")
                .param(seller.value())
                .query((row, rowNumber) -> new ParkSale(row.getLong("price"), row.getString("guild_name")))
                .list();
        if (!sales.isEmpty()) {
            jdbc.sql("DELETE FROM mount_park_sale_notices WHERE account_id = ?").param(seller.value()).update();
        }
        return sales;
    }

    private static OwnedPark ownedPark(ResultSet row) throws SQLException {
        return new OwnedPark(row.getInt("map_id"), new GuildId(row.getLong("guild_id")), row.getLong("sale_price"));
    }
}
