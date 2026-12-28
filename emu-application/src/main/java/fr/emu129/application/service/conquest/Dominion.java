package fr.emu129.application.service.conquest;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.PrismRepository;
import fr.emu129.application.port.out.TerritoryRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.PrismId;
import fr.emu129.domain.conquest.Territories;
import fr.emu129.domain.conquest.Village;

/**
 * Qui tient quelle zone : les prismes posés, gardés en mémoire et dans la sauvegarde. Chaque village a toujours le sien,
 * au service d'une des deux cités.
 */
public final class Dominion {

    private final PrismRepository repository;
    private final TerritoryRepository territoryRepository;
    private final Clock clock;
    /** Prismes par zone. */
    private final Map<Integer, Prism> prisms = new ConcurrentHashMap<>();
    private volatile Territories territories;

    public Dominion(PrismRepository repository, TerritoryRepository territoryRepository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.territoryRepository = Objects.requireNonNull(territoryRepository, "territoryRepository");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Territories territories() {
        Territories loaded = territories;
        return loaded != null ? loaded : load();
    }

    /** Les prismes de la sauvegarde ; celui d'une zone qui ne se conquiert plus est ignoré. */
    private synchronized Territories load() {
        if (territories == null) {
            Territories loaded = territoryRepository.load();
            repository.findAll().stream().filter(prism -> loaded.all().contains(prism.subAreaId()))
                    .forEach(prism -> prisms.put(prism.subAreaId(), prism));
            for (Village village : loaded.villages()) {
                Prism prism = prisms.computeIfAbsent(village.subAreaId(), id -> repository.add(id, village.founder(),
                        village.prism(), Instant.EPOCH));
                if (!prism.alignment().isCity()) {
                    update(prism.takenBy(village.founder(), Instant.EPOCH));
                }
            }
            territories = loaded;
        }
        return territories;
    }

    Collection<Prism> prisms() {
        territories();
        return prisms.values().stream().sorted(Comparator.comparingInt(Prism::subAreaId)).toList();
    }

    Optional<Prism> find(PrismId id) {
        return prisms().stream().filter(prism -> prism.id().equals(id)).findFirst();
    }

    /** Le prisme de cette zone à conquérir. */
    public Optional<Prism> prismOf(int territory) {
        territories();
        return Optional.ofNullable(prisms.get(territory));
    }

    /** Le prisme dont dépend cette sous-zone : le sien, ou celui de son village. */
    Optional<Prism> prismOver(int subAreaId) {
        return territories().territoryOf(subAreaId).flatMap(this::prismOf);
    }

    /** Le camp de cette sous-zone ; neutre si elle n'est à personne. */
    Alignment ownerOf(int subAreaId) {
        return territories().cityOf(subAreaId)
                .orElseGet(() -> prismOver(subAreaId).map(Prism::alignment).orElse(Alignment.NEUTRAL));
    }

    /** Cette sous-zone est une place forte de cette cité : la cité elle-même, ou un village qu'elle tient. */
    public boolean isStrongholdOf(Alignment city, int subAreaId) {
        Territories known = territories();
        boolean village = known.territoryOf(subAreaId).flatMap(known::village).isPresent();
        return (village || known.cityOf(subAreaId).isPresent()) && ownerOf(subAreaId) == city;
    }

    /** Le camp des cités et de toutes les zones à conquérir, neutre pour celles qui ne sont à personne. */
    Map<Integer, Alignment> owners() {
        Map<Integer, Alignment> owners = new TreeMap<>();
        territories().alignedSubAreas().forEach(subArea -> owners.put(subArea, ownerOf(subArea)));
        return owners;
    }

    /** Cette zone touche une zone de ce camp, ou sa cité. */
    boolean touches(int territory, Alignment side) {
        return territories().neighboursOf(territory).stream().anyMatch(neighbour -> ownerOf(neighbour) == side);
    }

    long zonesOf(Alignment side) {
        return prisms().stream().filter(prism -> prism.alignment() == side).count();
    }

    long villagesOf(Alignment side) {
        return territories().villages().stream().filter(village -> ownerOf(village.subAreaId()) == side).count();
    }

    /** @return vide si la zone a déjà un prisme */
    synchronized Optional<Prism> place(int territory, Alignment side, MapPosition position) {
        if (prismOf(territory).isPresent()) {
            return Optional.empty();
        }
        Prism prism = repository.add(territory, side, position, clock.instant());
        prisms.put(territory, prism);
        return Optional.of(prism);
    }

    synchronized void update(Prism prism) {
        repository.update(prism);
        prisms.put(prism.subAreaId(), prism);
    }

    synchronized void remove(Prism prism) {
        repository.remove(prism.id());
        prisms.remove(prism.subAreaId());
    }
}
