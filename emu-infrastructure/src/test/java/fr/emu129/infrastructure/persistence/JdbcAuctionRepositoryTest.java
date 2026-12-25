package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.OptionalLong;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;

/** Hôtels de vente de la base monde et lots en vente dans la sauvegarde, sur de vraies bases SQLite. */
class JdbcAuctionRepositoryTest {

    private static final int BONTA_BAKERS = 2221;
    private static final int BREAD = 468;
    private static final int HAT = 2411;
    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");

    @TempDir
    static Path worldDirectory;

    @TempDir
    Path saveDirectory;

    private static JdbcTemplate world;
    private static JdbcItemTemplateRepository templates;
    private static ItemTemplate bread;
    private static ItemTemplate hat;
    private JdbcAuctionRepository auctions;
    private AccountId seller;
    private AccountId other;

    private static DataSource sqlite(Path file) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file);
        return dataSource;
    }

    @BeforeAll
    static void migrateWorld() {
        DataSource dataSource = sqlite(worldDirectory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        world = new JdbcTemplate(dataSource);
        templates = new JdbcItemTemplateRepository(world);
        bread = templates.findById(BREAD).orElseThrow();
        hat = templates.findById(HAT).orElseThrow();
    }

    @BeforeEach
    void migrateSave() {
        DataSource dataSource = sqlite(saveDirectory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        JdbcClient jdbc = JdbcClient.create(dataSource);
        auctions = new JdbcAuctionRepository(jdbc, templates);
        JdbcAccountRepository accounts = new JdbcAccountRepository(jdbc);
        seller = account(accounts, "vendeur").id();
        other = account(accounts, "autre").id();
    }

    private static Account account(JdbcAccountRepository accounts, String name) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("hash"), name,
                new SecretChallenge("Qui ?", "moi"), 0));
    }

    private AuctionListing add(AccountId owner, ItemTemplate template, LotSize lot, long price,
                               ItemEffect... effects) {
        return auctions.add(new AuctionListing(0, BONTA_BAKERS, owner, template, List.of(effects), lot, price,
                NOW.plus(Duration.ofHours(price))));
    }

    @Test
    void everyHouseIsKeptByAClerkOfItsMap() {
        JdbcAuctionHouseRepository houses = new JdbcAuctionHouseRepository(world);
        AuctionHouse bakers = houses.findOnMap(BONTA_BAKERS).orElseThrow();
        assertThat(bakers.itemTypes()).containsExactlyInAnyOrder(33, 42);
        assertThat(bakers.taxPercent()).isEqualTo(1);
        assertThat(bakers.maxItemLevel()).isEqualTo(1000);
        assertThat(bakers.maxListings()).isEqualTo(20);
        assertThat(bakers.listingTime()).isEqualTo(Duration.ofHours(320));
        assertThat(houses.findOnMap(7411)).isEmpty();
        assertThat(world.queryForObject("SELECT COUNT(*) FROM auction_houses", Integer.class)).isEqualTo(56);
        assertThat(world.queryForList("""
                SELECT map_id FROM auction_houses h WHERE NOT EXISTS (SELECT 1 FROM npc_placements p
                WHERE p.map_id = h.map_id AND p.template_id = h.npc_template_id)""", Integer.class)).isEmpty();
    }

    @Test
    void storesAndFindsListings() {
        AuctionListing dear = add(seller, bread, LotSize.TEN, 90);
        AuctionListing cheap = add(other, bread, LotSize.HUNDRED, 20);
        AuctionListing roll = add(seller, hat, LotSize.ONE, 50, ItemEffect.fixed(125, 7), new ItemEffect(100, 1, 5));

        assertThat(auctions.findById(roll.id())).contains(roll);
        assertThat(auctions.findByTemplate(BONTA_BAKERS, BREAD)).containsExactly(cheap, dear);
        assertThat(auctions.findByTemplate(1, BREAD)).isEmpty();
        assertThat(auctions.findBySeller(BONTA_BAKERS, seller)).containsExactly(dear, roll);
        assertThat(auctions.findTemplatesOnSale(BONTA_BAKERS)).containsExactly(bread, hat);
        assertThat(auctions.findExpired(NOW.plus(Duration.ofHours(50)))).containsExactly(cheap, roll);

        auctions.delete(roll.id());
        assertThat(auctions.findById(roll.id())).isEmpty();
        assertThat(auctions.findTemplatesOnSale(BONTA_BAKERS)).containsExactly(bread);
    }

    @Test
    void averagesTheRecentSalesByUnit() {
        assertThat(auctions.averageUnitPrice(BONTA_BAKERS, BREAD, NOW)).isEmpty();
        auctions.recordSale(add(seller, bread, LotSize.ONE, 200), NOW);
        auctions.recordSale(add(seller, bread, LotSize.TEN, 1_000), NOW);
        auctions.recordSale(add(seller, bread, LotSize.ONE, 900_000), NOW.minusSeconds(1));

        assertThat(auctions.averageUnitPrice(BONTA_BAKERS, BREAD, NOW)).isEqualTo(OptionalLong.of(109));
        assertThat(auctions.averageUnitPrice(BONTA_BAKERS, HAT, NOW)).isEmpty();
    }

    @Test
    void givesEachNoticeOnce() {
        AuctionNotice sold = new AuctionNotice(AuctionNotice.Kind.SOLD, BREAD, 10, 500);
        AuctionNotice expired = new AuctionNotice(AuctionNotice.Kind.EXPIRED, HAT, 1, 0);
        auctions.addNotice(seller, sold);
        auctions.addNotice(seller, expired);

        assertThat(auctions.takeNotices(other)).isEmpty();
        assertThat(auctions.takeNotices(seller)).containsExactly(sold, expired);
        assertThat(auctions.takeNotices(seller)).isEmpty();
    }
}
