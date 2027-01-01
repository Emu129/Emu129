package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotTower;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.SummonedMonster;

/**
 * Les bots à l'assaut de la tour de ce serveur : une part d'entre eux y passe un moment, chacun à l'étage où il en est. Ils
 * s'y attendent pour attaquer à plusieurs, et vont d'abord se battre aux côtés des joueurs qui s'y trouvent.
 */
final class BotClimbs {

    private static final int WHOLE = 100;
    private static final Duration LONGEST_VISIT = Duration.ofMinutes(45);
    /** À force de perdre au même étage, il va voir ailleurs. */
    private static final int MOST_DEFEATS = 3;
    /** Avec eux, un joueur complète une équipe de saison. */
    static final int BAND = 3;
    /** Il attend des compagnons avant d'attaquer avec ceux qui sont là. */
    private static final Duration PATIENCE = Duration.ofSeconds(40);
    /** Un joueur est dans la salle : il lui laisse le temps de lancer le combat. */
    private static final Duration COURTESY = Duration.ofMinutes(2);
    /** Trop faibles pour cet étage, ils n'y restent pas. */
    private static final Duration LONGEST_WAIT = Duration.ofMinutes(4);
    /** Ils tentent leur chance dès que la somme de leurs niveaux atteint cette part de celle des champions, en pour cent. */
    private static final int COURAGE_PERCENT = 50;
    /** Combien on en regarde à la fois pour trouver un volontaire. */
    private static final int ASKED = 5;
    private static final int HEALTHY = 100;

    private final Supplier<Optional<BotTower>> tower;
    private final PresenceRegistry presence;
    private final BotCombats combats;
    private final BotMoves moves;
    private final RandomGenerator random;
    private Instant nextDepartureAt = Instant.MIN;

    BotClimbs(BotWorld world, BotCombats combats, BotMoves moves, RandomGenerator random) {
        this.tower = world.tower();
        this.presence = world.presence();
        this.combats = Objects.requireNonNull(combats, "combats");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.random = Objects.requireNonNull(random, "random");
    }

    Optional<BotTower> tower() {
        return tower.get();
    }

    boolean isInside(int mapId) {
        return tower.get().filter(found -> found.holds(mapId)).isPresent();
    }

    /** S'il en manque à la tour, un de ceux que personne ne regarde y part. */
    void gather(Collection<Bot> bots, int percent, Instant now) {
        if (percent == 0 || now.isBefore(nextDepartureAt) || tower.get().isEmpty()) {
            return;
        }
        nextDepartureAt = now.plus(seconds(3, 10));
        List<BotTower.Floor> floors = tower.get().get().openFloors();
        long climbing = bots.stream().filter(bot -> bot.climb().isPresent()).count();
        if (floors.isEmpty() || climbing >= Math.ceilDiv(bots.size() * percent, WHOLE)) {
            return;
        }
        List<Bot> candidates = new ArrayList<>(bots.stream().filter(bot -> isFree(bot, now)).toList());
        Collections.shuffle(candidates, random);
        candidates.stream().limit(ASKED).filter(bot -> floorFor(bot, floors, bots).isPresent()).findFirst()
                .ifPresent(bot -> {
                    bot.follow(Optional.empty());
                    bot.climbs(Optional.of(new Bot.Climb(now.plus(LONGEST_VISIT), OptionalInt.empty(), now, 0)));
                });
    }

    private boolean isFree(Bot bot, Instant now) {
        return bot.climb().isEmpty() && !bot.isStanding() && bot.escort().isEmpty() && bot.rescue().isEmpty()
                && bot.plannedHelp().isEmpty() && bot.isReady(now) && !bot.isDueToLeave(now)
                && presence.find(bot.id()).filter(player -> !player.fighting() && !hasPlayers(player.mapId())).isPresent();
    }

    /** Là où un joueur se bat ou s'apprête à le faire d'abord, sinon à son premier étage à gagner s'il en a la force. */
    private Optional<BotTower.Floor> floorFor(Bot bot, List<BotTower.Floor> floors, Collection<Bot> bots) {
        Optional<BotTower.Floor> busy = floors.stream()
                .filter(floor -> !floor.isPlayedAlone() && hasPlayers(floor.entrance().mapId()))
                .filter(floor -> bots.stream().filter(other -> other != bot && isAt(other, floor)).count() < BAND)
                .findFirst();
        if (busy.isPresent()) {
            return busy;
        }
        Set<Integer> beaten = tower.get().orElseThrow().beatenBy(bot.id());
        return floors.stream().filter(floor -> !beaten.contains(floor.number())).findFirst()
                .filter(floor -> floor.isPlayedAlone() || dares(levelOf(bot) * BAND, floor));
    }

    private static boolean isAt(Bot bot, BotTower.Floor floor) {
        return bot.climb().filter(climb -> climb.floor().equals(OptionalInt.of(floor.number()))).isPresent();
    }

    private boolean dares(int levels, BotTower.Floor floor) {
        return levels * WHOLE >= combats.levelOf(floor.champions()) * COURAGE_PERCENT;
    }

    private boolean hasPlayers(int mapId) {
        return presence.playersOn(mapId).stream().anyMatch(player -> !player.character().id().isBot());
    }

    private int levelOf(Bot bot) {
        return presence.find(bot.id()).map(player -> player.character().level().value()).orElse(0);
    }

    /**
     * Ce qu'il fait dans la tour, entre deux pas.
     *
     * @param helps il entre dans les combats des joueurs
     * @return faux s'il n'a plus rien à y faire : il rentre chez lui
     */
    boolean climb(Bot bot, OnlinePlayer player, Collection<Bot> bots, boolean helps, Instant now) {
        Bot.Climb climb = bot.climb().orElseThrow();
        Optional<BotTower.Floor> wanted = now.isAfter(climb.until()) || climb.defeats() >= MOST_DEFEATS
                || tower.get().isEmpty() ? Optional.empty()
                : floorFor(bot, tower.get().get().openFloors(), bots);
        if (wanted.isEmpty()) {
            return false;
        }
        BotTower.Floor floor = wanted.get();
        bot.waitUntil(now.plus(seconds(1, 4)));
        if (player.mapId() != floor.entrance().mapId()) {
            moves.changeMap(player, floor.entrance());
            tower.get().get().begin(bot.id(), floor.number());
            bot.climbs(Optional.of(climb.at(floor.number(), now)));
            return true;
        }
        if (floor.isPlayedAlone()) {
            if (now.isAfter(climb.since().plus(seconds(4, 15)))) {
                relive(bot, player, floor);
            }
            return true;
        }
        return answers(bot, player, helps) || rests(bot) || attacks(bot, player, floor, bots, now);
    }

    /** Un souvenir se revit ailleurs, dans le rôle d'un autre ; le combat ramène ensuite dans la salle. */
    private void relive(Bot bot, OnlinePlayer player, BotTower.Floor floor) {
        moves.changeMap(player, floor.champions().scene().orElseThrow().place());
        note(bot, floor, combats.challenge(bot.id(), floor.champions()));
    }

    private void note(Bot bot, BotTower.Floor floor, boolean engaged) {
        moves.watchman().note(bot.id(), BotAction.Kind.FIGHT, "étage " + floor.number() + " de la tour",
                engaged ? "engagé" : "refusé");
        if (!engaged) {
            bot.climbs(bot.climb().map(Bot.Climb::afterDefeat));
        }
    }

    private boolean answers(Bot bot, OnlinePlayer player, boolean helps) {
        Optional<BotCombats.Call> call = combats.callsOn(player.mapId()).stream().filter(open -> helps || open.isFromBot())
                .min(Comparator.comparing(BotCombats.Call::isFromBot));
        if (call.isEmpty()) {
            return false;
        }
        heal(bot);
        boolean joined = combats.join(bot.id(), call.get());
        bot.helped(joined);
        return joined;
    }

    /** Entre deux combats, il mange un pain plutôt que de s'asseoir : la salle est petite. */
    private boolean rests(Bot bot) {
        if (combats.healthOf(bot.id()) >= HEALTHY) {
            return false;
        }
        heal(bot);
        return true;
    }

    private void heal(Bot bot) {
        if (combats.healthOf(bot.id()) < HEALTHY) {
            combats.recover(bot.id());
        }
        bot.resting(false);
    }

    /** Le premier arrivé lance le combat, une fois la bande au complet ou sa patience à bout. */
    private boolean attacks(Bot bot, OnlinePlayer player, BotTower.Floor floor, Collection<Bot> bots, Instant now) {
        List<Bot> band = bots.stream().filter(other -> isAt(other, floor))
                .filter(other -> presence.find(other.id()).filter(found -> !found.fighting()
                        && found.mapId() == player.mapId()).isPresent())
                .sorted(Comparator.comparing(other -> other.climb().orElseThrow().since())).limit(BAND).toList();
        Duration waited = Duration.between(bot.climb().orElseThrow().since(), now);
        boolean withPlayers = hasPlayers(player.mapId());
        if (band.isEmpty() || band.getFirst() != bot || withPlayers && waited.compareTo(COURTESY) < 0
                || band.size() < BAND && waited.compareTo(PATIENCE) < 0) {
            return true;
        }
        if (!dares(band.stream().mapToInt(this::levelOf).sum(), floor)) {
            return withPlayers || waited.compareTo(LONGEST_WAIT) < 0;
        }
        moves.monstersOn(player.mapId()).stream().filter(group -> isMadeOf(group, floor)).findFirst().ifPresentOrElse(
                group -> moves.approach(player, group.cellId()).ifPresent(time -> bot.walking(Bot.Walk.then(now.plus(time),
                        arrival -> note(bot, floor, combats.engage(bot.id()))))),
                () -> note(bot, floor, combats.challenge(bot.id(), floor.champions())));
        return true;
    }

    private static boolean isMadeOf(MonsterGroup group, BotTower.Floor floor) {
        return group.members().stream().map(member -> member.monster().id()).sorted().toList().equals(
                floor.champions().monsters().stream().map(SummonedMonster::monsterId).sorted().toList());
    }

    /** Le combat est fini : l'étage est gagné, ou il faudra recommencer. */
    void fought(Bot bot, Instant now) {
        bot.climb().ifPresent(climb -> {
            boolean beaten = climb.floor().isPresent() && tower.get()
                    .filter(found -> found.beatenBy(bot.id()).contains(climb.floor().getAsInt())).isPresent();
            bot.climbs(Optional.of((beaten ? climb : climb.afterDefeat()).waitingFrom(now)));
        });
    }

    private Duration seconds(int min, int max) {
        return Duration.ofMillis(random.nextLong(min * 1000L, max * 1000L));
    }
}
