package fr.emu129.infrastructure.persistence;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.AuctionHouseRepository;
import fr.emu129.domain.auction.AuctionHouse;

/** Hôtels de vente de la base monde. */
public final class JdbcAuctionHouseRepository implements AuctionHouseRepository {

    private final JdbcTemplate jdbc;

    public JdbcAuctionHouseRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<AuctionHouse> findOnMap(int mapId) {
        // Lus avant : la base monde n'a qu'une connexion, deux requêtes imbriquées s'attendraient.
        Set<Integer> itemTypes = itemTypesOf(mapId);
        List<AuctionHouse> found = jdbc.query("""
                        SELECT npc_template_id, tax_percent, max_item_level, max_listings, listing_hours
                        FROM auction_houses WHERE map_id = ?""",
                (row, rowNumber) -> new AuctionHouse(mapId, row.getInt("npc_template_id"), itemTypes,
                        row.getInt("tax_percent"), row.getInt("max_item_level"), row.getInt("max_listings"),
                        Duration.ofHours(row.getInt("listing_hours"))),
                mapId);
        return found.stream().findFirst();
    }

    @Override
    public List<AuctionHouse> findAll() {
        return jdbc.queryForList("SELECT map_id FROM auction_houses ORDER BY map_id", Integer.class).stream()
                .flatMap(mapId -> findOnMap(mapId).stream()).toList();
    }

    private Set<Integer> itemTypesOf(int mapId) {
        return new HashSet<>(jdbc.queryForList("SELECT item_type_id FROM auction_house_item_types WHERE map_id = ?",
                Integer.class, mapId));
    }
}
