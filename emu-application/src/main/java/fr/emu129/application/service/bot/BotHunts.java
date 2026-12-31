package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.monster.MonsterGroup;

/**
 * Un bot qui se bat : il cherche un groupe à sa mesure, laisse le temps aux joueurs de le rejoindre, et se repose après. Il
 * peut aussi donner un coup de main à un joueur de son niveau.
 */
final class BotHunts {

    private static final int WHOLE = 100;
    /** En dessous de cette part de sa vie, on s'assoit avant de repartir. */
    private static final int FIT_PERCENT = 70;
    /** Entre deux combats, il se promène un peu. */
    private static final int STROLL_CHANCE = 30;
    private static final int MAX_MONSTERS = 5;
    /** Le total des niveaux d'un groupe qu'un personnage seul peut affronter, en pour cent du sien. */
    private static final int GROUP_PERCENT = 130;
    private static final int MIN_LEVEL_GAP = 10;
    private static final int LEVELS_PER_GAP = 4;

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

    /** Il a fini ce qu'il faisait : un combat, une promenade ou un repos ? */
    void act(Bot bot, OnlinePlayer player, Instant now) {
        if (bot.isTravelling() || !strolls.isAtHome(bot, player) || random.nextInt(WHOLE) < STROLL_CHANCE) {
            strolls.act(bot, player, now);
            return;
        }
        bot.waitUntil(now.plus(seconds(3, 12)));
        Optional<MonsterGroup> quarry = moves.monstersOn(player.mapId()).stream()
                .filter(group -> isWithinReach(group, player)).max(Comparator.comparingInt(MonsterGroup::level));
        if (quarry.isEmpty()) {
            strolls.moveOn(bot, player, now);
            return;
        }
        // Le groupe peut s'éloigner entre-temps : il aura marché pour rien. Hors d'atteinte, il cherche ailleurs.
        moves.approach(player, quarry.get().cellId()).ifPresentOrElse(time -> bot.walking(
                Bot.Walk.then(now.plus(time), arrival -> engage(bot, quarry.get()))),
                () -> strolls.moveOn(bot, player, now));
    }

    private void engage(Bot bot, MonsterGroup group) {
        boolean engaged = combats.engage(bot.id());
        moves.watchman().note(bot.id(), BotAction.Kind.FIGHT, "groupe de niveau " + group.level(),
                engaged ? "engagé" : "parti entre-temps");
    }

    private boolean isWithinReach(MonsterGroup group, OnlinePlayer player) {
        int level = player.character().level().value();
        return group.members().size() <= MAX_MONSTERS && !group.temporary() && !group.motionless()
                && group.members().stream().allMatch(member -> member.level() <= level + level / MIN_LEVEL_GAP + 1)
                && group.level() * WHOLE <= Math.max(level, MIN_LEVEL_GAP) * GROUP_PERCENT
                && !combats.isCoveted(player.mapId(), group);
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

    /** @return il rejoint un joueur à l'instant */
    boolean help(Bot bot, OnlinePlayer player, int helpPercent, Instant now) {
        if (bot.plannedHelp().isPresent()) {
            Bot.Help planned = bot.plannedHelp().get();
            if (now.isBefore(planned.at())) {
                return false;
            }
            boolean joined = combats.join(bot.id(), planned.call());
            bot.helped(joined);
            moves.watchman().note(bot.id(), BotAction.Kind.FIGHT, "d'un joueur", joined ? "rejoint" : "trop tard");
            return joined;
        }
        if (helpPercent > 0 && !bot.isResting()) {
            unansweredCall(bot, player).ifPresent(call -> {
                bot.heard(call);
                if (random.nextInt(WHOLE) < helpPercent && combats.healthOf(bot.id()) >= FIT_PERCENT) {
                    bot.helpLater(new Bot.Help(now.plus(seconds(2, 9)), call));
                }
            });
        }
        return false;
    }

    private Optional<BotCombats.Call> unansweredCall(Bot bot, OnlinePlayer player) {
        int level = player.character().level().value();
        List<BotCombats.Call> calls = combats.callsOn(player.mapId());
        return calls.stream().filter(call -> !bot.hasHeard(call)).filter(call ->
                Math.abs(call.level() - level) <= Math.max(MIN_LEVEL_GAP, level / LEVELS_PER_GAP)).findFirst();
    }

    private Duration seconds(int min, int max) {
        return Duration.ofMillis(random.nextLong(min * 1000L, max * 1000L));
    }
}
