package fr.emu129.application.service.fight;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Defeats;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.conquest.ZoneBonus;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.guild.GuildExperience;
import fr.emu129.application.service.hunt.HuntSpoils;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.mount.MountHunt;
import fr.emu129.application.service.mount.RiderExperience;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.ai.MonsterAi;
import fr.emu129.domain.ai.core.AiStep;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightFormulas;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlacement;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightRates;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.fight.challenge.ChallengeUpdate;
import fr.emu129.domain.fight.challenge.FightChallenges;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

/**
 * Combats d'un joueur contre un groupe de monstres : engagement, placement, tours et déplacements, fin du
 * combat, sorts (portée, ligne de vue, zones, dégâts, soins, coups critiques) et tacle. Les monstres jouent
 * leur tour seuls ; une victoire rapporte expérience, kamas et objets, et les monstres vaincus réapparaissent
 * peu après.
 *
 * <p>Chaque combat n'est touché que par un fil à la fois (verrou sur le combat) : les demandes des joueurs et
 * les minuteurs peuvent arriver en même temps.
 */
public final class FightService implements FightUseCase {

    /** Temps de placement, comme sur les serveurs officiels. */
    public static final Duration PLACEMENT_TIME = Duration.ofSeconds(45);
    /** Temps d'un tour de joueur. */
    public static final Duration TURN_TIME = Duration.ofSeconds(30);
    /** Un monstre rend la main après ce court délai, plus le temps de montrer ce qu'il a fait. */
    public static final Duration MONSTER_TURN_TIME = Duration.ofMillis(800);
    /** Temps laissé au client pour montrer un sort de monstre. */
    static final Duration MONSTER_CAST_TIME = Duration.ofMillis(1500);
    /** Temps laissé au client pour montrer un pas de monstre. */
    static final Duration MONSTER_STEP_TIME = Duration.ofMillis(300);
    /** Des monstres reviennent sur la carte ce temps après leur défaite. */
    public static final Duration RESPAWN_TIME = Duration.ofSeconds(30);
    /** Challenges tirés pour un combat contre des monstres. */
    static final int CHALLENGES_PER_FIGHT = 1;
    /** Cellules de placement générées par équipe, pour une carte qui n'en a pas. */
    static final int GENERATED_PLACES_PER_TEAM = 8;
    private static final int PERCENT = 100;
    /** Acteur du groupe qu'un PNJ lance contre un joueur, hors des numéros des habitants de la carte. */
    private static final int SUMMONED_GROUP_ACTOR_ID = -100_000;
    /** Tours qu'un joueur déconnecté peut manquer avant d'être compté hors de combat. */
    static final int MAX_MISSED_TURNS = 20;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final CombatDataRepository combatData;
    private final MonsterRepository monsters;
    private final Inventories inventories;
    private final Lives lives;
    private final Progressions progressions;
    private final Gifts gifts;
    private final Defeats defeats;
    private final FightScheduler scheduler;
    private final Optional<Dungeons> dungeons;
    private final Clock clock;
    private final RandomGenerator random;
    private final FighterFactory fighterFactory;
    private final FightSpoils spoils;
    private final HonourSpoils honour;
    private final FightSpectators spectators;
    private final TaxCollectorSieges sieges;
    private final PrismSieges prismSieges;
    private final MonsterAggressions aggressions;
    /** Ce joueur peut attaquer cette espèce de monstre. */
    private volatile BiPredicate<CharacterId, Integer> mayAttack = (characterId, monsterId) -> true;
    private final Sentries sentries;
    private final TeamOptions teamOptions;
    private final Knights knights;
    private final List<Consumer<CharacterId>> defeatListeners = new CopyOnWriteArrayList<>();
    private volatile Captures captures = (fight, loser, sentTo) -> sentTo;
    private volatile TrialSource trialSource = (monsterId, players) -> Map.of();
    private final List<Consumer<CharacterId>> returnListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<CharacterId>> participationListeners = new CopyOnWriteArrayList<>();
    private final MonsterAi monsterAi = new MonsterAi();
    private final AtomicInteger nextFightId = new AtomicInteger(1);
    private final Map<CharacterId, RunningFight> fightsByCharacter = new ConcurrentHashMap<>();
    /** Défis en attente de réponse : qui défie qui. */
    private final Map<CharacterId, CharacterId> challenges = new ConcurrentHashMap<>();

    /** @param dungeons salles de donjon, où une victoire fait passer à la suivante ; vide sans donjons */
    public FightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                        CombatDataRepository combatData, MonsterRepository monsters, Inventories inventories,
                        SpellbookRepository spellbooks, Lives lives, Progressions progressions, Gifts gifts,
                        Defeats defeats, Allegiances allegiances, FightScheduler scheduler,
                        Optional<Dungeons> dungeons, Clock clock, RandomGenerator random) {
        this(presence, maps, populations, combatData, monsters, inventories, spellbooks, lives, progressions, gifts,
                defeats, allegiances, scheduler, dungeons, clock, random, RiderExperience.NONE,
                FightRates.CLASSIC);
    }

    /**
     * @param dungeons        salles de donjon, où une victoire fait passer à la suivante ; vide sans donjons
     * @param riderExperience part de l'expérience des vainqueurs que prend la dragodinde qu'ils chevauchent
     * @param rates           multiplicateurs du serveur sur le gain des combats
     */
    public FightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                        CombatDataRepository combatData, MonsterRepository monsters, Inventories inventories,
                        SpellbookRepository spellbooks, Lives lives, Progressions progressions, Gifts gifts,
                        Defeats defeats, Allegiances allegiances, FightScheduler scheduler,
                        Optional<Dungeons> dungeons, Clock clock, RandomGenerator random,
                        RiderExperience riderExperience, FightRates rates) {
        this.honour = new HonourSpoils(allegiances);
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.combatData = Objects.requireNonNull(combatData, "combatData");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.defeats = Objects.requireNonNull(defeats, "defeats");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
        fighterFactory = new FighterFactory(combatData, monsters, inventories, spellbooks);
        this.spoils = new FightSpoils(presence, combatData, inventories, progressions, gifts, riderExperience, random,
                rates);
        spectators = new FightSpectators(presence, fightsByCharacter);
        Sieges.Tools siegeTools = new Sieges.Tools(this, presence, maps, fighterFactory, scheduler, clock,
                new ConcurrentHashMap<>());
        sieges = new TaxCollectorSieges(siegeTools);
        prismSieges = new PrismSieges(siegeTools, honour);
        aggressions = new MonsterAggressions(monsters, populations, allegiances);
        sentries = new Sentries(presence, maps, allegiances);
        knights = new Knights(maps, monsters, fighterFactory);
        teamOptions = new TeamOptions(presence);
    }

    /** Ceux qui regardent les combats. */
    public FightSpectators spectators() {
        return spectators;
    }

    /** Les monstres qui attaquent d'eux-mêmes. */
    public MonsterAggressions aggressions() {
        return aggressions;
    }

    /** Les joueurs qui attaquent d'eux-mêmes les ennemis qui s'approchent. */
    public Sentries sentries() {
        return sentries;
    }

    /** Les attaques de percepteurs. */
    public TaxCollectorSieges sieges() {
        return sieges;
    }

    /** Les attaques de prismes. */
    public PrismSieges prismSieges() {
        return prismSieges;
    }

    /** Appelle listener pour chaque joueur qui perd un combat ou l'abandonne, sauf un défi. */
    public void onFightLost(Consumer<CharacterId> listener) {
        defeatListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Appelle listener pour chaque joueur qui finit un combat, gagné, perdu ou abandonné, sauf un défi. */
    public void onFightFought(Consumer<CharacterId> listener) {
        participationListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Appelle listener pour chaque joueur revenu sur sa carte après un combat, quel qu'il soit. */
    public void onBackOnMap(Consumer<CharacterId> listener) {
        returnListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Prévient listener des monstres vaincus par chaque joueur vainqueur, et des challenges réussis. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        spoils.onDeed(listener);
    }

    /** Les challenges que demandent des succès, contre un gardien de donjon. */
    public void onGuardianFought(TrialSource source) {
        trialSource = Objects.requireNonNull(source, "source");
    }

    /** Ce que demandent les succès contre un monstre. */
    @FunctionalInterface
    public interface TrialSource {

        /**
         * @param players joueurs du combat
         * @return succès qu'un des joueurs n'a pas encore, par numéro de challenge à réussir contre ce monstre
         */
        Map<Integer, Integer> trialsAgainst(int monsterId, Set<CharacterId> players);
    }

    /**
     * Appelle listener pour chaque joueur vainqueur d'un combat contre des monstres, avec le nombre de monstres
     * vaincus de chaque espèce (invocations exclues).
     */
    public void onMonstersDefeated(BiConsumer<CharacterId, Map<Integer, Integer>> listener) {
        spoils.onMonstersDefeated(listener);
    }

    /** Un joueur n'attaque que les monstres que lui laisse ce choix. */
    public void shieldMonstersWith(BiPredicate<CharacterId, Integer> allowed) {
        mayAttack = Objects.requireNonNull(allowed, "allowed");
    }

    /** Appelle listener pour chaque joueur qui gagne un défi contre d'autres joueurs. */
    public void onDuelWon(Consumer<CharacterId> listener) {
        spoils.onDuelWon(listener);
    }

    /** Appelle listener pour chaque joueur battu par des monstres, avec leurs espèces (invocations exclues). */
    public void onDefeat(BiConsumer<CharacterId, Set<Integer>> listener) {
        spoils.onDefeat(listener);
    }

    /** Viandes et objets de quête ne reviennent qu'aux joueurs qui en remplissent la condition. */
    public void checkDropsWith(DropConditions conditions) {
        spoils.checkDropsWith(conditions::areMetBy);
    }

    /** La guilde des vainqueurs prend sa part de leur expérience. */
    public void shareExperienceWith(GuildExperience guilds) {
        spoils.shareExperienceWith(guilds);
    }

    /** La zone du combat change ce que gagne chaque vainqueur, selon le camp qui la tient. */
    /** @param absorption vrai si l'arme qui incarne ce joueur a pris cette expérience pour elle */
    public void absorbExperienceWith(BiPredicate<CharacterId, Long> absorption) {
        spoils.absorbExperienceWith(absorption);
    }

    public void enrichWith(ZoneBonus bonus) {
        spoils.enrichWith(bonus);
    }

    /** Des vaincus peuvent finir ailleurs qu'à leur point de sauvegarde. */
    public void holdLosersWith(Captures captors) {
        this.captures = Objects.requireNonNull(captors, "captors");
    }

    /** Une agression règle les contrats de traque entre les deux équipes. */
    public void settleHuntsWith(HuntSpoils hunts) {
        spoils.settleHuntsWith(hunts);
    }

    /** @param sameParty le meneur d'une équipe et celui qui veut le rejoindre sont-ils du même groupe ? */
    public void recognizePartiesWith(BiPredicate<CharacterId, CharacterId> sameParty) {
        teamOptions.recognizePartiesWith(sameParty);
    }

    /** Les vainqueurs qui apprivoisent peuvent capturer une dragodinde sauvage. */
    public void captureMountsWith(MountHunt hunt) {
        spoils.captureMountsWith(hunt);
    }

    /** Les vainqueurs qui capturent les âmes peuvent en remplir leur pierre. */
    public void captureSoulsWith(SoulHunt hunt) {
        spoils.captureSoulsWith(hunt);
    }

    // ------------------------------------------------------------------ engagement

    @Override
    public boolean engageMonsters(CharacterId characterId) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty() || found.get().fighting() || found.get().movement().isPresent()
                || !found.get().character().energy().isAlive() || fightsByCharacter.containsKey(characterId)) {
            return false;
        }
        OnlinePlayer player = found.get();
        Optional<GameMap> map = maps.findById(player.mapId());
        if (map.isEmpty()) {
            return false;
        }
        MapLayout layout = MapLayout.of(map.get());
        if (sentries.sentryOf(player, layout, player.cellId())
                .filter(sentry -> aggress(sentry, characterId)).isPresent()) {
            return true;
        }
        Optional<MonsterGroup> target = populations.ifPopulated(player.mapId()).stream()
                .flatMap(population -> population.monsterGroups().stream())
                .filter(group -> group.members().stream()
                        .allMatch(member -> mayAttack.test(characterId, member.monster().id())))
                .filter(group -> group.cellId() == player.cellId()
                        || layout.areNeighbours(group.cellId(), player.cellId()))
                // Celui qu'il a rejoint, avant un autre qui se tient juste à côté.
                .min(Comparator.comparing(group -> group.cellId() != player.cellId()))
                .or(() -> aggressions.attackerOf(player, layout, player.cellId()));
        Optional<MonsterGroup> group = target.flatMap(wanted -> populations.takeGroup(player.mapId(),
                wanted.actorId()));
        if (group.isEmpty()) {
            return false;
        }
        Optional<FightPlaces> places = placesFor(map.get(), layout, player.cellId(), group.get());
        if (places.isEmpty()) {
            populations.returnGroup(map.get(), group.get());
            return false;
        }
        start(player, map.get(), layout, group.get(), places.get(), group);
        return true;
    }

    @Override
    public boolean fightMonsters(CharacterId characterId, List<SummonedMonster> summoned) {
        Optional<OnlinePlayer> player = presence.find(characterId).filter(this::free);
        List<MonsterGroup.Member> members = player.map(found -> members(summoned, found.character().level().value()))
                .orElse(List.of());
        Optional<GameMap> map = player.flatMap(found -> maps.findById(found.mapId()));
        if (members.isEmpty() || map.isEmpty()) {
            return false;
        }
        MapLayout layout = MapLayout.of(map.get());
        // Ce groupe n'est pas posé sur la carte : il n'y revient ni après une défaite, ni après une victoire.
        MonsterGroup group = new MonsterGroup(SUMMONED_GROUP_ACTOR_ID, player.get().cellId(), Orientation.DEFAULT,
                members, true);
        Optional<FightPlaces> places = placesFor(map.get(), layout, player.get().cellId(), group);
        places.ifPresent(chosen -> start(player.get(), map.get(), layout, group, chosen, Optional.empty()));
        return places.isPresent();
    }

    /** @return vide si l'un des monstres, ou son grade, n'existe pas */
    private List<MonsterGroup.Member> members(List<SummonedMonster> summoned, int playerLevel) {
        Map<Integer, MonsterTemplate> known = monsters.findMonsters(summoned.stream()
                .map(SummonedMonster::monsterId).distinct().toList());
        boolean allExist = summoned.stream().allMatch(wanted -> known.containsKey(wanted.monsterId())
                && wanted.grade() <= known.get(wanted.monsterId()).levels().size());
        if (!allExist) {
            return List.of();
        }
        return summoned.stream()
                .map(wanted -> {
                    MonsterTemplate monster = known.get(wanted.monsterId());
                    return new MonsterGroup.Member(monster,
                            monster.levels().get(wanted.gradeFor(playerLevel, monster.levels()) - 1));
                })
                .toList();
    }

    /** Celles de la base si chacun y trouve sa place, sinon des cellules autour du joueur et du groupe. */
    private Optional<FightPlaces> placesFor(GameMap map, MapLayout layout, int playerCell, MonsterGroup group) {
        int monsters = group.members().size();
        return maps.findFightPlaces(map.id())
                .filter(stored -> stored.fits(1, monsters))
                .or(() -> Optional.of(FightPlacement.around(layout, playerCell, group.cellId(),
                        Math.max(GENERATED_PLACES_PER_TEAM, monsters))))
                .filter(chosen -> chosen.fits(1, monsters));
    }

    /** @param onMap le groupe s'il était posé sur la carte, où il reviendra ; vide pour un monstre lancé par un PNJ */
    private void start(OnlinePlayer player, GameMap map, MapLayout layout, MonsterGroup group, FightPlaces places,
                       Optional<MonsterGroup> onMap) {
        List<Integer> challengerCells = shuffled(places.challengers());
        List<Integer> defenderCells = shuffled(places.defenders());
        List<Fighter> fighters = new ArrayList<>();
        fighters.add(fighterFactory.playerFighter(player, challengerCells.getFirst()));
        for (int i = 0; i < group.members().size(); i++) {
            fighters.add(fighterFactory.monsterFighter(-(i + 1), group.members().get(i), defenderCells.get(i)));
        }
        Fight fight = new Fight(nextFightId.getAndIncrement(), map.id(), FightType.PVM, onMap, places, fighters);
        fight.useCatalog(fighterFactory);
        RunningFight running = new RunningFight(fight, map, new FightGrid(layout), player.character().id().value(),
                clock.instant());
        onMap.ifPresent(found -> running.starBonus(populations.starBonus(found)));
        synchronized (running) {
            fightsByCharacter.put(player.character().id(), running);
            sentries.relieve(player.character().id());
            presence.place(player.enteringFight());
            GameNotification playerGone = new MapNotification.PlayerDisappeared(player.character().id());
            presence.playersOn(map.id()).forEach(other -> {
                other.connection().notify(playerGone);
                onMap.ifPresent(found -> other.connection().notify(
                        new MapNotification.InhabitantRemoved(found.actorId())));
            });
            player.connection().notify(new FightNotification.FightJoined(FightTeam.CHALLENGERS, places,
                    (int) PLACEMENT_TIME.toMillis(), FightType.PVM));
            player.connection().notify(new FightNotification.FightersShown(fight.fighters()));
            spectators.showFightCount(map.id());
            running.plantFlags(player.cellId(), group.actorId(), group.cellId());
            notifyMap(running, flagsOf(running));
        }
        scheduler.schedule(PLACEMENT_TIME, () -> beginWhenPlaced(running));
    }

    // ------------------------------------------------------------------ entre joueurs

    @Override
    public boolean challenge(CharacterId characterId, CharacterId targetId) {
        Optional<OnlinePlayer[]> pair = opponents(characterId, targetId);
        if (pair.isEmpty() || challenges.containsKey(characterId) || challenges.containsValue(targetId)) {
            return false;
        }
        challenges.put(characterId, targetId);
        GameNotification proposed = new FightFlagNotification.ChallengeProposed(characterId.value(), targetId.value());
        presence.playersOn(pair.get()[0].mapId()).forEach(other -> other.connection().notify(proposed));
        return true;
    }

    @Override
    public void answerChallenge(CharacterId characterId, CharacterId otherId, boolean accept) {
        boolean answered = challenges.remove(otherId, characterId);
        boolean cancelled = !answered && challenges.remove(characterId, otherId);
        if (!answered && !cancelled) {
            return;
        }
        CharacterId challenger = answered ? otherId : characterId;
        CharacterId target = answered ? characterId : otherId;
        boolean accepted = answered && accept;
        Optional<OnlinePlayer[]> pair = opponents(challenger, target);
        GameNotification answer = new FightFlagNotification.ChallengeAnswered(challenger.value(), target.value(),
                accepted && pair.isPresent());
        presence.find(challenger).ifPresent(player -> presence.playersOn(player.mapId())
                .forEach(other -> other.connection().notify(answer)));
        if (accepted) {
            pair.ifPresent(players -> startBetweenPlayers(FightType.CHALLENGE, players[0], players[1], false));
        }
    }

    /** Un joueur qui part n'a plus de demande de défi en attente, ni faite ni reçue ; l'autre joueur le voit. */
    private void cancelChallengesOf(CharacterId characterId) {
        challenges.forEach((challenger, target) -> {
            if (challenger.equals(characterId) || target.equals(characterId)) {
                answerChallenge(target, challenger, false);
            }
        });
    }

    @Override
    public boolean aggress(CharacterId characterId, CharacterId targetId) {
        Optional<OnlinePlayer[]> pair = opponents(characterId, targetId);
        if (pair.isEmpty() || !honour.canAttack(characterId, targetId)
                || !maps.findCapabilities(pair.get()[0].mapId()).allowsAggression()) {
            return false;
        }
        GameNotification aggressed = new FightFlagNotification.PlayerAggressed(characterId.value(), targetId.value());
        presence.playersOn(pair.get()[0].mapId()).forEach(other -> other.connection().notify(aggressed));
        boolean honourAtStake = honour.provoke(characterId, targetId);
        // Relus : les ailes de l'agresseur viennent peut-être de se déployer.
        opponents(characterId, targetId).ifPresent(players ->
                startBetweenPlayers(FightType.AGGRESSION, players[0], players[1], honourAtStake));
        return true;
    }

    /** Les deux joueurs, s'ils sont sur la même carte, à l'arrêt et hors combat. */
    private Optional<OnlinePlayer[]> opponents(CharacterId firstId, CharacterId secondId) {
        if (firstId.equals(secondId)) {
            return Optional.empty();
        }
        Optional<OnlinePlayer> first = presence.find(firstId).filter(this::free);
        Optional<OnlinePlayer> second = presence.find(secondId).filter(this::free);
        if (first.isEmpty() || second.isEmpty() || first.get().mapId() != second.get().mapId()) {
            return Optional.empty();
        }
        return Optional.of(new OnlinePlayer[] {first.get(), second.get()});
    }

    boolean free(OnlinePlayer player) {
        return !player.fighting() && player.movement().isEmpty() && player.character().energy().isAlive()
                && !fightsByCharacter.containsKey(player.character().id());
    }

    /**
     * Combat entre deux joueurs : celui qui attaque d'un côté, l'autre en face. Pendant le placement d'une agression,
     * d'autres joueurs peuvent leur prêter main-forte.
     */
    private void startBetweenPlayers(FightType type, OnlinePlayer attacker, OnlinePlayer target,
                                     boolean honourAtStake) {
        Optional<GameMap> map = maps.findById(attacker.mapId());
        if (map.isEmpty()) {
            return;
        }
        Optional<FightPlaces> chosen = placesBetween(map.get(), attacker.cellId(), target.cellId());
        if (chosen.isEmpty()) {
            return;
        }
        FightPlaces places = chosen.get();
        List<Integer> defenderCells = shuffled(places.defenders());
        List<Fighter> fighters = new ArrayList<>(List.of(
                fighterFactory.playerFighter(attacker, shuffled(places.challengers()).getFirst()),
                fighterFactory.playerFighter(target, defenderCells.getFirst()).inTeam(FightTeam.DEFENDERS)));
        if (type == FightType.AGGRESSION && honour.alignmentOf(target.character().id()) == Alignment.NEUTRAL) {
            knights.rescue(attacker, defenderCells.subList(1, defenderCells.size())).ifPresent(fighters::add);
        }
        RunningFight running = open(map.get(), type, places, fighters, attacker.character().id());
        Fight fight = running.fight();
        running.honourAtStake(honourAtStake);
        synchronized (running) {
            for (OnlinePlayer player : List.of(attacker, target)) {
                enlist(running, player);
            }
            for (Fighter fighter : fighters.stream().filter(Fighter::isPlayer).toList()) {
                presence.find(new CharacterId(fighter.id())).ifPresent(player -> {
                    player.connection().notify(new FightNotification.FightJoined(fighter.team(), places,
                            (int) PLACEMENT_TIME.toMillis(), type));
                    player.connection().notify(new FightNotification.FightersShown(fight.fighters()));
                });
            }
            spectators.showFightCount(map.get().id());
            if (type == FightType.AGGRESSION) {
                running.plantFlags(attacker.cellId(), target.character().id().value(), target.cellId());
                notifyMap(running, flagsOf(running));
            }
        }
        scheduler.schedule(PLACEMENT_TIME, () -> beginWhenPlaced(running));
    }

    /** Celles de la base, sinon des cellules autour des deux adversaires ; vide si la carte n'a pas la place. */
    Optional<FightPlaces> placesBetween(GameMap map, int attackerCell, int targetCell) {
        return maps.findFightPlaces(map.id()).filter(stored -> stored.fits(1, 1))
                .or(() -> Optional.of(FightPlacement.around(MapLayout.of(map), attackerCell, targetCell,
                        GENERATED_PLACES_PER_TEAM)))
                .filter(chosen -> chosen.fits(1, 1));
    }

    /** Un nouveau combat sans groupe de monstres, en placement. */
    RunningFight open(GameMap map, FightType type, FightPlaces places, List<Fighter> fighters,
                      CharacterId initiatorId) {
        Fight fight = new Fight(nextFightId.getAndIncrement(), map.id(), type, Optional.empty(), places, fighters);
        fight.useCatalog(fighterFactory);
        return new RunningFight(fight, map, new FightGrid(MapLayout.of(map)), initiatorId.value(), clock.instant());
    }

    /** Ce joueur entre dans le combat : sa carte ne le voit plus. */
    void enlist(RunningFight running, OnlinePlayer player) {
        fightsByCharacter.put(player.character().id(), running);
        sentries.relieve(player.character().id());
        presence.place(player.enteringFight());
        GameNotification gone = new MapNotification.PlayerDisappeared(player.character().id());
        presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(gone));
    }

    /** Les autres joueurs de la carte voient les épées du combat. */
    void showOpening(RunningFight running) {
        spectators.showFightCount(running.map().id());
        notifyMap(running, flagsOf(running));
    }

    /** Fin du temps de placement, si le combat n'a pas déjà commencé. */
    void beginWhenPlaced(RunningFight running) {
        synchronized (running) {
            if (running.active() && running.fight().state() == Fight.State.PLACEMENT) {
                beginFight(running);
            }
        }
    }

    List<Integer> shuffled(List<Integer> cells) {
        List<Integer> copy = new ArrayList<>(cells);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Integer swapped = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, swapped);
        }
        return copy;
    }

    // ------------------------------------------------------------------ placement

    @Override
    public boolean isFighting(CharacterId characterId) {
        return fightsByCharacter.containsKey(characterId) || spectators.isWatching(characterId);
    }

    /**
     * Les joueurs de l'équipe de ce joueur, lui compris, ou les autres spectateurs s'il regarde un combat ; vide s'il
     * n'est dans aucun combat.
     */
    public List<CharacterId> teammatesOf(CharacterId characterId) {
        List<CharacterId> teammates = new ArrayList<>(spectators.companionsOf(characterId));
        withFight(characterId, running -> running.fight().fighter(characterId.value()).ifPresent(self ->
                running.fight().fighters().stream()
                        .filter(fighter -> fighter.isPlayer() && fighter.team() == self.team()
                                && !running.departed(fighter.id()))
                        .forEach(fighter -> teammates.add(new CharacterId(fighter.id())))));
        return teammates;
    }

    @Override
    public void changePlace(CharacterId characterId, int cellId) {
        withFight(characterId, running -> {
            if (running.fight().changePlace(characterId.value(), cellId)) {
                notifyPlayers(running, new FightNotification.FighterPlaced(characterId.value(), cellId));
            }
        });
    }

    @Override
    public void setReady(CharacterId characterId, boolean ready) {
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.setReady(characterId.value(), ready)) {
                notifyPlayers(running, new FightNotification.FighterReadinessChanged(characterId.value(), ready));
                beginIfReady(running);
            }
        });
    }

    private void beginIfReady(RunningFight running) {
        if (running.fight().everyPlayerReady() && !running.recruiting()) {
            beginFight(running);
        }
    }

    @Override
    public void showFighters(CharacterId characterId) {
        withFight(characterId, running -> presence.find(characterId)
                .ifPresent(player -> FightReplay.show(running, player.connection())));
        spectators.show(characterId);
    }

    @Override
    public void disconnect(CharacterId characterId) {
        sentries.relieve(characterId);
        cancelChallengesOf(characterId);
        spectators.leave(characterId);
        sieges.withdraw(characterId);
        prismSieges.withdraw(characterId);
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.state() != Fight.State.ACTIVE) {
                if (fight.type() == FightType.PVM && otherPlayers(running, characterId.value()) > 0) {
                    leavePlacement(running, characterId);
                } else if (canLoseAlone(fight)) {
                    quitTeam(running, characterId);
                } else {
                    close(running, Optional.empty());
                }
                return;
            }
            running.disconnect(characterId.value());
            notifyPlayers(running, new FightNotification.FighterDisconnected(characterId.value(),
                    nameOf(fight.fighter(characterId.value()).orElseThrow()), MAX_MISSED_TURNS));
            if (fight.isTurnOf(characterId.value())) {
                endTurn(running);
            }
        });
    }

    @Override
    public boolean rejoin(CharacterId characterId) {
        boolean[] rejoined = new boolean[1];
        withFight(characterId, running -> {
            Optional<OnlinePlayer> player = presence.find(characterId);
            if (player.isEmpty() || !running.reconnect(characterId.value())) {
                return;
            }
            rejoined[0] = true;
            presence.place(player.get().inFight(true));
            GameNotification gone = new MapNotification.PlayerDisappeared(characterId);
            presence.playersOn(running.map().id()).stream()
                    .filter(other -> !other.character().id().equals(characterId))
                    .forEach(other -> other.connection().notify(gone));
            Fighter fighter = running.fight().fighter(characterId.value()).orElseThrow();
            player.get().connection().notify(new FightNotification.FightJoined(fighter.team(),
                    running.fight().places(), 0, running.fight().type()));
            notifyPlayers(running, new FightNotification.FighterBack(nameOf(fighter)));
        });
        return rejoined[0];
    }

    private void beginFight(RunningFight running) {
        Fight fight = running.fight();
        fight.start();
        removeFlags(running);
        notifyPlayers(running, new FightNotification.FightStarted(fight.fighters(), fight.order()));
        if (fight.type() == FightType.PVM) {
            FightChallenges challenges = FightChallenges.draw(fight, CHALLENGES_PER_FIGHT, random);
            running.challenges(challenges);
            for (Challenge challenge : challenges.challenges()) {
                notifyPlayers(running, new FightNotification.ChallengeShown(challenge));
                showTarget(running, challenge);
            }
            proposeTrials(running);
        }
        beginTurn(running);
    }

    private void showTarget(RunningFight running, Challenge challenge) {
        challenge.target().ifPresent(target -> running.fight().fighter(target).ifPresent(found -> notifyPlayers(
                running, new FightNotification.ChallengeTargetShown(found.id(), found.cellId()))));
    }

    /** Contre un gardien de donjon, propose aussi les challenges des succès qu'un des joueurs n'a pas encore. */
    private void proposeTrials(RunningFight running) {
        Fight fight = running.fight();
        Set<CharacterId> players = fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && !fight.isSummon(fighter.id()))
                .map(fighter -> new CharacterId(fighter.id())).collect(Collectors.toSet());
        for (Fighter fighter : fight.fighters()) {
            if (!(fighter.combatant() instanceof Combatant.Monster monster) || fight.isSummon(fighter.id())) {
                continue;
            }
            Map<Integer, Integer> achievements = trialSource.trialsAgainst(monster.monster().id(), players);
            if (achievements.isEmpty()) {
                continue;
            }
            FightChallenges trials = FightChallenges.trials(fight, achievements.keySet(), fighter.id(), random);
            running.trials(trials, achievements);
            for (Challenge trial : trials.challenges()) {
                int number = trials.numberOf(trial.type());
                notifyPlayers(running, new FightNotification.TrialShown(number, trial.target(),
                        achievements.get(number)));
                showTarget(running, trial);
            }
            return;
        }
    }

    // ------------------------------------------------------------------ tours

    private void beginTurn(RunningFight running) {
        Fight fight = running.fight();
        Optional<Fighter> next = fight.beginNextTurn();
        if (next.isEmpty()) {
            return;
        }
        int turn = fight.turnCount();
        if (!FightSteps.attempt("turn of fighter " + next.get().id(), () -> playTurn(running, next.get(), turn))) {
            // Le combat ne doit pas rester figé : ce tour est écourté et la main passe au suivant.
            endTurnAfter(MONSTER_TURN_TIME, running, turn);
        }
    }

    private void playTurn(RunningFight running, Fighter fighter, int turn) {
        Fight fight = running.fight();
        showEndedBuffs(running);
        notifyPlayers(running,
                new FightNotification.TurnStarted(fighter.id(), (int) TURN_TIME.toMillis(), fight.round()));
        watchChallenges(running, challenges ->
                challenges.turnStarted(fight, fighter.id()));
        List<Mark> expired = fight.takeExpiredMarks();
        if (!expired.isEmpty()) {
            notifyPlayers(running, new FightNotification.MarksRemoved(expired));
        }
        List<SpellCasting.Event> lasting = SpellCasting.startTurn(fight, running.grid(), fighter.id(), random);
        if (!lasting.isEmpty()) {
            notifyPlayers(running, new FightNotification.LastingEffectsTriggered(fighter.id(), lasting));
            watchChallenges(running, challenges ->
                    challenges.effectsApplied(fight, fighter.id(), lasting));
            afterAction(running, fighter.id(), false);
            if (!running.active() || fight.turnCount() != turn) {
                return;
            }
        }
        if (running.disconnected(fighter.id())) {
            int turnsLeft = MAX_MISSED_TURNS - running.missTurn(fighter.id());
            if (turnsLeft < 0) {
                fight.kill(fighter.id());
                fight.forbidRevival(fighter.id());
                notifyPlayers(running, new FightNotification.FighterAbandoned(fighter.id(), nameOf(fighter)));
                afterAction(running, fighter.id(), false);
            } else {
                if (turnsLeft > 0) {
                    notifyPlayers(running, new FightNotification.FighterStillAway(nameOf(fighter), turnsLeft));
                }
                endTurn(running);
            }
            return;
        }
        if (fight.takeSkippedTurn(fighter.id()) || !fight.playsTurns(fighter.id())) {
            endTurn(running);
            return;
        }
        Duration wait = TURN_TIME;
        if (!fighter.isPlayer() || fight.isSummon(fighter.id())) {
            wait = playMonster(running, fighter);
            if (!running.active() || fight.turnCount() != turn) {
                return;
            }
        }
        endTurnAfter(wait, running, turn);
    }

    /** Passe la main au bout de ce temps, si ce tour est toujours en cours. */
    private void endTurnAfter(Duration wait, RunningFight running, int turn) {
        scheduler.schedule(wait, () -> {
            synchronized (running) {
                if (running.active() && running.fight().turnCount() == turn) {
                    endTurn(running);
                }
            }
        });
    }

    /**
     * Le monstre joue tout son tour d'un coup ; les joueurs voient ses actions dans l'ordre.
     *
     * @return le temps à laisser avant de passer la main
     */
    private Duration playMonster(RunningFight running, Fighter monster) {
        Fight fight = running.fight();
        Duration wait = MONSTER_TURN_TIME;
        for (AiStep action : monsterAi.play(fight, running.grid(), monster.id(), random)) {
            switch (action) {
                case AiStep.Move move -> {
                    notifyPlayers(running, new FightNotification.FighterMoving(monster.id(), move.path()));
                    notifyPlayers(running, new FightNotification.FighterMoved(monster.id(), move.cost()));
                    wait = wait.plus(MONSTER_STEP_TIME.multipliedBy(move.cost()));
                }
                case AiStep.Cast cast -> {
                    SpellCasting.Outcome.Cast done = cast.outcome();
                    stealKamas(running, done.events());
                    notifyPlayers(running, new FightNotification.SpellCast(monster.id(), cast.spellId(),
                            done.level().grade(), done.targetCell(), done.kind(), done.level().actionPoints(),
                            done.events(), animationOf(cast.spellId())));
                    watchChallenges(running, challenges ->
                            challenges.spellCast(fight, monster.id(), done.level(), done.kind(), done.events()));
                    wait = wait.plus(MONSTER_CAST_TIME);
                }
                case AiStep.Tackled tackled -> notifyPlayers(running,
                        new FightNotification.FighterTackled(monster.id(), tackled.lostMovementPoints()));
                case AiStep.Trap trap -> {
                    notifyPlayers(running, new FightNotification.TrapTriggered(trap.triggered()));
                    watchChallenges(running, challenges ->
                            challenges.effectsApplied(fight, monster.id(), trap.triggered().events()));
                    wait = wait.plus(MONSTER_CAST_TIME);
                }
            }
        }
        afterAction(running, monster.id(), false);
        return wait;
    }

    private void endTurn(RunningFight running) {
        running.fight().current().ifPresent(fighter ->
                FightSteps.attempt("end of turn of fighter " + fighter.id(), () -> closeTurn(running, fighter)));
        if (running.active()) {
            beginTurn(running);
        }
    }

    /** Fin du tour d'un combattant : challenges et effets de fin de tour, qui peuvent terminer le combat. */
    private void closeTurn(RunningFight running, Fighter fighter) {
        Fight fight = running.fight();
        fight.finishMove(fighter.id());
        watchChallenges(running, challenges ->
                challenges.turnEnded(fight, running.grid(), fighter.id()));
        List<SpellCasting.Event> lasting = SpellCasting.endTurn(fight, fighter.id());
        if (!lasting.isEmpty()) {
            notifyPlayers(running, new FightNotification.LastingEffectsTriggered(fighter.id(), lasting));
            watchChallenges(running, challenges ->
                    challenges.effectsApplied(fight, fighter.id(), lasting));
            showEndedBuffs(running);
            Optional<FightTeam> winner = fight.winner();
            if (winner.isPresent()) {
                finishWith(running, winner.get());
                return;
            }
        }
        notifyPlayers(running, new FightNotification.TurnEnded(fighter.id(), fight.fighters()));
    }

    @Override
    public boolean move(CharacterId characterId, List<PathStep> path) {
        boolean[] moved = new boolean[1];
        withFight(characterId, running -> {
            Fight fight = running.fight();
            Optional<Fighter> fighter = fight.fighter(characterId.value());
            if (fighter.isEmpty() || fight.state() != Fight.State.ACTIVE) {
                return;
            }
            Optional<MovementPath> validated = MovementPath.validate(running.layout(), fighter.get().cellId(), path);
            if (validated.isEmpty() || !fight.isTurnOf(characterId.value()) || fight.moving()
                    || fight.remainingMovementPoints() == 0) {
                return;
            }
            if (tackled(running, fighter.get())) {
                moved[0] = true;
                return;
            }
            MovementPath stopped = fight.stopAtTrap(
                    fight.stopAtContact(characterId.value(), validated.get(), running.layout()), running.layout());
            OptionalInt cost = fight.move(characterId.value(), stopped, running.layout());
            if (cost.isPresent()) {
                moved[0] = true;
                notifyPlayers(running, new FightNotification.FighterMoving(characterId.value(), stopped));
            }
        });
        return moved[0];
    }

    /** Au contact d'ennemis, il faut d'abord leur échapper : sinon, plus de PM pour ce tour. */
    private boolean tackled(RunningFight running, Fighter fighter) {
        List<Fighter> enemies = running.fight().tacklers(fighter.id(), running.grid());
        if (enemies.isEmpty()) {
            return false;
        }
        int escape = FightFormulas.escapeChance(fighter.stats().agility(),
                enemies.stream().map(enemy -> enemy.stats().agility()).toList());
        if (random.nextInt(PERCENT) < escape) {
            return false;
        }
        int lost = running.fight().tackle(fighter.id());
        notifyPlayers(running, new FightNotification.FighterTackled(fighter.id(), lost));
        return true;
    }

    @Override
    public boolean castSpell(CharacterId characterId, int spellId, int cellId) {
        boolean[] cast = new boolean[1];
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.state() != Fight.State.ACTIVE) {
                return;
            }
            SpellCasting.Outcome outcome = SpellCasting.cast(fight, running.grid(), characterId.value(), spellId,
                    cellId, random);
            if (outcome instanceof SpellCasting.Outcome.Cast done) {
                cast[0] = true;
                stealKamas(running, done.events());
                notifyPlayers(running, new FightNotification.SpellCast(characterId.value(), spellId,
                        done.level().grade(), cellId, done.kind(), done.level().actionPoints(), done.events(),
                        animationOf(spellId)));
                watchChallenges(running, challenges -> challenges.spellCast(fight,
                        characterId.value(), done.level(), done.kind(), done.events()));
                afterAction(running, characterId.value(), done.endsTurn());
            }
        });
        return cast[0];
    }

    @Override
    public boolean attackWithWeapon(CharacterId characterId, int cellId) {
        boolean[] attacked = new boolean[1];
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.state() != Fight.State.ACTIVE) {
                return;
            }
            Optional<SpellLevel> bareHands = combatData.findSpell(Weapon.SPELL_ID).flatMap(spell -> spell.level(1));
            if (bareHands.isEmpty()) {
                return;
            }
            SpellCasting.Outcome outcome = SpellCasting.closeCombat(fight, running.grid(), characterId.value(),
                    bareHands.get(), cellId, random);
            if (outcome instanceof SpellCasting.Outcome.Cast done) {
                attacked[0] = true;
                stealKamas(running, done.events());
                notifyPlayers(running, new FightNotification.SpellCast(characterId.value(), Weapon.SPELL_ID,
                        done.level().grade(), cellId, done.kind(), done.level().actionPoints(), done.events(),
                        SpellAnimation.NONE));
                watchChallenges(running, challenges -> challenges.spellCast(fight,
                        characterId.value(), done.level(), done.kind(), done.events()));
                afterAction(running, characterId.value(), done.endsTurn());
            }
        });
        return attacked[0];
    }

    /**
     * Vol de kamas (Arnaque) : une victime joueur perd au plus ce qu'elle a ; un voleur joueur gagne ce qui a été
     * pris, ou tout le jet sur un monstre, qui n'a pas de bourse.
     */
    private void stealKamas(RunningFight running, List<SpellCasting.Event> events) {
        Fight fight = running.fight();
        for (SpellCasting.Event event : events) {
            if (!(event instanceof SpellCasting.Event.KamasStolen stolen)) {
                continue;
            }
            long taken = stolen.amount();
            if (fight.fighter(stolen.victimId()).map(Fighter::isPlayer).orElse(false)) {
                CharacterId victim = new CharacterId(stolen.victimId());
                Optional<Kamas> purse = inventories.kamasOf(victim);
                taken = Math.min(taken, purse.map(Kamas::amount).orElse(0L));
                if (taken > 0) {
                    inventories.setKamas(victim, purse.orElseThrow().minus(taken));
                }
            }
            if (taken > 0 && fight.fighter(stolen.thiefId()).map(Fighter::isPlayer).orElse(false)
                    && !fight.isSummon(stolen.thiefId())) {
                gifts.giveKamas(new CharacterId(stolen.thiefId()), taken);
            }
        }
    }

    private SpellAnimation animationOf(int spellId) {
        return combatData.findSpell(spellId).map(Spell::animation).orElse(SpellAnimation.NONE);
    }

    /** Après un sort : le combat peut être fini, ou le tour du lanceur (tombé, ou échec critique). */
    private void afterAction(RunningFight running, long actorId, boolean endsTurn) {
        Fight fight = running.fight();
        showEndedBuffs(running);
        Optional<FightTeam> winner = fight.winner();
        if (winner.isPresent()) {
            finishWith(running, winner.get());
            return;
        }
        if (fight.fighter(actorId).map(Fighter::dead).orElse(true)) {
            // Tombé pendant son propre tour : son tour s'arrête là.
            notifyPlayers(running, new FightNotification.TurnEnded(actorId, fight.fighters()));
            beginTurn(running);
        } else if (endsTurn) {
            endTurn(running);
        }
    }

    /** Les effets partis (fin de durée, mort de leur lanceur) se retirent de l'écran des joueurs. */
    private void showEndedBuffs(RunningFight running) {
        List<Fight.EndedBuff> ended = running.fight().takeEndedBuffs();
        if (!ended.isEmpty()) {
            notifyPlayers(running, new FightNotification.BuffsEnded(ended));
        }
    }

    @Override
    public void finishMove(CharacterId characterId) {
        withFight(characterId, running -> running.fight().finishMove(characterId.value()).ifPresent(cost -> {
            notifyPlayers(running, new FightNotification.FighterMoved(characterId.value(), cost));
            SpellCasting.enterCell(running.fight(), running.grid(), characterId.value(), random).ifPresent(trap -> {
                notifyPlayers(running, new FightNotification.TrapTriggered(trap));
                watchChallenges(running, challenges ->
                        challenges.effectsApplied(running.fight(), characterId.value(), trap.events()));
                afterAction(running, characterId.value(), false);
            });
        }));
    }

    @Override
    public void passTurn(CharacterId characterId) {
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.isTurnOf(characterId.value())) {
                endTurn(running);
            }
        });
    }

    // ------------------------------------------------------------------ fin du combat

    @Override
    public void flee(CharacterId characterId) {
        spectators.leave(characterId);
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (canLoseAlone(fight)) {
                quitTeam(running, characterId);
                return;
            }
            if (fight.type() != FightType.PVM) {
                // En défi, fuir (même pendant le placement), c'est perdre : l'autre équipe gagne.
                fight.kill(characterId.value());
                fight.forbidRevival(characterId.value());
                Optional<FightTeam> winner = fight.winner();
                if (winner.isPresent()) {
                    finishWith(running, winner.get());
                } else if (fight.state() == Fight.State.ACTIVE) {
                    afterAction(running, characterId.value(), false);
                }
                return;
            }
            if (otherPlayers(running, characterId.value()) > 0) {
                // Des coéquipiers restent : seul celui qui fuit s'en va, le combat continue sans lui.
                if (fight.state() == Fight.State.PLACEMENT) {
                    leavePlacement(running, characterId);
                } else {
                    abandon(running, characterId);
                }
                return;
            }
            Optional<OnlinePlayer> player = presence.find(characterId);
            player.ifPresent(found -> found.connection().notify(new FightNotification.FightLeft()));
            if (fight.state() == Fight.State.ACTIVE) {
                spoils.announceDefeat(fight);
            }
            close(running, Optional.empty());
        });
    }

    /** Les combats où l'on peut quitter une équipe qui se bat encore contre d'autres joueurs. */
    private static boolean canLoseAlone(Fight fight) {
        return fight.type() == FightType.AGGRESSION || fight.type() == FightType.TAX_COLLECTOR
                || fight.type() == FightType.PRISM;
    }

    /**
     * Quitte une agression, ou l'attaque d'un percepteur ou d'un prisme. S'il laisse des coéquipiers, le combat
     * continue sans lui : il ne perd rien pendant le placement, et perd comme un vaincu ensuite. Seul de son équipe, il
     * fait gagner l'autre.
     */
    private void quitTeam(RunningFight running, CharacterId characterId) {
        Fight fight = running.fight();
        FightTeam team = fight.fighter(characterId.value()).orElseThrow().team();
        boolean leavesTeammates = fight.fighters().stream()
                .anyMatch(fighter -> fighter.team() == team && fighter.alive() && fighter.id() != characterId.value()
                        && !fight.isSummon(fighter.id()) && !running.departed(fighter.id()));
        if (!leavesTeammates) {
            fight.kill(characterId.value());
            fight.forbidRevival(characterId.value());
            finishWith(running, team.opponent());
        } else if (fight.state() == Fight.State.PLACEMENT) {
            leavePlacement(running, characterId);
        } else {
            abandon(running, characterId);
        }
    }

    /** Les autres joueurs encore dans le combat (et debout, une fois le combat commencé). */
    private long otherPlayers(RunningFight running, long fighterId) {
        Fight fight = running.fight();
        return fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && fighter.id() != fighterId && !running.departed(fighter.id()))
                .filter(fighter -> fight.state() == Fight.State.PLACEMENT || fighter.alive())
                .count();
    }

    /** Pendant le placement : le joueur sort du combat sans rien perdre et revient sur la carte. */
    private void leavePlacement(RunningFight running, CharacterId characterId) {
        Fight fight = running.fight();
        Optional<Fighter> fighter = fight.fighter(characterId.value());
        if (fighter.isEmpty() || !fight.withdraw(characterId.value())) {
            return;
        }
        fightsByCharacter.remove(characterId, running);
        notifyPlayers(running, new MapNotification.PlayerDisappeared(characterId));
        notifyMap(running, new FightFlagNotification.FightTeamChanged(running.leaderOf(fighter.get().team()), List.of(),
                List.of(characterId.value())));
        presence.find(characterId).ifPresent(player -> {
            player.connection().notify(new FightNotification.FightLeft());
            rejoinMap(player, fighter.get(), originOf(running, characterId.value()), false);
        });
        running.siege().ifPresent(siege -> siege.left(fighter.get()));
        beginIfReady(running);
    }

    /** En plein combat : le joueur tombe, quitte le combat et retourne à son point de sauvegarde. */
    private void abandon(RunningFight running, CharacterId characterId) {
        Fight fight = running.fight();
        long id = characterId.value();
        boolean hisTurn = fight.isTurnOf(id);
        fight.kill(id);
        fight.forbidRevival(id);
        Fighter fighter = fight.fighter(id).orElseThrow();
        notifyPlayers(running, new FightNotification.FighterFled(id, nameOf(fighter)));
        running.depart(id);
        fightsByCharacter.remove(characterId, running);
        honour.concede(running, fighter);
        prismSieges.concede(running, fighter);
        fightLost(running.fight(), characterId);
        fightFought(running.fight(), characterId);
        MapPosition sentTo = captures.hold(fight, fighter, fight.type() == FightType.CHALLENGE
                ? defeats.sendBack(characterId) : defeats.suffer(characterId));
        presence.find(characterId).ifPresentOrElse(player -> {
            player.connection().notify(new FightNotification.FightLeft());
            rejoinMap(player, fighter, Optional.of(sentTo), true);
        }, () -> keepLife(characterId, fighter));
        if (hisTurn) {
            afterAction(running, id, false);
        } else {
            fight.winner().ifPresent(winner -> finishWith(running, winner));
        }
    }

    // ------------------------------------------------------------------ boutons du combat

    @Override
    public void toggleTeamOption(CharacterId characterId, TeamOption option) {
        withFight(characterId, running -> teamOptions.toggle(running, characterId, option));
    }

    @Override
    public void showCell(CharacterId characterId, int cellId) {
        withFight(characterId, running -> teamOptions.showCell(running, characterId, cellId));
    }

    @Override
    public void showChallengeTarget(CharacterId characterId, int challengeNumber) {
        withFight(characterId, running -> teamOptions.showChallengeTarget(running, characterId, challengeNumber));
    }

    // ------------------------------------------------------------------ rejoindre un combat

    @Override
    public Joining joinFight(CharacterId characterId, int fightId, long teamId) {
        Optional<OnlinePlayer> found = presence.find(characterId).filter(this::free);
        Optional<RunningFight> target = fightsByCharacter.values().stream()
                .filter(running -> running.fight().id() == fightId).findFirst();
        if (found.isEmpty() || target.isEmpty()) {
            return Joining.REFUSED;
        }
        RunningFight running = target.get();
        synchronized (running) {
            Fight fight = running.fight();
            OnlinePlayer player = found.get();
            Optional<FightTeam> team = teamLedBy(running, teamId, player);
            if (!running.active() || team.isEmpty() || fight.state() != Fight.State.PLACEMENT
                    || fight.mapId() != player.mapId()) {
                return Joining.REFUSED;
            }
            if (!teamOptions.accepts(running, team.get(), characterId)) {
                return Joining.TEAM_CLOSED;
            }
            if (fight.type() == FightType.AGGRESSION) {
                if (!honour.canHelp(characterId, new CharacterId(teamId))) {
                    return Joining.REFUSED;
                }
            }
            List<Integer> free = shuffled(fight.freePlaces(team.get()));
            if (free.isEmpty()) {
                return Joining.REFUSED;
            }
            if (fight.type() == FightType.AGGRESSION || fight.type() == FightType.PRISM) {
                honour.showWings(characterId);
                player = presence.find(characterId).orElse(player);
            }
            Fighter newcomer = fighterFactory.playerFighter(player, free.getFirst()).inTeam(team.get());
            if (!fight.join(newcomer)) {
                return Joining.REFUSED;
            }
            notifyPlayers(running, new FightNotification.FightersShown(List.of(newcomer)));
            enlist(running, player);
            notifyMap(running, new FightFlagNotification.FightTeamChanged(teamId, List.of(newcomer), List.of()));
            player.connection().notify(new FightNotification.FightJoined(team.get(), fight.places(),
                    running.siege().map(Siege::placementMillis).orElse((int) PLACEMENT_TIME.toMillis()),
                    fight.type()));
            player.connection().notify(new FightNotification.FightersShown(fight.fighters()));
            running.siege().ifPresent(siege -> siege.attackerJoined(newcomer));
            return Joining.JOINED;
        }
    }

    /**
     * L'équipe de ce meneur, si elle accepte ce joueur en renfort : celle des joueurs contre des monstres, les deux
     * d'une agression, et celle des attaquants d'un percepteur ou d'un prisme, sauf pour ceux de son côté.
     */
    private static Optional<FightTeam> teamLedBy(RunningFight running, long leaderId, OnlinePlayer player) {
        List<FightTeam> open = switch (running.fight().type()) {
            case PVM -> List.of(FightTeam.CHALLENGERS);
            case AGGRESSION -> List.of(FightTeam.CHALLENGERS, FightTeam.DEFENDERS);
            case TAX_COLLECTOR, PRISM -> running.siege().filter(siege -> siege.isDefendedBy(player)).isPresent()
                    ? List.of() : List.of(FightTeam.CHALLENGERS);
            case CHALLENGE -> List.of();
        };
        return open.stream().filter(team -> running.leaderOf(team) == leaderId).findFirst();
    }

    @Override
    public int showFightsOnMap(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return 0;
        }
        List<RunningFight> onMap = fightsByCharacter.values().stream().distinct()
                .filter(running -> running.fight().mapId() == player.get().mapId())
                .toList();
        int count = 0;
        for (RunningFight running : onMap) {
            synchronized (running) {
                if (running.active()) {
                    count++;
                    if (running.flagsShown()) {
                        player.get().connection().notify(flagsOf(running));
                        teamOptions.show(running, player.get());
                        if (running.closedToSpectators()) {
                            spectators.showClosure(running, player.get());
                        }
                    }
                }
            }
        }
        return count;
    }

    private GameNotification flagsOf(RunningFight running) {
        Fight fight = running.fight();
        List<FightFlagNotification.FightFlag> flags = new ArrayList<>();
        for (FightTeam team : List.of(FightTeam.CHALLENGERS, FightTeam.DEFENDERS)) {
            List<Fighter> members = fight.fighters().stream()
                    .filter(fighter -> fighter.team() == team && !fight.isSummon(fighter.id())).toList();
            flags.add(new FightFlagNotification.FightFlag(running.leaderOf(team), running.flagCellOf(team),
                    team == FightTeam.DEFENDERS && fight.type() == FightType.PVM,
                    fight.type() == FightType.AGGRESSION
                            || fight.type() == FightType.PRISM && team == FightTeam.CHALLENGERS
                            ? Optional.of(honour.alignmentOf(new CharacterId(running.leaderOf(team))))
                            : Optional.empty(),
                    members));
        }
        return new FightFlagNotification.FightFlagShown(fight.id(), fight.type(), flags);
    }

    private void removeFlags(RunningFight running) {
        if (running.flagsShown()) {
            running.removeFlags();
            notifyMap(running, new FightFlagNotification.FightFlagRemoved(running.fight().id()));
        }
    }

    /** Les joueurs de la carte qui ne sont pas en combat. */
    void notifyMap(RunningFight running, GameNotification notification) {
        presence.playersOn(running.map().id()).stream().filter(other -> !other.fighting())
                .forEach(other -> other.connection().notify(notification));
    }


    /**
     * Commande des maîtres du jeu : tous les adversaires du joueur tombent, il gagne.
     *
     * @return faux s'il n'est pas en combat
     */
    public boolean winFight(CharacterId characterId) {
        boolean[] won = new boolean[1];
        withFight(characterId, running -> {
            FightTeam team = running.fight().fighter(characterId.value()).orElseThrow().team();
            running.fight().defeat(team == FightTeam.CHALLENGERS ? FightTeam.DEFENDERS : FightTeam.CHALLENGERS);
            won[0] = true;
            finishWith(running, team);
        });
        return won[0];
    }

    private void finishWith(RunningFight running, FightTeam winner) {
        FightSteps.attempt("results", () -> shareResults(running, winner));
        close(running, Optional.of(winner));
    }

    private void shareResults(RunningFight running, FightTeam winner) {
        Fight fight = running.fight();
        watchChallenges(running, challenges -> challenges.fightEnded(fight, winner));
        Map<Long, FightRewards.Reward> rewards = winner != FightTeam.CHALLENGERS ? Map.of()
                : switch (fight.type()) {
                    case PVM -> spoils.share(running);
                    case TAX_COLLECTOR -> sieges.plunder(running);
                    case CHALLENGE, AGGRESSION, PRISM -> Map.of();
                };
        Optional<FightNotification.FightResult> harvest = winner == FightTeam.CHALLENGERS
                && fight.type() == FightType.PVM
                ? sieges.watch().flatMap(collectors -> spoils.harvest(running, collectors)) : Optional.empty();
        if (winner == FightTeam.DEFENDERS && fight.type() == FightType.PVM) {
            spoils.announceDefeat(fight);
        }
        if (fight.type() == FightType.CHALLENGE) {
            spoils.announceDuel(running, winner);
        }
        Map<Long, FightNotification.HonourResult> honours = Map.of();
        if (fight.type() == FightType.AGGRESSION) {
            rewards = spoils.settleHunts(running, winner);
            running.extraEnergyLoss(honour.extraEnergyLoss(running, winner));
            honours = honour.share(running, winner);
        }
        if (fight.type() == FightType.PRISM) {
            honours = prismSieges.share(running, winner);
        }
        Map<Long, FightNotification.HonourResult> shown = honours;
        Map<Long, FightRewards.Reward> shared = rewards;
        List<FightNotification.FightResult> results = fight.fighters().stream()
                .filter(fighter -> !fight.isSummon(fighter.id()))
                .map(fighter -> spoils.result(fighter, fighter.team() == winner,
                        shared.getOrDefault(fighter.id(), FightRewards.Reward.NONE),
                        Optional.ofNullable(shown.get(fighter.id()))))
                .toList();
        notifyPlayers(running, new FightNotification.FightEnded(
                Duration.between(running.startedAt(), clock.instant()).toMillis(), running.starBonus(),
                fight.round(), running.initiatorId(), fight.type(), results, harvest));
    }

    /**
     * Fin du combat : chacun retrouve la carte. Un perdant d'un combat contre des monstres ou d'une agression revient
     * à son point de sauvegarde ; après un défi, chacun garde la vie qu'il avait avant. Les vainqueurs d'une salle de
     * donjon passent dans la salle suivante.
     *
     * @param winner l'équipe gagnante ; vide si les joueurs ont fui (ils ont perdu)
     */
    private void close(RunningFight running, Optional<FightTeam> winner) {
        Fight fight = running.fight();
        fight.finish();
        running.deactivate();
        FightSteps.attempt("flags", () -> removeFlags(running));
        // Victoire dans une salle de donjon : les vainqueurs passent ensemble à la salle suivante.
        Optional<MapPosition> nextRoom = fight.type() == FightType.PVM
                && winner.filter(team -> team == FightTeam.CHALLENGERS).isPresent()
                ? dungeons.flatMap(found -> found.nextRoomAfterVictory(running.map().id()))
                : Optional.empty();
        for (Fighter fighter : fight.fighters()) {
            if (fighter.isPlayer() && !fight.isSummon(fighter.id()) && !running.departed(fighter.id())) {
                fightsByCharacter.remove(new CharacterId(fighter.id()), running);
                FightSteps.attempt("return of fighter " + fighter.id(),
                        () -> sendBack(running, fighter, winner,
                                nextRoom.or(() -> originOf(running, fighter.id())), nextRoom.isPresent()));
                fightFought(fight, new CharacterId(fighter.id()));
                returnListeners.forEach(listener -> FightSteps.attempt("way out of fighter " + fighter.id(),
                        () -> listener.accept(new CharacterId(fighter.id()))));
            }
        }
        spectators.dismiss(running, winner.isEmpty());
        spectators.showFightCount(running.map().id());
        running.siege().ifPresent(siege -> siege.ended(winner));
        fight.group().ifPresent(group -> {
            if (winner.filter(team -> team == FightTeam.CHALLENGERS).isEmpty()) {
                showGroup(running.map(), populations.returnGroup(running.map(), group));
            } else {
                scheduler.schedule(populations.returnDelayOf(running.map(), group, RESPAWN_TIME),
                        () -> populations.respawn(running.map(), group)
                                .ifPresent(respawned -> showGroup(running.map(), respawned)));
            }
        });
    }

    /** Un défi ne compte pas : personne n'y perd rien. */
    private void fightLost(Fight fight, CharacterId id) {
        if (fight.type() != FightType.CHALLENGE) {
            defeatListeners.forEach(listener -> FightSteps.attempt("defeat of fighter " + id.value(),
                    () -> listener.accept(id)));
        }
    }

    private void fightFought(Fight fight, CharacterId id) {
        if (fight.type() != FightType.CHALLENGE) {
            participationListeners.forEach(listener -> FightSteps.attempt("fight of fighter " + id.value(),
                    () -> listener.accept(id)));
        }
    }

    /** D'où vient le défenseur d'un percepteur ou d'un prisme ; vide pour tous les autres, déjà sur leur carte. */
    private static Optional<MapPosition> originOf(RunningFight running, long fighterId) {
        return running.siege().flatMap(siege -> siege.originOf(fighterId));
    }

    /**
     * @param destination où va un vainqueur ; vide s'il reste sur la carte du combat
     * @param dungeonRoom cette destination est la salle suivante du donjon
     */
    private void sendBack(RunningFight running, Fighter fighter, Optional<FightTeam> winner,
                          Optional<MapPosition> destination, boolean dungeonRoom) {
        Fight fight = running.fight();
        CharacterId id = new CharacterId(fighter.id());
        boolean lost = winner.map(team -> team != fighter.team()).orElse(true);
        boolean keepsLife = fight.type() != FightType.CHALLENGE;
        if (lost && keepsLife) {
            // Défaite (ou fuite) : de l'énergie perdue, puis le point de sauvegarde ou la tombe.
            fightLost(fight, id);
            MapPosition sentTo = captures.hold(fight, fighter,
                    defeats.suffer(id, winner.isPresent() ? running.extraEnergyLoss() : 0));
            presence.find(id).ifPresentOrElse(
                    player -> rejoinMap(player, fighter, Optional.of(sentTo), true),
                    () -> keepLife(id, fighter));
        } else {
            destination.filter(room -> dungeonRoom).ifPresent(room -> dungeons.orElseThrow().enter(id, room));
            presence.find(id).ifPresent(player -> rejoinMap(player, fighter, destination, keepsLife));
        }
    }

    private void showGroup(GameMap map, MonsterGroup group) {
        GameNotification appeared = new MapNotification.InhabitantsAppeared(List.of(), List.of(group));
        presence.playersOn(map.id()).forEach(other -> other.connection().notify(appeared));
    }

    private void rejoinMap(OnlinePlayer player, Fighter fighter, Optional<MapPosition> sentTo, boolean keepsLife) {
        if (keepsLife) {
            keepLife(player.character().id(), fighter);
        }
        OnlinePlayer current = presence.find(player.character().id()).orElse(player).inFight(false);
        OnlinePlayer back = sentTo.map(position -> current.standingAt(position, current.orientation())).orElse(current);
        presence.place(back);
        MapPosition position = back.character().position();
        GameNotification appeared = new MapNotification.PlayerAppeared(back.toActor());
        presence.playersOn(position.mapId()).stream()
                .filter(other -> !other.character().id().equals(back.character().id()))
                .forEach(other -> other.connection().notify(appeared));
    }

    private static String nameOf(Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Player player ? player.character().name().value()
                : String.valueOf(fighter.id());
    }

    /** La vie du combat devient celle du personnage ; la régénération repart de la fin du combat. */
    private void keepLife(CharacterId id, Fighter fighter) {
        progressions.find(id).ifPresent(character -> {
            int roleplayMaxLife = inventories.sheetOf(character, inventories.of(id)).characteristics().maxLife();
            lives.setLifeLost(id, Math.max(0, roleplayMaxLife - Math.max(1, fighter.life())));
        });
    }

    // ------------------------------------------------------------------ outils

    /** Fait suivre ce qui se passe par les challenges, ceux de succès compris. */
    private void watchChallenges(RunningFight running, Function<FightChallenges, List<ChallengeUpdate>> event) {
        running.challenges().ifPresent(found -> showChallenges(running, found, event.apply(found)));
        running.trials().ifPresent(found -> showChallenges(running, found, event.apply(found)));
    }

    /** Les joueurs voient les challenges réussis ou ratés, et les nouvelles cibles. */
    private void showChallenges(RunningFight running, FightChallenges challenges, List<ChallengeUpdate> updates) {
        for (ChallengeUpdate update : updates) {
            notifyPlayers(running, switch (update) {
                case ChallengeUpdate.TargetDesignated target ->
                        new FightNotification.ChallengeTargetShown(target.fighterId(), target.cellId());
                case ChallengeUpdate.Succeeded succeeded ->
                        new FightNotification.ChallengeResolved(challenges.numberOf(succeeded.type()), true);
                case ChallengeUpdate.Failed failed ->
                        new FightNotification.ChallengeResolved(challenges.numberOf(failed.type()), false);
            });
        }
    }

    private void withFight(CharacterId characterId, Consumer<RunningFight> action) {
        RunningFight running = fightsByCharacter.get(characterId);
        if (running == null) {
            return;
        }
        synchronized (running) {
            if (running.active()) {
                action.accept(running);
            }
        }
    }

    void notifyPlayers(RunningFight running, GameNotification notification) {
        for (Fighter fighter : running.fight().fighters()) {
            if (fighter.isPlayer() && !running.departed(fighter.id())) {
                presence.find(new CharacterId(fighter.id()))
                        .ifPresent(player -> player.connection().notify(notification));
            }
        }
        spectators.notifySpectators(running, notification);
    }
}
