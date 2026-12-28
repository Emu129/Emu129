package fr.emu129.application.service.conquest;

import java.util.Objects;
import java.util.stream.Stream;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.conquest.Territories;
import fr.emu129.domain.conquest.Village;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.world.GameMap;

/**
 * La relève : quand un village change de camp, les gardiens et le cœur du vaincu laissent la place à ceux du vainqueur.
 */
public final class VillageGuards {

    private final MapPopulations populations;
    private final MapRepository maps;
    private final PresenceRegistry presence;
    private final Dominion dominion;

    public VillageGuards(MapPopulations populations, MapRepository maps, PresenceRegistry presence,
                         Dominion dominion) {
        this.populations = Objects.requireNonNull(populations, "populations");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.dominion = Objects.requireNonNull(dominion, "dominion");
    }

    /** Les cartes que personne n'a encore regardées auront les bons gardiens d'elles-mêmes. */
    public void relieve(Village village) {
        populations.populatedMaps().stream().flatMap(mapId -> maps.findById(mapId).stream())
                .filter(map -> dominion.territories().territoryOf(map.coordinates().subAreaId())
                        .filter(zone -> zone == village.subAreaId()).isPresent())
                .filter(map -> map.id() == village.heart().mapId() || isGuarded(map)).forEach(this::repopulate);
    }

    private boolean isGuarded(GameMap map) {
        Territories territories = dominion.territories();
        return populations.ifPopulated(map.id()).stream().flatMap(population -> population.monsterGroups().stream())
                .flatMap(group -> group.members().stream())
                .anyMatch(member -> territories.isGuard(member.monster().id()));
    }

    private void repopulate(GameMap map) {
        MapPopulations.Repopulation repopulation = populations.repopulate(map);
        Stream<GameNotification> gone = Stream.concat(
                        repopulation.previous().monsterGroups().stream().map(MonsterGroup::actorId),
                        repopulation.previous().npcs().stream().map(Npc::actorId))
                .map(MapNotification.InhabitantRemoved::new);
        Stream.concat(gone, Stream.of(new MapNotification.InhabitantsAppeared(repopulation.current().npcs(),
                repopulation.current().monsterGroups()))).forEach(notification -> presence.playersOn(map.id())
                .forEach(player -> player.connection().notify(notification)));
    }
}
