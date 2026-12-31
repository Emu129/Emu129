package fr.emu129.application.service.game;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.world.GameMap;

/** Remplace les habitants d'une carte sous les yeux des joueurs qui s'y trouvent, sauf les groupes temporaires. */
public final class MapRenewal {

    private final MapPopulations populations;
    private final PresenceRegistry presence;

    public MapRenewal(MapPopulations populations, PresenceRegistry presence) {
        this.populations = Objects.requireNonNull(populations, "populations");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    public void renew(GameMap map) {
        MapPopulations.Repopulation repopulation = populations.renew(map);
        Stream<GameNotification> gone = Stream.concat(
                        repopulation.previous().monsterGroups().stream().map(MonsterGroup::actorId),
                        repopulation.previous().npcs().stream().map(Npc::actorId))
                .map(MapNotification.InhabitantRemoved::new);
        Stream.concat(gone, Stream.of(new MapNotification.InhabitantsAppeared(repopulation.current().npcs(),
                repopulation.current().monsterGroups()))).forEach(notification -> tell(map, notification));
    }

    /** Un groupe de plus vient d'être posé. */
    public void appeared(GameMap map, MonsterGroup group) {
        tell(map, new MapNotification.InhabitantsAppeared(List.of(), List.of(group)));
    }

    /** Ce groupe vient d'être retiré. */
    public void removed(GameMap map, MonsterGroup group) {
        tell(map, new MapNotification.InhabitantRemoved(group.actorId()));
    }

    private void tell(GameMap map, GameNotification notification) {
        presence.playersOn(map.id()).forEach(player -> player.connection().notify(notification));
    }
}
