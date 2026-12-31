package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.monster.MonsterGroup;

/**
 * Un bot qui se bat : il cherche un groupe à sa mesure, laisse le temps aux joueurs de le rejoindre, et se repose après. Il
 * peut aussi donner un coup de main à un joueur ou à un bot de son niveau.
 */
final class BotHunts {

    private static final int WHOLE = 100;
    /** En dessous de cette part de sa vie, on s'assoit avant de repartir. */
    static final int FIT_PERCENT = 70;
    /** Entre deux combats, il se promène un peu. */
    private static final int STROLL_CHANCE = 30;
    private static final int MAX_MONSTERS = 5;
    /** Le total des niveaux d'un groupe qu'un personnage seul peut affronter, en pour cent du sien. */
    private static final int GROUP_PERCENT = 130;
    /** Ce que chaque compagnon ajoute à la force de son meneur, en pour cent. */
    private static final int COMPANION_PERCENT = 60;
    private static final int MIN_LEVEL_GAP = 10;
    private static final int LEVELS_PER_GAP = 4;
    /** On vient de plus loin, en niveaux aussi, aider qui le demande. */
    private static final int URGENT_LEVEL_GAP = 20;

    /** Il hésite entre les coins les plus proches, pour ne pas y retrouver tout le monde. */
    private static final int KNOWN_GROUNDS = 6;

    private final BotCombats combats;
    private final BotMoves moves;
    private final BotStrolls strolls;
    private final RandomGenerator random;

    BotHunts(BotCombats combats, BotMoves moves, BotStrolls strolls, RandomGenerator random) {
        this.combats = Objects.requireNonNull(combats, "combats");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.strolls = Objects.requireNonNull(strolls, "strolls");
        this.random = Objects.requireNonNull(random, "random");
    }

    static boolean areClose(int level, int other, boolean urgent) {
        return Math.abs(level - other) <= Math.max(urgent ? URGENT_LEVEL_GAP : MIN_LEVEL_GAP, level / LEVELS_PER_GAP);
    }

    /**
     * Il a fini ce qu'il faisait : un combat, une promenade ou un repos ?
     *
     * @param companions ceux qui se battront avec lui
     */
    void act(Bot bot, OnlinePlayer player, int companions, Instant now) {
        if (bot.isTravelling() || !strolls.isAtHome(bot, player) || random.nextInt(WHOLE) < STROLL_CHANCE) {
            strolls.act(bot, player, now);
            return;
        }
        bot.waitUntil(now.plus(seconds(3, 12)));
        Optional<MonsterGroup> quarry = quarryOn(player.mapId(), player, companions)
                .max(Comparator.comparingInt(MonsterGroup::level));
        if (quarry.isEmpty()) {
            seekMonsters(bot, player, companions, now);
            return;
        }
        bot.huntsOn(OptionalInt.empty());
        // Le groupe peut s'éloigner entre-temps : il aura marché pour rien. Hors d'atteinte, il cherche ailleurs.
        moves.approach(player, quarry.get().cellId()).ifPresentOrElse(time -> bot.walking(
                Bot.Walk.then(now.plus(time), arrival -> engage(bot, quarry.get()))),
                () -> strolls.moveOn(bot, player, now));
    }

    private Stream<MonsterGroup> quarryOn(int mapId, OnlinePlayer player, int companions) {
        return moves.monstersOn(mapId).stream().filter(group -> isWithinReach(mapId, group, player, companions));
    }

    /** Un joueur connaît les bons coins : il va droit vers l'un des plus proches, et en change si d'autres l'ont vidé. */
    private void seekMonsters(Bot bot, OnlinePlayer player, int companions, Instant now) {
        OptionalInt known = bot.huntingGround();
        if (known.isEmpty() || known.getAsInt() == player.mapId()
                || quarryOn(known.getAsInt(), player, companions).findAny().isEmpty()) {
            List<Integer> grounds = strolls.mapsAround(bot, player).stream()
                    .filter(mapId -> quarryOn(mapId, player, companions).findAny().isPresent())
                    .limit(KNOWN_GROUNDS).toList();
            bot.huntsOn(grounds.isEmpty() ? OptionalInt.empty()
                    : OptionalInt.of(grounds.get(random.nextInt(grounds.size()))));
        }
        if (bot.huntingGround().isEmpty() || !strolls.headFor(bot, player, bot.huntingGround().getAsInt(), now)) {
            bot.huntsOn(OptionalInt.empty());
            strolls.moveOn(bot, player, now);
        }
    }

    private void engage(Bot bot, MonsterGroup group) {
        boolean engaged = combats.engage(bot.id());
        moves.watchman().note(bot.id(), BotAction.Kind.FIGHT, "groupe de niveau " + group.level(),
                engaged ? "engagé" : "parti entre-temps");
    }

    private boolean isWithinReach(int mapId, MonsterGroup group, OnlinePlayer player, int companions) {
        int level = player.character().level().value();
        return group.members().size() <= MAX_MONSTERS + companions && !group.temporary() && !group.motionless()
                && group.members().stream().allMatch(member -> member.level() <= level + level / MIN_LEVEL_GAP + 1)
                && group.level() * WHOLE <= Math.max(level, MIN_LEVEL_GAP) * GROUP_PERCENT
                        * (WHOLE + companions * COMPANION_PERCENT) / WHOLE
                && !combats.isCoveted(mapId, group);
    }

    /** En placement, il attend un moment : des joueurs peuvent vouloir le rejoindre. */
    void prepare(Bot bot, Instant now) {
        if (bot.readyAt().isEmpty()) {
            bot.fighting(now.plus(bot.isHelping() ? seconds(3, 7) : seconds(20, 35)));
        } else if (!now.isBefore(bot.readyAt().get())) {
            combats.ready(bot.id());
            // Le combat commence de lui-même au bout du temps de placement : inutile d'insister.
            bot.fighting(Instant.MAX);
        }
    }

    /** Assez blessé pour s'asseoir ; au bout de son repos, il a retrouvé toute sa vie. */
    boolean rest(Bot bot, OnlinePlayer player, Instant now) {
        if (bot.isResting()) {
            combats.recover(bot.id());
            bot.resting(false);
            return false;
        }
        int health = combats.healthOf(bot.id());
        if (health >= FIT_PERCENT) {
            return false;
        }
        bot.resting(true);
        strolls.sit(player);
        bot.waitUntil(now.plusSeconds(20L + WHOLE - health));
        return true;
    }

    /** @return il rejoint un combat à l'instant */
    boolean help(Bot bot, OnlinePlayer player, BotHabits habits, Instant now) {
        if (bot.plannedHelp().isPresent()) {
            Bot.Help planned = bot.plannedHelp().get();
            if (now.isBefore(planned.at())) {
                return false;
            }
            boolean joined = combats.join(bot.id(), planned.call());
            bot.helped(joined);
            moves.watchman().note(bot.id(), BotAction.Kind.FIGHT, planned.call().isFromBot() ? "d'un bot" : "d'un joueur",
                    joined ? "rejoint" : "trop tard");
            return joined;
        }
        if (!bot.isResting()) {
            unansweredCall(bot, player).ifPresent(call -> {
                bot.heard(call);
                if (random.nextInt(WHOLE) < chanceToJoin(bot, call, habits) && combats.healthOf(bot.id()) >= FIT_PERCENT) {
                    bot.helpLater(new Bot.Help(now.plus(call.urgent() ? seconds(1, 4) : seconds(2, 9)), call));
                }
            });
        }
        return false;
    }

    private static int chanceToJoin(Bot bot, BotCombats.Call call, BotHabits habits) {
        if (!call.isFromBot()) {
            return call.urgent() && habits.helpPercent() > 0 ? WHOLE : habits.helpPercent();
        }
        if (bot.activity() != BotActivity.FIGHT) {
            return 0;
        }
        return bot.leader().filter(leader -> leader.value() == call.leaderId()).isPresent() ? WHOLE : habits.groupPercent();
    }

    /** Un joueur qui demande de l'aide d'abord, puis les autres joueurs, puis les bots. */
    private Optional<BotCombats.Call> unansweredCall(Bot bot, OnlinePlayer player) {
        int level = player.character().level().value();
        return combats.callsOn(player.mapId()).stream().filter(call -> !bot.hasHeard(call))
                .filter(call -> areClose(level, call.level(), call.urgent()))
                .min(Comparator.comparing(BotCombats.Call::isFromBot).thenComparing(call -> !call.urgent()));
    }

    private Duration seconds(int min, int max) {
        return Duration.ofMillis(random.nextLong(min * 1000L, max * 1000L));
    }
}
