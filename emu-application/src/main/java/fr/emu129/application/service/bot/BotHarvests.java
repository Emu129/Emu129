package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.bot.BotAction;

/** Un bot au travail : il va d'une ressource à l'autre, et change de carte quand il n'y a plus rien pour lui. */
final class BotHarvests {

    private static final int WHOLE = 100;
    private static final int STROLL_CHANCE = 10;
    private static final int TRIES = 4;

    private final BotLabour labour;
    private final BotMoves moves;
    private final BotStrolls strolls;
    private final RandomGenerator random;

    BotHarvests(BotLabour labour, BotMoves moves, BotStrolls strolls, RandomGenerator random) {
        this.labour = Objects.requireNonNull(labour, "labour");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.strolls = Objects.requireNonNull(strolls, "strolls");
        this.random = Objects.requireNonNull(random, "random");
    }

    void act(Bot bot, OnlinePlayer player, Instant now) {
        if (bot.isTravelling() || !strolls.isAtHome(bot, player) || random.nextInt(WHOLE) < STROLL_CHANCE) {
            strolls.act(bot, player, now);
            return;
        }
        labour.learnTrade(bot.id(), strolls.mapsOf(bot));
        for (BotLabour.Spot spot : labour.workAround(player).stream().limit(TRIES).toList()) {
            Optional<Duration> time = moves.approach(player, spot.cellId());
            if (time.isPresent()) {
                bot.walking(Bot.Walk.then(now.plus(time.get()), arrival -> harvest(bot, spot, arrival)));
                return;
            }
        }
        bot.waitUntil(now.plus(pause()));
        strolls.moveOn(bot, player, now);
    }

    private void harvest(Bot bot, BotLabour.Spot spot, Instant now) {
        Duration work = labour.harvest(bot.id(), spot);
        moves.watchman().note(bot.id(), BotAction.Kind.HARVEST, "cellule " + spot.cellId(),
                work.isZero() ? "devancé" : "récolté");
        bot.waitUntil(now.plus(work).plus(pause()));
    }

    private Duration pause() {
        return Duration.ofMillis(random.nextLong(800, 4_000));
    }
}
