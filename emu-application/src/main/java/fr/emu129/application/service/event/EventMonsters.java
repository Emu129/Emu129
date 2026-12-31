package fr.emu129.application.service.event;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import fr.emu129.application.port.out.EventRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MapRenewal;
import fr.emu129.domain.calendar.MonsterReplacement;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.world.GameMap;

/** Les monstres d'un événement prennent la place des habitants ordinaires de leurs sous-zones, tant qu'il a lieu. */
public final class EventMonsters {

    private final WorldEvents events;
    private final MapPopulations populations;
    private final MapRepository maps;
    private final MapRenewal renewal;
    private final Map<WorldEvent, List<MonsterReplacement>> replacements = new EnumMap<>(WorldEvent.class);

    public EventMonsters(WorldEvents events, EventRepository repository, MapPopulations populations, MapRepository maps,
                         PresenceRegistry presence) {
        this.events = Objects.requireNonNull(events, "events");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.renewal = new MapRenewal(populations, presence);
        for (WorldEvent event : WorldEvent.values()) {
            replacements.put(event, List.copyOf(repository.findReplacements(event)));
        }
    }

    /** Le monstre qui apparaît sur cette carte à la place de celui-ci. */
    public int monsterOn(int mapId, int monsterId) {
        return replacements.entrySet().stream().filter(entry -> events.isRunning(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream())
                .filter(replacement -> replacement.monsterId() == monsterId)
                .filter(replacement -> maps.findById(mapId)
                        .filter(map -> map.coordinates().subAreaId() == replacement.subAreaId()).isPresent())
                .mapToInt(MonsterReplacement::replacementId).findFirst().orElse(monsterId);
    }

    /** L'événement commence ou finit : les cartes où personne n'est encore passé auront les bons monstres d'elles-mêmes. */
    public void changed(WorldEvent event) {
        populations.populatedMaps().stream().flatMap(mapId -> maps.findById(mapId).stream())
                .filter(map -> concerns(event, map)).forEach(renewal::renew);
    }

    private boolean concerns(WorldEvent event, GameMap map) {
        return replacements.get(event).stream()
                .anyMatch(replacement -> replacement.subAreaId() == map.coordinates().subAreaId());
    }
}
