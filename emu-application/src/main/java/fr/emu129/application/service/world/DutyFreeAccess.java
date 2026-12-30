package fr.emu129.application.service.world;

import java.util.Objects;
import java.util.function.IntPredicate;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.world.MapPlace;

/**
 * Le Duty Free, que chaque serveur garde ou non : fermé, aucun joueur n'y va ni n'y revient, sauf sur les cartes qu'un module
 * garde.
 */
public final class DutyFreeAccess {

    private final boolean open;
    private final MapRepository maps;
    private final IntPredicate kept;

    /** @param kept les cartes qui restent ouvertes quand le reste est fermé */
    public DutyFreeAccess(boolean open, MapRepository maps, IntPredicate kept) {
        this.open = open;
        this.maps = Objects.requireNonNull(maps, "maps");
        this.kept = Objects.requireNonNull(kept, "kept");
    }

    /** Vrai pour une carte du Duty Free quand ce serveur l'a fermé. */
    public boolean closes(int mapId) {
        return !open && !kept.test(mapId) && maps.findPlace(mapId).filter(MapPlace::inDutyFree).isPresent();
    }
}
