package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.bot.BotStallMode;
import fr.emu129.domain.bot.BotZone;

/**
 * Un marchand part à la chasse tant que son sac est vide, puis va tenir son étal en ville, près d'un zaap, jusqu'à son départ.
 */
final class BotStands {

    private static final Set<BotZone> CITIES = Set.of(BotZone.ASTRUB, BotZone.BONTA, BotZone.BRAKMAR);

    private final BotStalls stalls;
    private final BotMoves moves;
    private final BotStrolls strolls;
    private final BotHunts hunts;
    private final RandomGenerator random;

    BotStands(BotStalls stalls, BotMoves moves, BotStrolls strolls, BotHunts hunts, RandomGenerator random) {
        this.stalls = Objects.requireNonNull(stalls, "stalls");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.strolls = Objects.requireNonNull(strolls, "strolls");
        this.hunts = Objects.requireNonNull(hunts, "hunts");
        this.random = Objects.requireNonNull(random, "random");
    }

    void act(Bot bot, OnlinePlayer player, BotStallMode mode, Instant now) {
        if (mode == BotStallMode.OFF || !CITIES.contains(bot.zone()) || !stalls.hasGoods(bot.id())) {
            hunts.act(bot, player, 0, now);
            return;
        }
        if (strolls.isAtHome(bot, player) && strolls.isNearZaap(bot, player) && stalls.hasRoomOn(player.mapId())) {
            Optional<Duration> time = moves.placeToStand(player.mapId(), cell -> true)
                    .flatMap(cell -> moves.walkTo(player, cell));
            if (time.isPresent()) {
                bot.travel(0);
                bot.walking(Bot.Walk.then(now.plus(time.get()), arrival -> settle(bot, player.mapId(), arrival)));
                return;
            }
        }
        strolls.act(bot, player, now);
    }

    private void settle(Bot bot, int mapId, Instant now) {
        // Un autre a pu prendre la dernière place pendant qu'il marchait.
        if (stalls.hasRoomOn(mapId) && stalls.open(bot.id(), now)) {
            bot.keepsStall();
            moves.disappear(bot.id());
            stalls.show(bot.id());
        } else {
            bot.waitUntil(now.plusSeconds(random.nextInt(20, 60)));
        }
    }
}
