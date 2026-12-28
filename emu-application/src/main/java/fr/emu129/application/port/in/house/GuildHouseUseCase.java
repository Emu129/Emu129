package fr.emu129.application.port.in.house;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.house.HouseRights;
import fr.emu129.domain.world.MapCoordinates;

/** Les maisons que leurs propriétaires partagent avec leur guilde. */
public interface GuildHouseUseCase {

    /** Lui dit si la maison où il se trouve, qui est à lui, est partagée. */
    void showShare(CharacterId characterId);

    /** Partage avec sa guilde la maison où il se trouve, qui est à lui. */
    void share(CharacterId characterId);

    void unshare(CharacterId characterId);

    /** Règle ce que sa guilde peut faire de la maison où il se trouve. */
    void grant(CharacterId characterId, HouseRights rights);

    /** Les maisons de sa guilde, pour la fenêtre de guilde. */
    List<GuildHouse> housesOf(CharacterId characterId);

    /** Rejoint une maison de sa guilde en buvant une Potion de Foyer de Guilde. */
    void travel(CharacterId characterId, int houseId);

    /**
     * Une maison partagée avec sa guilde.
     *
     * @param coordinates    de sa première porte
     * @param workshopSkills compétences des ateliers qu'elle abrite
     */
    record GuildHouse(int houseId, String ownerName, MapCoordinates coordinates, List<Integer> workshopSkills,
                      HouseRights rights) {
        public GuildHouse {
            Objects.requireNonNull(ownerName, "ownerName");
            Objects.requireNonNull(coordinates, "coordinates");
            workshopSkills = List.copyOf(workshopSkills);
            Objects.requireNonNull(rights, "rights");
        }
    }
}
