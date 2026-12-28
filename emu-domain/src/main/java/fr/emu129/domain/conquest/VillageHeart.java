package fr.emu129.domain.conquest;

import java.util.Objects;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;

/**
 * Le cœur d'un village de conquête, un monstre immobile : le battre, c'est prendre le village.
 *
 * @param position         où il se tient, au fond de sa salle
 * @param bontaMonsterId   le monstre qu'il est quand Bonta tient le village
 * @param brakmarMonsterId celui qu'il est quand Brâkmar le tient
 */
public record VillageHeart(MapPosition position, int bontaMonsterId, int brakmarMonsterId) {

    public VillageHeart {
        Objects.requireNonNull(position, "position");
    }

    public int mapId() {
        return position.mapId();
    }

    /** Le monstre qu'il est au service de cette cité. */
    public int monsterOf(Alignment city) {
        return city == Alignment.BRAKMAR ? brakmarMonsterId : bontaMonsterId;
    }
}
