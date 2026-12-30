package fr.emu129.application.service.world;

import java.util.Objects;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.world.MapPlace;

/** Le Duty Free, que chaque serveur garde ou non : fermé, aucun joueur n'y va ni n'y revient. */
public final class DutyFreeAccess {

    private final boolean open;
    private final MapRepository maps;

    public DutyFreeAccess(boolean open, MapRepository maps) {
        this.open = open;
        this.maps = Objects.requireNonNull(maps, "maps");
    }

    /** Vrai pour une carte du Duty Free quand ce serveur l'a fermé. */
    public boolean closes(int mapId) {
        return !open && maps.findPlace(mapId).filter(MapPlace::inDutyFree).isPresent();
    }
}
