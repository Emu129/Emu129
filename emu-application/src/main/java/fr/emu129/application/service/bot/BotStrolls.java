package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.bot.BotTerritories.Exit;
import fr.emu129.application.service.bot.BotTerritories.Territory;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.world.MapPosition;

/** Ce que fait un bot qui se promène : quelques pas, une pause, un geste, puis plusieurs cartes d'affilée. */
final class BotStrolls {

    private static final int WHOLE = 100;
    private static final int TRAVEL_CHANCE = 25;
    private static final int WALK_CHANCE = 45;
    private static final int GESTURE_CHANCE = 15;
    private static final int ZAAP_CHANCE = 15;
    private static final int MAX_TRIP = 7;
    /** On ne traverse pas la carte pour le plaisir. */
    private static final double SHORT_WALK = 8;
    private static final int SIT = 1;
    /** Celles que tout le monde connaît : saluer, applaudir, se fâcher, montrer sa peur. */
    private static final int LAST_COMMON_EMOTE = 5;
    private static final int LAST_SMILEY = 15;

    private final BotMoves moves;
    private final BotTerritories territories;
    private final RandomGenerator random;

    BotStrolls(BotMoves moves, BotTerritories territories, RandomGenerator random) {
        this.moves = Objects.requireNonNull(moves, "moves");
        this.territories = Objects.requireNonNull(territories, "territories");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Où il se connecte : près d'un zaap une fois sur deux, sinon là où il s'était arrêté. */
    Optional<MapPosition> startingPlace(Territory territory) {
        if (territory.isEmpty()) {
            return Optional.empty();
        }
        int mapId = random.nextBoolean() ? pick(territory.landings()).mapId() : pick(territory.maps());
        return placeOn(mapId, territory);
    }

    MapPosition shelterIn(Territory territory) {
        return pick(territory.landings());
    }

    /** Faux si un maître du jeu l'a emmené ailleurs. */
    boolean isAtHome(Bot bot, OnlinePlayer player) {
        return territories.of(bot.zone()).exits().containsKey(player.mapId());
    }

    /** Sur la carte d'un zaap, ou juste à côté. */
    boolean isNearZaap(Bot bot, OnlinePlayer player) {
        Territory territory = territories.of(bot.zone());
        return territory.hasLandingOn(player.mapId()) || territory.exitsOf(player.mapId()).stream()
                .anyMatch(exit -> territory.hasLandingOn(exit.arrival().mapId()));
    }

    List<Integer> mapsOf(Bot bot) {
        return territories.of(bot.zone()).maps();
    }

    /** Vers la carte voisine. */
    void moveOn(Bot bot, OnlinePlayer player, Instant now) {
        bot.travel(1);
        leaveMap(bot, player, territories.of(bot.zone()), now);
    }

    List<Integer> mapsAround(Bot bot, OnlinePlayer player) {
        return territories.of(bot.zone()).mapsAround(player.mapId());
    }

    /** Combien de bords à passer, dans cette zone ; vide s'il n'y a pas de chemin. */
    OptionalInt mapsBetween(BotZone zone, int from, int to) {
        return territories.of(zone).route(from, to).map(route -> OptionalInt.of(route.size())).orElseGet(OptionalInt::empty);
    }

    /** Sans flâner, vers une autre carte de sa zone. Faux s'il ne peut pas s'en approcher. */
    boolean headFor(Bot bot, OnlinePlayer player, int mapId, Instant now) {
        return territories.of(bot.zone()).route(player.mapId(), mapId).filter(route -> !route.isEmpty())
                .filter(route -> walk(bot, player, route.getFirst().cellId(), Optional.of(route.getFirst()), now))
                .isPresent();
    }

    /** Où se tenir sur une carte voisine d'où l'on peut gagner celle-ci. */
    Optional<MapPosition> placeNextTo(Bot bot, int mapId, IntPredicate suits) {
        Territory territory = territories.of(bot.zone());
        List<Integer> neighbours = new ArrayList<>(territory.maps());
        neighbours.removeIf(map -> !suits.test(map)
                || territory.exitsOf(map).stream().noneMatch(exit -> exit.arrival().mapId() == mapId));
        Collections.shuffle(neighbours, random);
        return neighbours.stream().flatMap(map -> standingPlaceOn(map, territory.exitsOf(map).stream()
                .filter(exit -> exit.arrival().mapId() == mapId).map(Exit::cellId).toList()).stream()).findFirst();
    }

    private Optional<MapPosition> standingPlaceOn(int mapId, List<Integer> exits) {
        return moves.placeToStand(mapId, cell -> exits.isEmpty() || moves.leadsToOneOf(mapId, cell, exits))
                .map(cell -> new MapPosition(mapId, cell));
    }

    /** Près de celui qu'il suit, ou ailleurs dans la zone s'il n'y a pas de place. */
    Optional<MapPosition> placeOn(int mapId, Territory territory) {
        return standingPlaceOn(mapId, territory.exitsOf(mapId).stream().map(Exit::cellId).toList());
    }

    void sit(OnlinePlayer player) {
        moves.playEmote(player, SIT);
    }

    /** Il a fini ce qu'il faisait : que fait-il maintenant ? */
    void act(Bot bot, OnlinePlayer player, Instant now) {
        Territory territory = territories.of(bot.zone());
        bot.waitUntil(now.plus(pause(4, 25)));
        if (!isAtHome(bot, player)) {
            // Un maître du jeu l'a emmené ailleurs, en prison peut-être : il y reste.
            return;
        }
        if (bot.isTravelling()) {
            leaveMap(bot, player, territory, now);
            return;
        }
        int drawn = random.nextInt(WHOLE);
        if (drawn < TRAVEL_CHANCE) {
            bot.travel(random.nextInt(1, MAX_TRIP));
            if (!takeZaap(player, territory)) {
                leaveMap(bot, player, territory, now);
            }
        } else if (drawn < TRAVEL_CHANCE + WALK_CHANCE) {
            moves.placeToStand(player.mapId(), cell -> moves.distance(player, cell) <= SHORT_WALK)
                    .ifPresent(cell -> walk(bot, player, cell, Optional.empty(), now));
        } else if (drawn < TRAVEL_CHANCE + WALK_CHANCE + GESTURE_CHANCE) {
            gesture(bot, player, now);
        }
    }

    private void gesture(Bot bot, OnlinePlayer player, Instant now) {
        switch (random.nextInt(4)) {
            case 0 -> {
                moves.playEmote(player, SIT);
                bot.waitUntil(now.plus(pause(20, 90)));
            }
            case 1 -> moves.playEmote(player, random.nextInt(SIT + 1, LAST_COMMON_EMOTE + 1));
            case 2 -> moves.showSmiley(player, random.nextInt(1, LAST_SMILEY + 1));
            default -> moves.turn(player);
        }
    }

    private boolean takeZaap(OnlinePlayer player, Territory territory) {
        if (!territory.hasLandingOn(player.mapId()) || random.nextInt(WHOLE) >= ZAAP_CHANCE) {
            return false;
        }
        List<MapPosition> others = territory.landings().stream()
                .filter(landing -> landing.mapId() != player.mapId()).toList();
        if (others.isEmpty()) {
            return false;
        }
        moves.changeMap(player, pick(others));
        return true;
    }

    /** Par un bord au hasard ; il ne revient sur ses pas que s'il ne peut pas aller ailleurs. */
    private void leaveMap(Bot bot, OnlinePlayer player, Territory territory, Instant now) {
        List<Exit> exits = new ArrayList<>(territory.exitsOf(player.mapId()));
        Collections.shuffle(exits, random);
        exits.sort(Comparator.comparing(exit -> bot.previousMap().equals(OptionalInt.of(exit.arrival().mapId()))));
        boolean leaving = exits.stream().anyMatch(exit -> walk(bot, player, exit.cellId(), Optional.of(exit), now));
        moves.watchman().soughtExit(bot.id(), leaving,
                leaving || moves.couldReach(player, exits.stream().map(Exit::cellId).toList()));
        if (!leaving) {
            bot.lost();
            bot.travel(0);
            if (bot.isLost()) {
                // Comme un joueur coincé, il rentre au zaap.
                moves.changeMap(player, shelterIn(territory));
                bot.found();
            }
        } else {
            bot.found();
        }
    }

    private boolean walk(Bot bot, OnlinePlayer player, int cellId, Optional<Exit> exit, Instant now) {
        Optional<Duration> duration = cellId == player.cellId() && exit.isPresent() ? Optional.of(Duration.ZERO)
                : moves.walkTo(player, cellId);
        duration.ifPresent(time -> {
            moves.watchman().walked(bot.id(), "vers la cellule " + cellId, true);
            bot.walking(new Bot.Walk(now.plus(time), exit));
        });
        return duration.isPresent();
    }

    /** Il arrive au bout de son chemin, et passe sur l'autre carte s'il a pris un bord. */
    void finish(Bot bot, OnlinePlayer player, Instant now) {
        Optional<Exit> exit = bot.walk().flatMap(Bot.Walk::exit);
        bot.stopped();
        OnlinePlayer arrived = player.movement().isPresent() ? moves.arrive(player) : player;
        // Un maître du jeu a pu le déplacer en chemin : il n'est alors plus sur ce bord.
        if (exit.filter(border -> border.cellId() == arrived.cellId()
                && territories.of(bot.zone()).exitsOf(arrived.mapId()).contains(border)).isPresent()) {
            bot.crossedFrom(arrived.mapId());
            moves.changeMap(arrived, exit.get().arrival());
        }
        if (bot.escort().isPresent() || bot.rescue().isPresent() || bot.leader().isPresent()
                || bot.huntingGround().isPresent()) {
            bot.waitUntil(now.plusSeconds(1));
        } else {
            bot.waitUntil(now.plus(bot.isTravelling() ? pause(1, 4) : pause(3, 25)));
        }
    }

    private Duration pause(int minSeconds, int maxSeconds) {
        return Duration.ofMillis(random.nextLong(minSeconds * 1000L, maxSeconds * 1000L));
    }

    private <T> T pick(List<T> choices) {
        return choices.get(random.nextInt(choices.size()));
    }
}
