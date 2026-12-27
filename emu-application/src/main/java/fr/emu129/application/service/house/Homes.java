package fr.emu129.application.service.house;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.HouseDoor;

/** Où chacun habite. */
public final class Homes {

    private final HouseRepository houses;
    private final OwnedHouseRepository owned;

    public Homes(HouseRepository houses, OwnedHouseRepository owned) {
        this.houses = Objects.requireNonNull(houses, "houses");
        this.owned = Objects.requireNonNull(owned, "owned");
    }

    /** Juste derrière la première porte de sa maison ; vide s'il n'en a pas. */
    public Optional<MapPosition> of(AccountId accountId) {
        return owned.findByOwner(accountId).stream()
                .flatMap(house -> houses.findDoors(house.houseId()).stream())
                .map(HouseDoor::inside)
                .flatMap(Optional::stream)
                .findFirst();
    }
}
