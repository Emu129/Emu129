package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.DungeonRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.bot.BotTerritories.Exit;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotOrder;
import fr.emu129.domain.bot.BotRole;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.MapPosition;

/**
 * Les bots qu'un joueur appelle dans le tchat : ils arrivent par un bord de sa carte, le suivent en plein air et dans la
 * tour de la saison, se battent à ses côtés, puis se déconnectent quand il les renvoie, s'en va, ou au bout d'un moment.
 * Ceux qu'il prend dans son groupe le suivent jusque dans les donjons.
 */
final class BotEscorts {

    private static final Duration DURATION = Duration.ofMinutes(30);
    /** De quoi tenter un autre donjon, une fois sortis de celui-ci. */
    private static final Duration AFTER_DUNGEON = Duration.ofMinutes(5);
    /** Plus forts que lui de tant de niveaux au plus ; à défaut de semblables, de plus faibles viennent. */
    private static final int LEVEL_GAP = 20;
    /** Tant que les bots sont éteints, personne ne lit les appels : ils ne doivent pas s'entasser. */
    private static final int MAX_CALLS = 100;
    private static final int HEALTHY = 100;
    /** Plus loin, en cellules, il se rapproche. */
    private static final double CLOSE = 5;

    private final PresenceRegistry presence;
    private final DungeonRepository dungeons;
    private final BotCombats combats;
    private final BotRelations relations;
    private final BotMoves moves;
    private final BotTerritories territories;
    private final BotClimbs climbs;
    private final RandomGenerator random;
    /** Le tchat les écrit, le fil des bots les lit. */
    private final Queue<Call> calls = new LinkedBlockingQueue<>(MAX_CALLS);

    BotEscorts(BotWorld world, BotCombats combats, BotRelations relations, BotMoves moves, BotTerritories territories,
               BotClimbs climbs, RandomGenerator random) {
        this.presence = world.presence();
        this.dungeons = world.dungeons();
        this.relations = Objects.requireNonNull(relations, "relations");
        this.combats = Objects.requireNonNull(combats, "combats");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.territories = Objects.requireNonNull(territories, "territories");
        this.climbs = Objects.requireNonNull(climbs, "climbs");
        this.random = Objects.requireNonNull(random, "random");
    }

    void hear(CharacterId player, BotOrder order) {
        calls.offer(new Call(player, order));
    }

    void forgetCalls() {
        calls.clear();
    }

    /** @param most combien de bots au plus suivent un même joueur ; à zéro, ils n'écoutent personne */
    void obey(Collection<Bot> bots, int most, Instant now) {
        for (Call call = calls.poll(); call != null; call = calls.poll()) {
            Optional<OnlinePlayer> player = presence.find(call.player());
            if (player.isPresent() && most > 0) {
                obey(call.order(), player.get(), bots, most, now);
            }
        }
    }

    private void obey(BotOrder order, OnlinePlayer player, Collection<Bot> bots, int most, Instant now) {
        CharacterId id = player.character().id();
        List<Bot> already = escortsOf(id, bots);
        if (order.kind() == BotOrder.Kind.LEAVE) {
            already.forEach(bot -> bot.accompany(Optional.empty()));
            return;
        }
        already.forEach(bot -> promise(bot, id, now));
        int level = player.character().level().value();
        List<Bot> closest = bots.stream().filter(bot -> isAvailable(bot, player, now))
                .sorted(Comparator.comparingInt(bot -> Math.abs(levelOf(bot) - level))).toList();
        chosenAmong(closest, order, most - already.size(), already.size()).forEach(bot -> {
            promise(bot, id, now);
            bot.waitUntil(now.plus(seconds(2, 7)));
        });
    }

    /** Un bot par rôle demandé, s'il y en a, puis n'importe qui jusqu'au nombre voulu. */
    private List<Bot> chosenAmong(List<Bot> closest, BotOrder order, int room, int already) {
        List<Bot> chosen = new ArrayList<>();
        for (BotRole role : order.roles()) {
            closest.stream().filter(bot -> !chosen.contains(bot) && roleOf(bot) == role).findFirst().ifPresent(chosen::add);
        }
        int others = order.roles().isEmpty() ? order.count().orElse(Integer.MAX_VALUE) - already
                : order.count().orElse(0) - order.roles().size();
        closest.stream().filter(bot -> !chosen.contains(bot)).limit(Math.max(0, others)).toList().forEach(chosen::add);
        return chosen.stream().limit(Math.max(0, room)).toList();
    }

    /**
     * Un joueur l'invite dans son groupe : il accepte s'il le suit déjà, ou si leurs niveaux sont proches.
     *
     * @return il est entré dans le groupe
     */
    boolean joins(Bot bot, String inviterName, Collection<Bot> bots, int most, Instant now) {
        Optional<OnlinePlayer> inviter = presence.findByName(inviterName);
        if (inviter.isEmpty() || most == 0) {
            return false;
        }
        CharacterId player = inviter.get().character().id();
        boolean suits = isEscorting(bot, player) || bot.escort().isEmpty() && !bot.isStanding()
                && escortsOf(player, bots).size() < most
                && Math.abs(levelOf(bot) - inviter.get().character().level().value()) <= LEVEL_GAP;
        if (!suits) {
            return false;
        }
        relations.joinParty(bot.id());
        if (relations.areTogether(bot.id(), player)) {
            promise(bot, player, now);
            return true;
        }
        return false;
    }

    /** Un joueur l'a appelé en privé, lui et personne d'autre. Faux s'il ne peut pas venir. */
    boolean obeys(Bot bot, CharacterId player, BotOrder order, Collection<Bot> bots, int most, Instant now) {
        boolean his = isEscorting(bot, player);
        if (order.kind() == BotOrder.Kind.LEAVE) {
            if (his) {
                bot.accompany(Optional.empty());
            }
            return his;
        }
        if (!his && (bot.escort().isPresent() || bot.isStanding() || escortsOf(player, bots).size() >= most)) {
            return false;
        }
        promise(bot, player, now);
        return true;
    }

    private void promise(Bot bot, CharacterId player, Instant now) {
        boolean arrived = bot.escort().filter(escort -> escort.player().equals(player) && escort.arrived()).isPresent();
        bot.accompany(Optional.of(new Bot.Escort(player, now.plus(DURATION), arrived,
                relations.areTogether(bot.id(), player))));
    }

    private static boolean isEscorting(Bot bot, CharacterId player) {
        return bot.escort().filter(escort -> escort.player().equals(player)).isPresent();
    }

    private static List<Bot> escortsOf(CharacterId player, Collection<Bot> bots) {
        return bots.stream().filter(bot -> isEscorting(bot, player)).toList();
    }

    private int levelOf(Bot bot) {
        return presence.find(bot.id()).map(found -> found.character().level().value()).orElse(0);
    }

    private BotRole roleOf(Bot bot) {
        return presence.find(bot.id()).map(found -> BotRole.of(found.character().breed())).orElse(BotRole.DAMAGE);
    }

    private boolean isAvailable(Bot bot, OnlinePlayer player, Instant now) {
        return !bot.isStanding() && bot.escort().isEmpty() && !bot.isDueToLeave(now)
                && presence.find(bot.id()).filter(found -> !found.fighting()
                && found.character().level().value() - player.character().level().value() <= LEVEL_GAP
                && !isWatchedByAnother(found, player)).isPresent();
    }

    /** Personne ne doit voir un bot s'évanouir, sauf celui qui l'appelle depuis la même carte. */
    private boolean isWatchedByAnother(OnlinePlayer bot, OnlinePlayer player) {
        return bot.mapId() != player.mapId()
                && presence.playersOn(bot.mapId()).stream().anyMatch(other -> !other.character().id().isBot());
    }

    /**
     * Ce qu'il fait tant qu'il accompagne un joueur, entre deux pas.
     *
     * @return ce qu'il a fait ; {@link Step#LEFT} quand c'est fini
     */
    Step accompany(Bot bot, OnlinePlayer self, BotHabits habits, Instant now) {
        Bot.Escort escort = bot.escort().orElseThrow();
        Optional<OnlinePlayer> found = presence.find(escort.player());
        if (found.isEmpty() || !now.isBefore(escort.until()) || habits.followers() == 0
                || escort.grouped() && !relations.areTogether(bot.id(), escort.player())) {
            return Step.LEFT;
        }
        if (!bot.isReady(now) && !bot.isResting()) {
            return Step.STAYED;
        }
        // Pas le temps de s'asseoir : comme un joueur pressé, il mange un pain.
        if (combats.healthOf(bot.id()) < HEALTHY) {
            combats.recover(bot.id());
        }
        bot.resting(false);
        OnlinePlayer player = found.get();
        bot.waitUntil(now.plus(seconds(1, 3)));
        if (escort.grouped() && dungeons.isInDungeon(player.mapId())) {
            escort = escort.lasting(now.plus(AFTER_DUNGEON));
            bot.accompany(Optional.of(escort));
        }
        if (player.mapId() != self.mapId()) {
            return escort.grouped() || territories.isOpenAir(player.mapId())
                    || climbs.isInside(player.mapId()) ? join(bot, self, player, escort, now) : Step.STAYED;
        }
        if (player.fighting()) {
            fightWith(bot, player);
        } else if (moves.distance(self, player.cellId()) > CLOSE) {
            moves.placeToStand(self.mapId(), cell -> isClose(cell, player)).flatMap(cell -> moves.walkTo(self, cell))
                    .ifPresent(time -> bot.walking(new Bot.Walk(now.plus(time), Optional.empty())));
        }
        return arrived(bot, escort);
    }

    private static Step arrived(Bot bot, Bot.Escort escort) {
        if (escort.arrived()) {
            return Step.STAYED;
        }
        bot.accompany(Optional.of(escort.onceArrived()));
        return Step.ARRIVED;
    }

    private void fightWith(Bot bot, OnlinePlayer player) {
        combats.callOf(player.character().id()).ifPresent(call -> {
            boolean joined = combats.accompany(bot.id(), call);
            bot.helped(joined);
            if (joined) {
                moves.watchman().note(bot.id(), BotAction.Kind.FIGHT, "du joueur qu'il accompagne", "rejoint");
            }
        });
    }

    private Step join(Bot bot, OnlinePlayer self, OnlinePlayer player, Bot.Escort escort, Instant now) {
        if (!escort.arrived()) {
            List<MapPosition> entrances = territories.entrancesOf(player.mapId()).stream()
                    .filter(entrance -> moves.leadsToOneOf(player.mapId(), entrance.cellId(), List.of(player.cellId())))
                    .toList();
            Optional<MapPosition> entrance = entrances.isEmpty() ? placeNear(player)
                    : Optional.of(entrances.get(random.nextInt(entrances.size())));
            return entrance.map(place -> {
                moves.changeMap(self, place);
                return arrived(bot, escort);
            }).orElse(Step.STAYED);
        }
        // Par le même passage que lui s'il est à sa portée ; sinon, comme lui, par un zaap.
        for (Exit door : territories.doorsBetween(self.mapId(), player.mapId()).stream()
                .sorted(Comparator.comparingDouble(exit -> moves.distance(self, exit.cellId()))).toList()) {
            Optional<Duration> time = door.cellId() == self.cellId() ? Optional.of(Duration.ZERO)
                    : moves.walkTo(self, door.cellId());
            if (time.isPresent()) {
                bot.walking(Bot.Walk.then(now.plus(time.get()), arrival -> cross(bot, door)));
                return Step.STAYED;
            }
        }
        placeNear(player).ifPresent(place -> moves.changeMap(self, place));
        return Step.STAYED;
    }

    private void cross(Bot bot, Exit door) {
        presence.find(bot.id()).filter(self -> self.cellId() == door.cellId())
                .ifPresent(self -> moves.changeMap(self, door.arrival()));
    }

    private Optional<MapPosition> placeNear(OnlinePlayer player) {
        return moves.placeToStand(player.mapId(), cell -> isClose(cell, player))
                .or(() -> moves.placeToStand(player.mapId(), cell -> true))
                .map(cell -> new MapPosition(player.mapId(), cell))
                // Une salle si étroite qu'on s'y serre.
                .or(() -> Optional.of(player.character().position()));
    }

    private boolean isClose(int cellId, OnlinePlayer player) {
        return moves.distance(player, cellId) <= CLOSE;
    }

    private Duration seconds(int min, int max) {
        return Duration.ofMillis(random.nextLong(min * 1000L, max * 1000L));
    }

    enum Step {
        STAYED,
        ARRIVED,
        LEFT
    }

    private record Call(CharacterId player, BotOrder order) {
    }
}
