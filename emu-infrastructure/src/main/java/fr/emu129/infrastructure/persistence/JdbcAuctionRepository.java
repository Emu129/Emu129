package fr.emu129.infrastructure.persistence;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Lots des hôtels de vente, dans la sauvegarde ; les modèles des objets viennent de la base monde. SQL standard
 * uniquement : identique sur SQLite et PostgreSQL.
 */
public final class JdbcAuctionRepository implements AuctionRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcAuctionRepository.class);

    private final JdbcClient jdbc;
    private final ItemTemplateRepository templates;

    public JdbcAuctionRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.templates = Objects.requireNonNull(templates, "templates");
    }

    @Override
    public List<AuctionListing> findByTemplate(int houseMapId, int templateId) {
        return find("house_map_id = ? AND template_id = ?", "price, id", houseMapId, templateId);
    }

    @Override
    public List<AuctionListing> findBySeller(int houseMapId, AccountId seller) {
        return find("house_map_id = ? AND account_id = ?", "id", houseMapId, seller.value());
    }

    @Override
    public List<AuctionListing> findBySeller(AccountId seller) {
        return find("account_id = ?", "id", seller.value());
    }

    @Override
    public Optional<AuctionListing> findById(long listingId) {
        return find("id = ?", "id", listingId).stream().findFirst();
    }

    @Override
    public List<AuctionListing> findExpired(Instant now) {
        return find("expires_at <= ?", "id", now.toEpochMilli());
    }

    /** La condition et l'ordre sont écrits dans cette classe, jamais fournis par un joueur. */
    private List<AuctionListing> find(String condition, String order, Object... parameters) {
        List<StoredListing> stored = jdbc.sql("""
                        SELECT id, house_map_id, account_id, template_id, quantity, price, expires_at
                        FROM auction_listings WHERE\s""" + condition + " ORDER BY " + order)
                .params(parameters)
                .query((row, rowNumber) -> new StoredListing(row.getLong("id"), row.getInt("house_map_id"),
                        row.getLong("account_id"), row.getInt("template_id"), row.getInt("quantity"),
                        row.getLong("price"), row.getLong("expires_at")))
                .list();
        if (stored.isEmpty()) {
            return List.of();
        }
        Map<Long, List<ItemEffect>> effects = new HashMap<>();
        jdbc.sql("""
                        SELECT listing_id, effect_id, min_value, max_value, text_value
                        FROM auction_listing_effects
                        WHERE listing_id IN (SELECT id FROM auction_listings WHERE\s""" + condition + ")"
                        + " ORDER BY listing_id, position")
                .params(parameters)
                .query((RowCallbackHandler) row -> effects.computeIfAbsent(row.getLong("listing_id"),
                                id -> new ArrayList<>())
                        .add(EffectRows.read(row)));
        Map<Integer, ItemTemplate> known = templates.findByIds(
                stored.stream().map(StoredListing::templateId).distinct().toList());
        List<AuctionListing> listings = new ArrayList<>(stored.size());
        for (StoredListing listing : stored) {
            ItemTemplate template = known.get(listing.templateId());
            if (template == null) {
                LOGGER.warn("Auction listing {} ignored: template {} is not in the world database", listing.id(),
                        listing.templateId());
            } else {
                listings.add(new AuctionListing(listing.id(), listing.houseMapId(), new AccountId(listing.accountId()),
                        template, effects.getOrDefault(listing.id(), List.of()),
                        LotSize.ofQuantity(listing.quantity()), listing.price(),
                        Instant.ofEpochMilli(listing.expiresAt())));
            }
        }
        return listings;
    }

    @Override
    public List<ItemTemplate> findTemplatesOnSale(int houseMapId) {
        List<Integer> ids = jdbc.sql("""
                        SELECT DISTINCT template_id FROM auction_listings
                        WHERE house_map_id = ? ORDER BY template_id""")
                .param(houseMapId)
                .query(Integer.class)
                .list();
        Map<Integer, ItemTemplate> known = templates.findByIds(ids);
        return ids.stream().map(known::get).filter(Objects::nonNull).toList();
    }

    @Override
    public AuctionListing add(AuctionListing listing) {
        long id = jdbc.sql("""
                        INSERT INTO auction_listings
                            (house_map_id, account_id, template_id, quantity, price, expires_at)
                        VALUES (?, ?, ?, ?, ?, ?)
                        RETURNING id""")
                .params(listing.houseMapId(), listing.seller().value(), listing.template().id(),
                        listing.lot().quantity(), listing.price(), listing.expiresAt().toEpochMilli())
                .query(Long.class)
                .single();
        List<ItemEffect> effects = listing.effects();
        for (int position = 0; position < effects.size(); position++) {
            ItemEffect effect = effects.get(position);
            jdbc.sql("""
                            INSERT INTO auction_listing_effects
                                (listing_id, position, effect_id, min_value, max_value, text_value)
                            VALUES (?, ?, ?, ?, ?, ?)""")
                    .params(id, position, effect.effectId(), effect.min(), effect.max(), effect.text())
                    .update();
        }
        return listing.withId(id);
    }

    @Override
    public void delete(long listingId) {
        jdbc.sql("DELETE FROM auction_listing_effects WHERE listing_id = ?").param(listingId).update();
        jdbc.sql("DELETE FROM auction_listings WHERE id = ?").param(listingId).update();
    }

    @Override
    public void recordSale(AuctionListing listing, Instant soldAt) {
        jdbc.sql("""
                        INSERT INTO auction_sales (house_map_id, template_id, quantity, price, sold_at)
                        VALUES (?, ?, ?, ?, ?)""")
                .params(listing.houseMapId(), listing.template().id(), listing.lot().quantity(), listing.price(),
                        soldAt.toEpochMilli())
                .update();
    }

    @Override
    public OptionalLong averageUnitPrice(int houseMapId, int templateId, Instant since) {
        return jdbc.sql("""
                        SELECT COALESCE(SUM(price), 0) AS total, COALESCE(SUM(quantity), 0) AS sold
                        FROM auction_sales WHERE house_map_id = ? AND template_id = ? AND sold_at >= ?""")
                .params(houseMapId, templateId, since.toEpochMilli())
                .query((row, rowNumber) -> {
                    long sold = row.getLong("sold");
                    return sold == 0 ? OptionalLong.empty() : OptionalLong.of(new BigDecimal(row.getString("total"))
                            .divide(BigDecimal.valueOf(sold), 0, RoundingMode.HALF_UP).longValue());
                })
                .single();
    }

    @Override
    public void addNotice(AccountId seller, AuctionNotice notice) {
        jdbc.sql("""
                        INSERT INTO auction_notices (account_id, sold, template_id, quantity, price)
                        VALUES (?, ?, ?, ?, ?)""")
                .params(seller.value(), notice.kind() == AuctionNotice.Kind.SOLD ? 1 : 0, notice.templateId(),
                        notice.quantity(), notice.price())
                .update();
    }

    @Override
    public List<AuctionNotice> takeNotices(AccountId seller) {
        List<AuctionNotice> notices = jdbc.sql("""
                        SELECT sold, template_id, quantity, price FROM auction_notices
                        WHERE account_id = ? ORDER BY id""")
                .param(seller.value())
                .query((row, rowNumber) -> new AuctionNotice(row.getInt("sold") == 1 ? AuctionNotice.Kind.SOLD
                        : AuctionNotice.Kind.EXPIRED, row.getInt("template_id"), row.getInt("quantity"),
                        row.getLong("price")))
                .list();
        if (!notices.isEmpty()) {
            jdbc.sql("DELETE FROM auction_notices WHERE account_id = ?").param(seller.value()).update();
        }
        return notices;
    }

    private record StoredListing(long id, int houseMapId, long accountId, int templateId, int quantity, long price,
                                 long expiresAt) {
    }
}
