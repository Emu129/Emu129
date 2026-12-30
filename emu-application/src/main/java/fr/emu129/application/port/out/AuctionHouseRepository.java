package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.auction.AuctionHouse;

/** Hôtels de vente de la base monde. */
public interface AuctionHouseRepository {

    Optional<AuctionHouse> findOnMap(int mapId);

    default List<AuctionHouse> findAll() {
        return List.of();
    }
}
