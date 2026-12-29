package fr.emu129.application.service.event;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.EventRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MapRenewal;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.npc.NpcSpawn;

/** Les personnages qui ne viennent que pendant un événement, comme Félix Nowel. */
public final class EventNpcs {

    private final WorldEvents events;
    private final MapPopulations populations;
    private final MapRepository maps;
    private final MapRenewal renewal;
    private final Map<WorldEvent, List<NpcSpawn>> visitors;

    public EventNpcs(WorldEvents events, EventRepository repository, MapPopulations populations, MapRepository maps,
                     PresenceRegistry presence) {
        this.events = Objects.requireNonNull(events, "events");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.renewal = new MapRenewal(populations, presence);
        this.visitors = Arrays.stream(WorldEvent.values())
                .collect(Collectors.toUnmodifiableMap(Function.identity(), repository::findNpcs));
    }

    /** Ceux qui se tiennent en ce moment sur cette carte. */
    public List<NpcSpawn> on(int mapId) {
        return visitors.entrySet().stream().filter(entry -> events.isRunning(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream())
                .filter(spawn -> spawn.position().mapId() == mapId).toList();
    }

    /** L'événement commence ou finit : les cartes où personne n'est encore passé suivront d'elles-mêmes. */
    public void changed(WorldEvent event) {
        visitors.get(event).stream().map(spawn -> spawn.position().mapId()).distinct()
                .filter(mapId -> populations.ifPopulated(mapId).isPresent())
                .flatMap(mapId -> maps.findById(mapId).stream()).forEach(renewal::renew);
    }
}
