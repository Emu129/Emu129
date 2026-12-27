package fr.emu129.application.service.house;

import java.util.Objects;

import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.application.port.out.RestPlaceRepository;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.house.House;
import fr.emu129.domain.house.HouseRight;
import fr.emu129.domain.house.OwnedHouse;

/**
 * Où l'on se repose mieux : dans une taverne, une maison abandonnée ou la sienne. Celle d'un autre ne repose que les
 * membres de sa guilde, s'il l'a permis.
 */
public final class HouseRest {

    private final RestPlaceRepository places;
    private final HouseRepository houses;
    private final OwnedHouseRepository owned;
    private final GuildDirectory guilds;

    public HouseRest(RestPlaceRepository places, HouseRepository houses, OwnedHouseRepository owned,
                     GuildDirectory guilds) {
        this.places = Objects.requireNonNull(places, "places");
        this.houses = Objects.requireNonNull(houses, "houses");
        this.owned = Objects.requireNonNull(owned, "owned");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
    }

    /** Vrai si l'énergie de ce personnage revient deux fois plus vite là où il est. */
    public boolean isComfortableFor(PlayerCharacter character) {
        int mapId = character.position().mapId();
        return places.isComfortable(mapId) && houses.findByRoom(mapId).map(House::id).flatMap(owned::find)
                .map(house -> welcomes(house, character)).orElse(true);
    }

    private boolean welcomes(OwnedHouse house, PlayerCharacter character) {
        return house.owner().equals(character.accountId())
                || house.allows(HouseRight.REST) && house.isSharedWith(guilds.guildOf(character.id()));
    }
}
