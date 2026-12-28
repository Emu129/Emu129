package fr.emu129.domain.conquest;

import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;

/**
 * Un village de conquête. On ne le prend pas en posant un prisme, mais en détruisant le sien, au fond d'une salle dont
 * ses gardiens défendent l'accès. Il est toujours à une cité.
 *
 * @param prism     où se tient son prisme
 * @param doorMapId carte des gardiens de la porte
 * @param doors     passages que la porte ferme
 * @param arrival   où mènent les potions du village
 * @param founder   cité qui le tient tant que l'autre ne l'a pas pris
 */
public record Village(int subAreaId, MapPosition prism, int doorMapId, Set<MapPosition> doors, MapPosition arrival,
                      Alignment founder) {

    public Village {
        Objects.requireNonNull(prism, "prism");
        Objects.requireNonNull(arrival, "arrival");
        Objects.requireNonNull(founder, "founder");
        if (!founder.isCity()) {
            throw new IllegalArgumentException("A village belongs to a city, not to " + founder);
        }
        doors = Set.copyOf(doors);
    }

    /** Ce passage mène à la salle du prisme, depuis une autre carte. */
    public boolean leadsToPrism(MapPosition from, MapPosition to) {
        return to.mapId() == prism.mapId() && from.mapId() != prism.mapId();
    }
}
