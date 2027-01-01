package fr.emu129.application.service.bot;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.bot.BotStatus;
import fr.emu129.application.port.in.bot.RunBotsUseCase;
import fr.emu129.application.port.out.BotLog;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotOrder;
import fr.emu129.domain.bot.BotPace;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotStallMode;
import fr.emu129.domain.bot.BotTower;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.bot.WeightedChoice;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/**
 * Fait vivre les bots. Un seul fil les anime tous, à chaque battement ; ils arrivent et repartent peu à peu, comme des
 * joueurs, sauf quand l'administrateur les coupe : ils partent alors tous d'un coup.
 */
public final class BotEngine implements RunBotsUseCase {

    /** Le temps visé pour atteindre le nombre demandé. */
    private static final Duration FILLING_TIME = Duration.ofMinutes(2);
    private static final Duration SETTINGS_FRESHNESS = Duration.ofSeconds(30);
    /** Des habitués qui se relaient : deux fois plus de monde que de places. */
    private static final int REGULARS_PER_PLACE = 2;
    private static final int MIN_STAY_MINUTES = 20;
    private static final int MAX_STAY_MINUTES = 90;
    private static final int MIN_MINUTES_BETWEEN_MARKETS = 4;
    private static final int MAX_MINUTES_BETWEEN_MARKETS = 12;

    private final BotSettingsStore settings;
    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final BotRoster roster;
    private final BotFactory factory;
    private final BotTerritories territories;
    private final BotMoves moves;
    private final BotStrolls strolls;
    private final BotHunts hunts;
    private final BotCompany company;
    private final BotEscorts escorts;
    private final BotClimbs climbs;
    private final BotHarvests harvests;
    private final BotStands stands;
    private final BotStalls stalls;
    private final BotTraining training;
    private final BotWardrobe wardrobe;
    private final BotCombats combats;
    private final BotBusiness business;
    private final BotChatter chatter;
    private final BotRelations relations;
    private final BotWatchman watchman;
    private final BotLog log;
    private final Clock clock;
    private final RandomGenerator random;
    private final Map<CharacterId, Bot> bots = new LinkedHashMap<>();
    /** Depuis quand chacun est déconnecté : de quoi lui donner envie de revenir. */
    private final Map<CharacterId, Instant> goneSince = new HashMap<>();
    private final Instant startedAt;
    private Instant nextTurnoverAt = Instant.MIN;
    private boolean running;

    /** @param clock à l'heure du serveur : elle décide des heures creuses */
    public BotEngine(BotSettingsStore settings, BotWorld world, BotRoster roster, BotFactory factory,
                     BotRelations relations, BotCombats combats, BotLabour labour, BotBusiness business,
                     BotStalls stalls, BotChatter chatter, BotWatchman watchman, BotLog log,
                     Clock clock, RandomGenerator random) {
        this.settings = Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(world, "world");
        this.presence = world.presence();
        this.maps = world.maps();
        this.roster = Objects.requireNonNull(roster, "roster");
        this.factory = Objects.requireNonNull(factory, "factory");
        this.training = factory.training();
        this.wardrobe = factory.wardrobe();
        this.combats = Objects.requireNonNull(combats, "combats");
        this.business = Objects.requireNonNull(business, "business");
        this.chatter = Objects.requireNonNull(chatter, "chatter");
        this.relations = Objects.requireNonNull(relations, "relations");
        this.watchman = Objects.requireNonNull(watchman, "watchman");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.startedAt = clock.instant();
        this.random = Objects.requireNonNull(random, "random");
        this.territories = new BotTerritories(maps, world.teleporters(), world.zaaps());
        this.moves = new BotMoves(presence, maps, world.teleporters(), world.populations(), world.characters(),
                watchman, random);
        this.strolls = new BotStrolls(moves, territories, random);
        this.hunts = new BotHunts(combats, moves, strolls, random);
        this.company = new BotCompany(presence, combats, strolls, moves, random);
        this.climbs = new BotClimbs(world, combats, moves, random);
        this.escorts = new BotEscorts(world, combats, relations, moves, territories, climbs, random);
        this.harvests = new BotHarvests(labour, moves, strolls, random);
        this.stalls = Objects.requireNonNull(stalls, "stalls");
        this.stands = new BotStands(stalls, moves, strolls, hunts, random);
    }

    @Override
    public synchronized void tick() {
        Instant now = clock.instant();
        BotSettings current = settings.freshWithin(SETTINGS_FRESHNESS, now);
        watchman.obey(current.watch());
        if (!current.enabled()) {
            if (running) {
                removeAll();
            }
            return;
        }
        if (!running) {
            running = true;
            log.started(target(current));
        }
        roster.stopLearningAt(current.maxLevel());
        climbs.gather(bots.values(), current.habits().towerPercent(), now);
        for (Bot bot : List.copyOf(bots.values())) {
            animate(bot, current, now);
        }
        escorts.obey(bots.values(), current.habits().followers(), now);
        if (current.habits().helpPercent() > 0) {
            company.answerPleas(bots.values(), now);
        }
        chatter.chat(bots.values(), current.habits().talk(), now);
        if (!now.isBefore(nextTurnoverAt)) {
            turnOver(current, now);
        }
    }

    /** Ce qu'un joueur dit à tous ; appelé par le fil du tchat, qui n'attend pas. */
    public void hear(CharacterId speaker, String text) {
        if (!speaker.isBot()) {
            BotOrder.saidToAll(text).ifPresent(order -> escorts.hear(speaker, order));
        }
    }

    @Override
    public synchronized void stop() {
        removeAll();
    }

    /** Toute la population est oubliée, avec ce qu'elle possède ; s'ils sont allumés, d'autres arrivent peu à peu. */
    synchronized void renew() {
        removeAll();
        goneSince.clear();
        roster.forgetEveryone();
    }

    private void removeAll() {
        int removed = bots.size();
        List.copyOf(bots.values()).forEach(this::remove);
        escorts.forgetCalls();
        nextTurnoverAt = Instant.MIN;
        if (running) {
            running = false;
            log.stopped(removed);
        }
    }

    private void animate(Bot bot, BotSettings current, Instant now) {
        try {
            if (bot.isStanding()) {
                if (bot.isDueToLeave(now) || current.habits().stalls() == BotStallMode.OFF || !stalls.isOpen(bot.id())) {
                    remove(bot);
                }
                return;
            }
            Optional<OnlinePlayer> player = presence.find(bot.id());
            if (player.isEmpty()) {
                remove(bot);
                return;
            }
            if (!answer(bot, current, now)) {
                return;
            }
            if (player.get().fighting()) {
                hunts.prepare(bot, now);
                watchman.checkFight(bot.id(), player.get().mapId(), now);
            } else if (bot.wasFighting()) {
                comeBack(bot, player.get(), now);
            } else {
                live(bot, player.get(), current, now);
            }
        } catch (RuntimeException failure) {
            // Un bot qui échoue ne doit priver ni les autres de leur battement, ni les joueurs de leur carte.
            log.failed(bot.name(), failure);
            watchman.failed(bot.id(), "activité " + bot.activity().label(), failure);
            remove(bot);
        }
    }

    private void live(Bot bot, OnlinePlayer player, BotSettings current, Instant now) {
        if (bot.walk().isPresent()) {
            Bot.Walk walk = bot.walk().get();
            if (!now.isBefore(walk.arrivesAt())) {
                strolls.finish(bot, player, now);
                walk.purpose().accept(now);
            }
        } else if (bot.isDueToLeave(now)) {
            remove(bot);
        } else if (bot.escort().isPresent()) {
            escort(bot, player, current, now);
        } else if (bot.climb().isPresent()) {
            climb(bot, player, current.habits(), now);
        } else if (!helps(bot, player, current, now) && bot.isReady(now)
                && !hunts.rest(bot, player, now)) {
            watchman.lookAround(bot.id(), player.mapId(), now);
            if (company.hurries(bot, player, now)) {
                return;
            }
            if (bot.isMarketDay(now)) {
                bot.nextMarketAt(nextMarket(now));
                visitMarket(bot, affairsOf(bot, current.habits()), now);
                return;
            }
            if (company.follows(bot, player, bots, now) || company.waits(bot, player, bots.values(), now)) {
                return;
            }
            switch (bot.activity()) {
                case FIGHT -> hunts.act(bot, player, company.companionsOf(bot, player, bots.values()), now);
                case MERCHANT -> stands.act(bot, player, current.habits().stalls(), now);
                case JOB -> harvests.act(bot, player, now);
                default -> strolls.act(bot, player, now);
            }
        }
    }

    private void climb(Bot bot, OnlinePlayer player, BotHabits habits, Instant now) {
        if (!bot.isReady(now) || habits.towerPercent() > 0
                && climbs.climb(bot, player, bots.values(), habits.helpPercent() > 0, now)) {
            return;
        }
        bot.climbs(Optional.empty());
        if (!strolls.isAtHome(bot, player)) {
            strolls.startingPlace(territories.of(bot.zone())).ifPresent(place -> moves.changeMap(player, place));
        }
    }

    private void escort(Bot bot, OnlinePlayer player, BotSettings current, Instant now) {
        BotEscorts.Step step = escorts.accompany(bot, player, current.habits(), now);
        if (step == BotEscorts.Step.LEFT) {
            remove(bot);
        } else if (step == BotEscorts.Step.ARRIVED) {
            chatter.greet(bot, current.habits().talk());
        }
    }

    private void visitMarket(Bot bot, BotHabits habits, Instant now) {
        long before = kamasOf(bot);
        business.visitMarket(bot.id(), habits, now);
        watchman.note(bot.id(), BotAction.Kind.MARKET, "", before + " kamas avant, " + kamasOf(bot) + " après");
    }

    private long kamasOf(Bot bot) {
        return roster.find(bot.id()).map(profile -> profile.character().kamas().amount()).orElse(0L);
    }

    /** Un marchand garde son butin pour son étal. */
    private static BotHabits affairsOf(Bot bot, BotHabits habits) {
        return bot.activity() == BotActivity.MERCHANT && habits.stalls() != BotStallMode.OFF
                ? habits.trading(false, habits.buying(), habits.dailyPurchases()) : habits;
    }

    /** Au milieu d'une récolte, il ne lâche pas son outil. */
    private boolean helps(Bot bot, OnlinePlayer player, BotSettings current, Instant now) {
        return (bot.activity() != BotActivity.JOB || bot.isReady(now))
                && hunts.help(bot, player, current.habits(), now);
    }

    private Instant nextMarket(Instant now) {
        return now.plusSeconds(60L * random.nextInt(MIN_MINUTES_BETWEEN_MARKETS, MAX_MINUTES_BETWEEN_MARKETS + 1));
    }

    /** Le combat est fini : il retient ce qu'il y a appris, et souffle un peu. */
    private void comeBack(Bot bot, OnlinePlayer player, Instant now) {
        bot.fightOver();
        bot.waitUntil(now.plusSeconds(random.nextInt(2, 8)));
        roster.find(bot.id()).map(profile -> profile.with(player.character())).flatMap(training::train)
                .ifPresent(trained -> {
                    roster.updateAndSave(bot.id(), saved -> trained.character());
                    roster.teach(bot.id(), trained.spellbook());
                    presence.place(player.withCharacter(trained.character()));
                });
        business.unpack(bot.id());
        climbs.fought(bot, now);
    }

    /** Il répond à qui lui écrit et à ce qu'on lui propose, après le temps de lire. Faux s'il vient d'être exclu. */
    private boolean answer(Bot bot, BotSettings current, Instant now) {
        List<BotConnection.Request> requests = new ArrayList<>(bot.connection().takeRequests());
        if (requests.contains(new BotConnection.Request.Expulsion())) {
            remove(bot);
            return false;
        }
        requests.removeIf(request -> {
            if (request instanceof BotConnection.Request.Whisper(CharacterId sender, String text)) {
                boolean obeyed = BotOrder.whispered(text).filter(order -> escorts.obeys(bot, sender, order, bots.values(),
                        current.habits().followers(), now)).isPresent();
                if (!obeyed) {
                    chatter.hear(bot, sender, now);
                }
                return true;
            }
            return false;
        });
        chatter.answer(bot, current.habits().talk(), now);
        if (!requests.isEmpty()) {
            bot.reply().ifPresent(pending -> reply(bot, pending, current, now));
            bot.replyLater(new Bot.Reply(now.plusMillis(random.nextLong(1_000, 3_000)), requests));
        }
        bot.reply().filter(reply -> !now.isBefore(reply.at())).ifPresent(reply -> reply(bot, reply, current, now));
        return true;
    }

    /** Il entre dans le groupe d'un joueur qui lui convient ; tout le reste, il le décline. */
    private void reply(Bot bot, Bot.Reply reply, BotSettings current, Instant now) {
        List<BotConnection.Request> declined = reply.requests().stream()
                .filter(request -> !(request instanceof BotConnection.Request.Party(String inviter))
                        || !escorts.joins(bot, inviter, bots.values(), current.habits().followers(), now)).toList();
        decline(bot, new Bot.Reply(reply.at(), declined));
    }

    private void decline(Bot bot, Bot.Reply reply) {
        bot.replied();
        for (BotConnection.Request request : reply.requests()) {
            if (request instanceof BotConnection.Request.Challenge challenge) {
                relations.refuseChallenge(bot.id(), challenge.challenger());
            } else {
                relations.refuseInvitations(bot.id());
            }
        }
    }

    private void remove(Bot bot) {
        bots.remove(bot.id());
        try {
            if (bot.isStanding()) {
                stalls.close(bot.id());
            }
            bot.reply().ifPresent(pending -> decline(bot, pending));
            relations.refuseInvitations(bot.id());
            relations.leaveParty(bot.id());
            if (presence.find(bot.id()).filter(OnlinePlayer::fighting).isPresent()) {
                combats.abandon(bot.id());
            }
        } catch (RuntimeException failure) {
            log.failed(bot.name(), failure);
            watchman.failed(bot.id(), "départ", failure);
        }
        watchman.left(bot.id());
        moves.disappear(bot.id());
        goneSince.put(bot.id(), clock.instant());
        roster.save(bot.id());
    }

    /** Un bot de plus ou de moins, puis un moment avant le suivant. */
    private void turnOver(BotSettings current, Instant now) {
        int missing = target(current) - bots.size();
        if (missing > 0) {
            welcome(current, now);
        } else if (missing < 0) {
            // Les plus anciens s'en vont d'abord, quand ils ont fini leur combat.
            bots.values().stream().filter(bot -> bot.escort().isEmpty() && presence.find(bot.id())
                    .filter(OnlinePlayer::fighting).isEmpty()).findFirst().ifPresent(this::remove);
        }
        long average = FILLING_TIME.toMillis() / Math.max(1, Math.abs(missing));
        nextTurnoverAt = now.plusMillis(random.nextLong(average / 2, average * 3 / 2 + 1));
    }

    /** Un habitué, ou un nouveau : son niveau décide des régions où il peut aller. */
    private void welcome(BotSettings current, Instant now) {
        BotActivity activity = WeightedChoice.among(current.activities(), random).orElseThrow();
        Optional<BotProfile> regular = regularFor(current, now);
        Level level = regular.map(bot -> bot.character().level()).orElseGet(() -> factory.startingLevel(current));
        BotZone zone = WeightedChoice.among(current.zonesFor(activity, level.value()), random).orElseThrow();
        Optional<MapPosition> place = regular.map(bot -> bot.character().position())
                .filter(left -> territories.of(zone).exits().containsKey(left.mapId()))
                .or(() -> strolls.startingPlace(territories.of(zone)));
        if (place.isEmpty()) {
            return;
        }
        BotProfile profile = regular.map(bot -> wakeUp(bot, current, place.get()))
                .orElseGet(() -> factory.create(current, level, place.get()));
        CharacterId id = profile.character().id();
        roster.shelter(id, strolls.shelterIn(territories.of(zone)));
        BotConnection connection = new BotConnection(id, news -> watchman.hear(id, news));
        int stay = BotPace.of(id).stayOf(random.nextInt(MIN_STAY_MINUTES, MAX_STAY_MINUTES + 1));
        Bot bot = new Bot(id, profile.character().name().value(), connection, zone, activity,
                now.plus(Duration.ofMinutes(stay)),
                now.plusSeconds(random.nextInt(2, 8)));
        bot.nextMarketAt(nextMarket(now));
        Optional<Bot> leader = company.leaderFor(bot, level.value(), current.habits().groupPercent(), bots.values());
        bot.follow(leader.map(Bot::id));
        leader.flatMap(followed -> presence.find(followed.id()))
                .flatMap(followed -> strolls.placeOn(followed.mapId(), territories.of(zone)))
                .ifPresent(near -> roster.update(id, character -> character.movedTo(near)));
        bots.put(id, bot);
        moves.appear(roster.find(id).orElseThrow(), connection);
        business.unpack(id);
        watchman.arrived(id, bot.name(), activity.label());
    }

    /** Il revient reposé ; mieux habillé s'il a grandi et que le serveur s'en charge. */
    private BotProfile wakeUp(BotProfile bot, BotSettings current, MapPosition place) {
        CharacterId id = bot.character().id();
        roster.update(id, character -> character.movedTo(place).withLifeLost(0));
        if (current.growth().geared()) {
            wardrobe.freshen(roster.find(id).orElseThrow(), roster);
        } else {
            BotWardrobe.takeBack(bot, roster);
        }
        return roster.find(id).orElseThrow();
    }

    /** Un habitué, celui qui a le plus envie de revenir ; personne tant qu'ils sont trop peu. */
    private Optional<BotProfile> regularFor(BotSettings current, Instant now) {
        List<BotProfile> regulars = roster.all().stream().filter(bot -> suits(bot.character(), current)).toList();
        if (regulars.size() < target(current) * REGULARS_PER_PLACE) {
            return Optional.empty();
        }
        Map<Long, List<BotProfile>> away = regulars.stream()
                .filter(bot -> !bots.containsKey(bot.character().id()))
                .collect(Collectors.groupingBy(bot -> impatienceOf(bot.character().id(), now)));
        return away.keySet().stream().max(Comparator.naturalOrder()).map(away::get)
                .map(first -> first.get(random.nextInt(first.size())));
    }

    /** Depuis que le serveur tourne : au redémarrage, tous sont partis à la même heure. */
    private long impatienceOf(CharacterId bot, Instant now) {
        Instant left = goneSince.getOrDefault(bot, startedAt);
        return BotPace.of(bot).impatienceAfter(Duration.between(left, now).toSeconds() + 1);
    }

    private static boolean suits(PlayerCharacter bot, BotSettings settings) {
        return settings.breeds().contains(bot.breed()) && bot.level().value() >= settings.minLevel()
                && bot.level().value() <= settings.maxLevel();
    }

    private int target(BotSettings current) {
        return current.enabled() ? current.population().target(realPlayers(), LocalTime.now(clock).getHour()) : 0;
    }

    private int realPlayers() {
        return Math.toIntExact(presence.all().stream().filter(player -> !player.character().id().isBot()).count());
    }

    synchronized BotStatus status() {
        BotSettings current = settings.current();
        List<BotStatus.OnlineBot> online = bots.values().stream()
                .flatMap(bot -> roster.find(bot.id()).stream().map(BotProfile::character).map(character ->
                        new BotStatus.OnlineBot(character, bot.zone(), bot.activity(),
                                maps.findById(character.position().mapId()).map(GameMap::coordinates)
                                        .orElse(MapCoordinates.UNKNOWN),
                                presence.find(bot.id()).filter(OnlinePlayer::fighting).isPresent(), bot.climb().isPresent())))
                .toList();
        return new BotStatus(current.enabled(), target(current), realPlayers(), roster.all().size(), roster.levels(),
                new BotStatus.Economy(roster.all().stream().mapToLong(bot -> bot.character().kamas().amount()).sum(),
                        business.purchasesToday(clock.instant())), online, climbs.tower().map(BotTower::name));
    }
}
