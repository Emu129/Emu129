package fr.emu129.application.fake;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import fr.emu129.application.port.out.PrismRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.PrismId;

/** Prismes en mémoire. */
public final class InMemoryPrismRepository implements PrismRepository {

    private final Map<Long, Prism> prisms = new TreeMap<>();
    private long nextId = 1;

    @Override
    public List<Prism> findAll() {
        return List.copyOf(prisms.values());
    }

    @Override
    public Prism add(int subAreaId, Alignment alignment, MapPosition position, Instant placedAt) {
        Prism prism = new Prism(new PrismId(nextId++), subAreaId, alignment, position, 0, placedAt);
        prisms.put(prism.id().value(), prism);
        return prism;
    }

    @Override
    public void update(Prism prism) {
        prisms.put(prism.id().value(), prism);
    }

    @Override
    public void remove(PrismId id) {
        prisms.remove(id.value());
    }
}
