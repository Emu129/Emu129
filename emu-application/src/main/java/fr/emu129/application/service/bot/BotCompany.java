package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.character.CharacterId;

/**
 * Les bots qui se battent à plusieurs : de petites bandes suivent l'un des leurs de carte en carte, et ceux des alentours
 * accourent quand un joueur demande de l'aide.
 */
final class BotCompany {

    private static final int WHOLE = 100;
    private static final int MAX_FOLLOWERS = 2;
    /** Il attend ses compagnons tout proches, sans y passer la journée. */
    private static final int WAITING_CHANCE = 70;
    /** Au-delà, il n'arriverait pas à pied avant le début du combat. */
    private static final int WITHIN_REACH = 2;
    private static final Duration RESCUE_TIME = Duration.ofSeconds(45);

    private final PresenceRegistry presence;
    private final BotCombats combats;
    private final BotStrolls strolls;
    private final BotMoves moves;
    private final RandomGenerator random;

    BotCompany(PresenceRegistry presence, BotCombats combats, BotStrolls strolls, BotMoves moves, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.combats = Objects.requireNonNull(combats, "combats");
        this.strolls = Objects.requireNonNull(strolls, "strolls");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Un bot de son niveau à suivre, parmi ceux qui se battent dans sa zone ; personne s'il préfère jouer seul. */
    Optional<Bot> leaderFor(Bot newcomer, int level, int groupPercent, Collection<Bot> bots) {
        if (newcomer.activity() != BotActivity.FIGHT || random.nextInt(WHOLE) >= groupPercent) {
            return Optional.empty();
        }
        List<Bot> leaders = bots.stream().filter(bot -> bot.activity() == BotActivity.FIGHT && bot.zone() == newcomer.zone()
                        && bot.leader().isEmpty() && bot.escort().isEmpty() && followersOf(bot, bots).size() < MAX_FOLLOWERS)
                .filter(bot -> presence.find(bot.id()).filter(player -> strolls.isAtHome(bot, player)
                        && BotHunts.areClose(level, levelOf(player), false)).isPresent())
                .toList();
        return leaders.isEmpty() ? Optional.empty() : Optional.of(leaders.get(random.nextInt(leaders.size())));
    }

    private static List<Bot> followersOf(Bot leader, Collection<Bot> bots) {
        return bots.stream().filter(bot -> bot.leader().equals(Optional.of(leader.id()))).toList();
    }

    private static int levelOf(OnlinePlayer player) {
        return player.character().level().value();
    }

    /** Il rejoint celui qu'il suit, ou reste près de lui. Faux s'il est libre de ses mouvements. */
    boolean follows(Bot bot, OnlinePlayer player, Map<CharacterId, Bot> bots, Instant now) {
        Optional<OnlinePlayer> leader = bot.leader().filter(bots::containsKey).flatMap(presence::find);
        if (leader.isEmpty() || !strolls.isAtHome(bot, player)) {
            bot.follow(Optional.empty());
            return false;
        }
        bot.waitUntil(now.plus(seconds(2, 6)));
        if (leader.get().mapId() == player.mapId()) {
            return true;
        }
        // En plein combat, il ne bougera pas ; sinon, le chemin se recalcule à chaque carte.
        return strolls.headFor(bot, player, leader.get().mapId(), now);
    }

    /** Un compagnon arrive ou se repose : il l'attend un peu avant de chercher un combat. */
    boolean waits(Bot bot, OnlinePlayer player, Collection<Bot> bots, Instant now) {
        boolean someoneIsClose = followersOf(bot, bots).stream().anyMatch(follower -> follower.isResting()
                || presence.find(follower.id()).filter(found -> !found.fighting() && found.mapId() != player.mapId())
                .filter(found -> strolls.mapsBetween(bot.zone(), found.mapId(), player.mapId()).orElse(Integer.MAX_VALUE)
                        <= WITHIN_REACH).isPresent());
        if (!someoneIsClose || random.nextInt(WHOLE) >= WAITING_CHANCE) {
            return false;
        }
        bot.waitUntil(now.plus(seconds(3, 6)));
        return true;
    }

    /** Ceux de cette carte qui viendraient se battre avec lui. */
    int companionsOf(Bot bot, OnlinePlayer player, Collection<Bot> bots) {
        return (int) followersOf(bot, bots).stream().filter(follower -> !follower.isResting())
                .filter(follower -> presence.find(follower.id()).filter(found -> !found.fighting()
                        && found.mapId() == player.mapId()).isPresent()).count();
    }

    /** Il court vers le combat du joueur qui l'a appelé. Faux si personne ne l'attend. */
    boolean hurries(Bot bot, OnlinePlayer player, Instant now) {
        Optional<Bot.Rescue> rescue = bot.rescue().filter(asked -> now.isBefore(asked.until()));
        if (rescue.isEmpty()) {
            bot.rescues(Optional.empty());
            return false;
        }
        if (rescue.get().mapId() == player.mapId()) {
            bot.waitUntil(now.plus(seconds(1, 3)));
            return true;
        }
        if (strolls.headFor(bot, player, rescue.get().mapId(), now)) {
            return true;
        }
        bot.rescues(Optional.empty());
        return false;
    }

    /** Des joueurs demandent de l'aide : les plus proches y vont, autant qu'il reste de places. */
    void answerPleas(Collection<Bot> bots, Instant now) {
        for (BotCombats.Plea plea : combats.pleas()) {
            long coming = bots.stream().filter(bot -> bot.rescue().filter(asked -> now.isBefore(asked.until())
                    && asked.fightId() == plea.call().fightId()).isPresent()
                    || bot.plannedHelp().filter(help -> help.call().fightId() == plea.call().fightId()).isPresent()).count();
            bots.stream().map(bot -> volunteer(bot, plea, now)).flatMap(Optional::stream)
                    .sorted(Comparator.comparingInt(Volunteer::distance)).limit(Math.max(0, plea.room() - coming))
                    .forEach(volunteer -> send(volunteer, plea, now));
        }
    }

    private Optional<Volunteer> volunteer(Bot bot, BotCombats.Plea plea, Instant now) {
        if (bot.isStanding() || bot.isResting() || bot.escort().isPresent()
                || bot.rescue().isPresent() || bot.plannedHelp().isPresent()
                || bot.activity() == BotActivity.JOB && !bot.isReady(now)) {
            return Optional.empty();
        }
        return presence.find(bot.id()).filter(player -> !player.fighting()
                        && BotHunts.areClose(levelOf(player), plea.call().level(), true)
                        && combats.healthOf(bot.id()) >= BotHunts.FIT_PERCENT)
                .flatMap(player -> strolls.mapsBetween(bot.zone(), player.mapId(), plea.mapId()).stream()
                        .mapToObj(distance -> new Volunteer(bot, player, distance)).findFirst());
    }

    private void send(Volunteer volunteer, BotCombats.Plea plea, Instant now) {
        Bot bot = volunteer.bot();
        if (volunteer.distance() > WITHIN_REACH && !comesCloser(volunteer, plea.mapId())) {
            return;
        }
        bot.rescues(Optional.of(new Bot.Rescue(plea.call().fightId(), plea.mapId(), now.plus(RESCUE_TIME))));
        bot.waitUntil(now.plus(seconds(0, 2)));
    }

    /** Trop loin pour venir à pied, il fait le début du chemin d'un coup, à condition que personne ne le voie. */
    private boolean comesCloser(Volunteer volunteer, int mapId) {
        if (volunteer.bot().walk().isPresent() || isWatched(volunteer.player().mapId())) {
            return false;
        }
        return strolls.placeNextTo(volunteer.bot(), mapId, neighbour -> !isWatched(neighbour)).map(place -> {
            moves.changeMap(volunteer.player(), place);
            return true;
        }).orElse(false);
    }

    private boolean isWatched(int mapId) {
        return presence.playersOn(mapId).stream().anyMatch(player -> !player.character().id().isBot());
    }

    private Duration seconds(int min, int max) {
        return Duration.ofMillis(random.nextLong(min * 1000L, max * 1000L));
    }

    private record Volunteer(Bot bot, OnlinePlayer player, int distance) {
    }
}
