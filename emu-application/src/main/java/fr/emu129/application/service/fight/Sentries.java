package fr.emu129.application.service.fight;

import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;

/**
 * Les joueurs qu'une potion d'agression fait attaquer d'eux-mêmes l'ennemi qui s'approche trop. Leur garde prend fin à
 * leur premier combat, ou à la déconnexion.
 */
public final class Sentries {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final Allegiances allegiances;
    private final Map<CharacterId, Integer> distances = new ConcurrentHashMap<>();

    Sentries(PresenceRegistry presence, MapRepository maps, Allegiances allegiances) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
    }

    /** @param distance nombre de cases auquel il attaque */
    public void post(CharacterId id, int distance) {
        distances.put(id, distance);
    }

    /** La distance à laquelle il attaque ; 0 s'il ne monte pas la garde. */
    public int distanceOf(CharacterId id) {
        return distances.getOrDefault(id, 0);
    }

    void relieve(CharacterId id) {
        distances.remove(id);
    }

    /** Le plus proche des joueurs en garde qui attaqueraient ce joueur sur cette cellule de sa carte. */
    Optional<CharacterId> sentryOf(OnlinePlayer player, MapLayout layout, int cellId) {
        if (distances.isEmpty() || !player.character().energy().isAlive()
                || !maps.findCapabilities(player.mapId()).allowsAggression()) {
            return Optional.empty();
        }
        Alignment camp = allegiances.of(player.character().id()).alignment();
        FightGrid grid = new FightGrid(layout);
        return presence.playersOn(player.mapId()).stream()
                .filter(sentry -> !sentry.character().id().equals(player.character().id()))
                .filter(sentry -> isEnemy(sentry, camp) && canStrike(sentry)
                        && grid.distance(cellId, sentry.cellId()) <= distanceOf(sentry.character().id()))
                .min(Comparator.comparingInt(sentry -> grid.distance(cellId, sentry.cellId())))
                .map(sentry -> sentry.character().id());
    }

    /** Le trajet, arrêté à la première case où un joueur en garde attaque. */
    public MovementPath stopNearSentries(OnlinePlayer player, MapLayout layout, MovementPath path) {
        return path.cells(layout).stream()
                .filter(cell -> sentryOf(player, layout, cell).isPresent())
                .findFirst()
                .flatMap(cell -> path.stoppedAt(cell, layout))
                .orElse(path);
    }

    /** La rage de la potion vise les ennemis : elle laisse passer les neutres, qu'on peut pourtant agresser. */
    private boolean isEnemy(OnlinePlayer sentry, Alignment camp) {
        return camp != Alignment.NEUTRAL && allegiances.of(sentry.character().id()).alignment().canAttack(camp);
    }

    private static boolean canStrike(OnlinePlayer sentry) {
        return !sentry.fighting() && sentry.movement().isEmpty() && sentry.character().energy().isAlive();
    }
}
