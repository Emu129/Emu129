package fr.emu129.temporis.parchomancy;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginStorage;

/**
 * Ce que la tour retient pour tout le serveur : les étages dont la clé a été remise à Kirdor, par qui, et ce que les joueurs
 * ont apporté ensemble.
 */
final class TowerDoors {

    private static final String FINDER = "finder.";
    private static final String COLLECTED = "collected.";

    private final PluginStorage storage;
    private final PluginPlayers players;
    private final PluginSettings settings;
    private final Map<String, String> known;

    TowerDoors(PluginStorage storage, PluginPlayers players, PluginSettings settings) {
        this.settings = settings;
        this.storage = storage;
        this.players = players;
        this.known = new ConcurrentHashMap<>(storage.shared());
    }

    boolean isOpen(int floor) {
        return finderOf(floor).isPresent();
    }

    /** Qui a remis la clé de cet étage ; vide s'il est encore fermé. */
    Optional<String> finderOf(int floor) {
        return Optional.ofNullable(known.get(FINDER + floor));
    }

    /** Ouvre l'étage à tout le serveur, au nom du premier qui en remet la clé. */
    synchronized void open(TowerFloor floor, CharacterId finder) {
        if (isOpen(floor.number())) {
            return;
        }
        String name = players.nameOf(finder);
        keep(FINDER + floor.number(), name);
        players.announce("%s a remis à Kirdor la clé de l'étage %d de la Tour des Défis : « %s » est ouvert à tous !"
                .formatted(name, floor.number(), floor.name()));
    }

    /** Ce que les joueurs ont déjà apporté à cet étage. */
    int collectedFor(int floor) {
        return Integer.parseInt(known.getOrDefault(COLLECTED + floor, "0"));
    }

    /** Ce qu'il faut apporter à cet étage sur ce serveur. */
    int goalOf(int floor, int usual) {
        return settings.integer("collection-" + floor, usual);
    }

    synchronized void collect(int floor, int quantity) {
        keep(COLLECTED + floor, String.valueOf(collectedFor(floor) + quantity));
    }

    private void keep(String name, String value) {
        known.put(name, value);
        storage.share(name, value);
    }
}
