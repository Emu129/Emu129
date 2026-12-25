package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.out.ZaapiRepository;
import fr.emu129.domain.world.Zaapi;

/** Zaapis en mémoire, une liste par cité. */
public final class InMemoryZaapiRepository implements ZaapiRepository {

    private final List<List<Zaapi>> cities = new ArrayList<>();

    @Override
    public List<Zaapi> findInCityOf(int mapId) {
        return cities.stream().filter(city -> city.stream().anyMatch(zaapi -> zaapi.mapId() == mapId))
                .findFirst().orElse(List.of());
    }

    @Override
    public Optional<Zaapi> findOnMap(int mapId) {
        return findInCityOf(mapId).stream().filter(zaapi -> zaapi.mapId() == mapId).findFirst();
    }

    public void addCity(Zaapi... zaapis) {
        cities.add(List.of(zaapis));
    }
}
