package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.house.AccessCode;
import fr.emu129.domain.house.HouseSale;
import fr.emu129.domain.house.OwnedHouse;

/** Propriétaires des maisons, dans la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcOwnedHouseRepository implements OwnedHouseRepository {

    private static final String COLUMNS = "SELECT house_id, account_id, sale_price, code FROM owned_houses ";

    private final JdbcClient jdbc;

    public JdbcOwnedHouseRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<OwnedHouse> find(int houseId) {
        return jdbc.sql(COLUMNS + "WHERE house_id = ?").param(houseId)
                .query((row, rowNumber) -> ownedHouse(row)).optional();
    }

    @Override
    public Optional<OwnedHouse> findByOwner(AccountId owner) {
        return jdbc.sql(COLUMNS + "WHERE account_id = ?").param(owner.value())
                .query((row, rowNumber) -> ownedHouse(row)).optional();
    }

    @Override
    public void save(OwnedHouse house) {
        jdbc.sql("""
                        INSERT INTO owned_houses (house_id, account_id, sale_price, code) VALUES (?, ?, ?, ?)
                        ON CONFLICT (house_id) DO UPDATE SET account_id = excluded.account_id,
                            sale_price = excluded.sale_price, code = excluded.code""")
                .params(house.houseId(), house.owner().value(), house.salePrice(), house.code().symbols())
                .update();
    }

    @Override
    public void addSaleNotice(AccountId seller, HouseSale sale) {
        jdbc.sql("INSERT INTO house_sale_notices (account_id, price, buyer_name) VALUES (?, ?, ?)")
                .params(seller.value(), sale.price(), sale.buyerName())
                .update();
    }

    @Override
    public List<HouseSale> takeSaleNotices(AccountId seller) {
        List<HouseSale> sales = jdbc.sql(
                        "SELECT price, buyer_name FROM house_sale_notices WHERE account_id = ? ORDER BY id")
                .param(seller.value())
                .query((row, rowNumber) -> new HouseSale(row.getLong("price"), row.getString("buyer_name")))
                .list();
        if (!sales.isEmpty()) {
            jdbc.sql("DELETE FROM house_sale_notices WHERE account_id = ?").param(seller.value()).update();
        }
        return sales;
    }

    private static OwnedHouse ownedHouse(ResultSet row) throws SQLException {
        return new OwnedHouse(row.getInt("house_id"), new AccountId(row.getLong("account_id")),
                row.getLong("sale_price"), new AccessCode(row.getString("code")));
    }
}
