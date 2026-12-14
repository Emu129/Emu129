package fr.emu129.infrastructure.presence;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;

/**
 * Joueurs en jeu, en mémoire. Les listes par carte sont recalculées à la demande :
 * en solo ou à quelques joueurs, c'est négligeable et ça évite tout état à synchroniser.
 */
public final class InMemoryPresenceRegistry implements PresenceRegistry {

    private final ConcurrentMap<CharacterId, OnlinePlayer> players = new ConcurrentHashMap<>();

    @Override
    public void place(OnlinePlayer player) {
        players.put(player.character().id(), player);
    }

    @Override
    public Optional<OnlinePlayer> remove(CharacterId characterId) {
        return Optional.ofNullable(players.remove(characterId));
    }

    @Override
    public Optional<OnlinePlayer> find(CharacterId characterId) {
        return Optional.ofNullable(players.get(characterId));
    }

    @Override
    public List<OnlinePlayer> playersOn(int mapId) {
        return players.values().stream()
                .filter(player -> player.mapId() == mapId && !player.fighting())
                .sorted((left, right) -> Long.compare(left.character().id().value(),
                        right.character().id().value()))
                .toList();
    }

    @Override
    public List<OnlinePlayer> all() {
        return List.copyOf(players.values());
    }
}
