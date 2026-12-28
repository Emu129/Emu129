package fr.emu129.domain.conquest;

import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;

/**
 * Un village de conquête. Il n'a pas de prisme : on le prend en battant son cœur, au fond d'une salle dont ses gardiens
 * défendent l'accès. Il est toujours à une cité.
 *
 * @param heart     le monstre à battre pour le prendre
 * @param doorMapId carte des gardiens de la porte
 * @param doors     passages que la porte ferme
 * @param arrival   où mènent les potions du village
 * @param founder   cité qui le tient tant que l'autre ne l'a pas pris
 */
public record Village(int subAreaId, VillageHeart heart, int doorMapId, Set<MapPosition> doors, MapPosition arrival,
                      Alignment founder) {

    public Village {
        Objects.requireNonNull(heart, "heart");
        Objects.requireNonNull(arrival, "arrival");
        Objects.requireNonNull(founder, "founder");
        if (!founder.isCity()) {
            throw new IllegalArgumentException("A village belongs to a city, not to " + founder);
        }
        doors = Set.copyOf(doors);
    }

    /** Ce passage mène à la salle du cœur, depuis une autre carte. */
    public boolean leadsToHeart(MapPosition from, MapPosition to) {
        return to.mapId() == heart.mapId() && from.mapId() != heart.mapId();
    }
}
