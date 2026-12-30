package fr.emu129.application.service.game;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

import fr.emu129.application.port.in.game.DescribeMapUseCase;
import fr.emu129.application.port.in.game.MapContents;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.scene.MapPopulation;

public final class DescribeMapService implements DescribeMapUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    /** Prévenus de chaque carte chargée par un joueur (objectifs de quête « découvrir la carte »). */
    private final List<BiConsumer<CharacterId, Integer>> listeners = new CopyOnWriteArrayList<>();

    private volatile BiPredicate<Integer, CharacterId> veil = (npcTemplateId, player) -> false;

    public DescribeMapService(PresenceRegistry presence, MapRepository maps, MapPopulations populations) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
    }

    /** Ne montre plus à un joueur les PNJ dont le modèle lui est caché. */
    public void hideNpcsWith(BiPredicate<Integer, CharacterId> hidden) {
        veil = Objects.requireNonNull(hidden, "hidden");
    }

    /** Appelle listener à chaque fois qu'un joueur a chargé une carte, avec son numéro. */
    public void onMapDescribed(BiConsumer<CharacterId, Integer> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    @Override
    public MapContents describeMapOf(CharacterId characterId) {
        presence.find(characterId).ifPresent(player ->
                listeners.forEach(listener -> listener.accept(characterId, player.mapId())));
        return presence.find(characterId)
                .map(player -> new MapContents(
                        presence.playersOn(player.mapId()).stream().map(actor ->
                                actor.character().id().equals(characterId) ? actor.seenByHimself() : actor.toActor())
                                .toList(),
                        maps.findById(player.mapId()).map(populations::of)
                                .map(population -> seenBy(characterId, population)).orElse(MapPopulation.EMPTY)))
                .orElse(MapContents.NOTHING);
    }

    private MapPopulation seenBy(CharacterId player, MapPopulation population) {
        return new MapPopulation(population.npcs().stream()
                .filter(npc -> !veil.test(npc.template().id(), player)).toList(), population.monsterGroups());
    }
}
