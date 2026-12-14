package fr.emu129.application.port.in.game;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.world.MapActor;
import fr.emu129.domain.world.MapPopulation;

/** Tout ce qu'un joueur voit sur sa carte : les joueurs, lui compris, puis les PNJ et les monstres. */
public record MapContents(List<MapActor> players, MapPopulation population) {

    public static final MapContents NOTHING = new MapContents(List.of(), MapPopulation.EMPTY);

    public MapContents {
        players = List.copyOf(players);
        Objects.requireNonNull(population, "population");
    }
}
