package fr.emu129.application.service.conquest;

import java.util.Objects;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MapRenewal;
import fr.emu129.domain.conquest.Territories;
import fr.emu129.domain.conquest.Village;
import fr.emu129.domain.world.GameMap;

/**
 * La relève : quand un village change de camp, les gardiens et le cœur du vaincu laissent la place à ceux du vainqueur.
 */
public final class VillageGuards {

    private final MapPopulations populations;
    private final MapRepository maps;
    private final MapRenewal renewal;
    private final Dominion dominion;

    public VillageGuards(MapPopulations populations, MapRepository maps, PresenceRegistry presence,
                         Dominion dominion) {
        this.populations = Objects.requireNonNull(populations, "populations");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.renewal = new MapRenewal(populations, presence);
        this.dominion = Objects.requireNonNull(dominion, "dominion");
    }

    /** Les cartes que personne n'a encore regardées auront les bons gardiens d'elles-mêmes. */
    public void relieve(Village village) {
        populations.populatedMaps().stream().flatMap(mapId -> maps.findById(mapId).stream())
                .filter(map -> dominion.territories().territoryOf(map.coordinates().subAreaId())
                        .filter(zone -> zone == village.subAreaId()).isPresent())
                .filter(map -> map.id() == village.heart().mapId() || isGuarded(map)).forEach(renewal::renew);
    }

    private boolean isGuarded(GameMap map) {
        Territories territories = dominion.territories();
        return populations.ifPopulated(map.id()).stream().flatMap(population -> population.monsterGroups().stream())
                .flatMap(group -> group.members().stream())
                .anyMatch(member -> territories.isGuard(member.monster().id()));
    }
}
