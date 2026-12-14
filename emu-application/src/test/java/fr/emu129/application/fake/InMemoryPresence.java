package fr.emu129.application.fake;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;

public final class InMemoryPresence implements PresenceRegistry {

    private final Map<CharacterId, OnlinePlayer> players = new LinkedHashMap<>();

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
        return players.values().stream().filter(player -> player.mapId() == mapId && !player.fighting()).toList();
    }

    @Override
    public List<OnlinePlayer> all() {
        return List.copyOf(players.values());
    }
}
