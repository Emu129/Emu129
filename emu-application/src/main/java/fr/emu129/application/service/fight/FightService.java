package fr.emu129.application.service.fight;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.mount.RiderExperience;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.ai.MonsterAi;
import fr.emu129.domain.ai.core.AiStep;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightFormulas;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlacement;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.Gear;
import fr.emu129.domain.fight.GearSpellModifiers;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.fight.challenge.ChallengeUpdate;
import fr.emu129.domain.fight.challenge.FightChallenges;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.Stat;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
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

    private static final System.Logger LOGGER = System.getLogger(FightService.class.getName());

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
    /** Expérience comme sur les serveurs officiels. */
    private static final double EXPERIENCE_RATE = 1.0;
    /** Challenges tirés pour un combat contre des monstres (deux en donjon, quand les donjons existeront). */
    static final int CHALLENGES_PER_FIGHT = 1;
    /** Cellules de placement générées par équipe, pour une carte qui n'en a pas. */
    static final int GENERATED_PLACES_PER_TEAM = 8;
    /** Monstre dont la base n'a pas les caractéristiques du grade : de quoi combattre quand même. */
    private static final int FALLBACK_LIFE_PER_LEVEL = 10;
    private static final int FALLBACK_ACTION_POINTS = 6;
    private static final int FALLBACK_MOVEMENT_POINTS = 3;
    private static final int PERCENT = 100;
    /** Tours qu'un joueur déconnecté peut manquer avant d'être compté hors de combat. */
    static final int MAX_MISSED_TURNS = 20;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final CombatDataRepository combatData;
    private final MonsterRepository monsters;
    private final Inventories inventories;
    private final SpellbookRepository spellbooks;
    private final Lives lives;
    private final Progressions progressions;
    private final Gifts gifts;
    private final SavePoints savePoints;
    private final FightScheduler scheduler;
    private final Optional<Dungeons> dungeons;
    private final Clock clock;
    private final RandomGenerator random;
    private final MonsterAi monsterAi = new MonsterAi();
    private final AtomicInteger nextFightId = new AtomicInteger(1);
    private final Map<CharacterId, Running> fightsByCharacter = new ConcurrentHashMap<>();
    /** Défis en attente de réponse : qui défie qui. */
    private final Map<CharacterId, CharacterId> challenges = new ConcurrentHashMap<>();
    private final RiderExperience riderExperience;
    /** Prévenus des monstres vaincus par chaque joueur vainqueur (objectifs de quête). */
    private final List<BiConsumer<CharacterId, Map<Integer, Integer>>> victoryListeners =
            new CopyOnWriteArrayList<>();

    public FightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                        CombatDataRepository combatData, MonsterRepository monsters, Inventories inventories,
                        SpellbookRepository spellbooks, Lives lives, Progressions progressions, Gifts gifts,
                        SavePoints savePoints, FightScheduler scheduler, Clock clock, RandomGenerator random) {
        this(presence, maps, populations, combatData, monsters, inventories, spellbooks, lives, progressions, gifts,
                savePoints, scheduler, Optional.empty(), clock, random);
    }

    /** @param dungeons salles de donjon, où une victoire fait passer à la suivante ; vide sans donjons */
    public FightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                        CombatDataRepository combatData, MonsterRepository monsters, Inventories inventories,
                        SpellbookRepository spellbooks, Lives lives, Progressions progressions, Gifts gifts,
                        SavePoints savePoints, FightScheduler scheduler, Optional<Dungeons> dungeons, Clock clock,
                        RandomGenerator random) {
        this(presence, maps, populations, combatData, monsters, inventories, spellbooks, lives, progressions, gifts,
                savePoints, scheduler, dungeons, clock, random, RiderExperience.NONE);
    }

    /**
     * @param dungeons        salles de donjon, où une victoire fait passer à la suivante ; vide sans donjons
     * @param riderExperience part de l'expérience des vainqueurs que prend la dragodinde qu'ils chevauchent
     */
    public FightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                        CombatDataRepository combatData, MonsterRepository monsters, Inventories inventories,
                        SpellbookRepository spellbooks, Lives lives, Progressions progressions, Gifts gifts,
                        SavePoints savePoints, FightScheduler scheduler, Optional<Dungeons> dungeons, Clock clock,
                        RandomGenerator random, RiderExperience riderExperience) {
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
        this.riderExperience = Objects.requireNonNull(riderExperience, "riderExperience");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.combatData = Objects.requireNonNull(combatData, "combatData");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Appelle listener pour chaque joueur vainqueur d'un combat contre des monstres, avec le nombre de monstres
     * vaincus de chaque espèce (invocations exclues).
     */
    public void onMonstersDefeated(BiConsumer<CharacterId, Map<Integer, Integer>> listener) {
        victoryListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Sorts des pièges et glyphes, monstres invoqués : lus dans les données de combat. */
    private final CombatCatalog catalog = new CombatCatalog() {
        @Override
        public Optional<SpellLevel> spellLevel(int spellId, int level) {
            return combatData.findSpell(spellId).flatMap(spell -> spell.level(level));
        }

        @Override
        public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
            MonsterTemplate template = monsters.findMonsters(List.of(monsterId)).get(monsterId);
            if (template == null) {
                return Optional.empty();
            }
            Optional<MonsterGradeStats> stats = combatData.findMonsterGrades(monsterId).stream()
                    .filter(found -> found.grade() == grade).findFirst();
            int level = stats.map(MonsterGradeStats::level).orElse(1);
            Fighter monster = monsterFighter(id, new MonsterGroup.Member(template, level), cellId);
            return Optional.of(team == monster.team() ? monster : monster.inTeam(team));
        }
    };

    // ------------------------------------------------------------------ engagement

    @Override
    public boolean engageMonsters(CharacterId characterId) {
        Optional<OnlinePlayer> found = presence.find(characterId);
        if (found.isEmpty() || found.get().fighting() || found.get().movement().isPresent()
                || fightsByCharacter.containsKey(characterId)) {
            return false;
        }
        OnlinePlayer player = found.get();
        Optional<GameMap> map = maps.findById(player.mapId());
        if (map.isEmpty()) {
            return false;
        }
        MapLayout layout = MapLayout.of(map.get());
        Optional<MonsterGroup> target = populations.ifPopulated(player.mapId()).stream()
                .flatMap(population -> population.monsterGroups().stream())
                .filter(group -> group.cellId() == player.cellId()
                        || layout.areNeighbours(group.cellId(), player.cellId()))
                .findFirst();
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
        start(player, map.get(), layout, group.get(), places.get());
        return true;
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

    private void start(OnlinePlayer player, GameMap map, MapLayout layout, MonsterGroup group, FightPlaces places) {
        List<Integer> challengerCells = shuffled(places.challengers());
        List<Integer> defenderCells = shuffled(places.defenders());
        List<Fighter> fighters = new ArrayList<>();
        fighters.add(playerFighter(player, challengerCells.getFirst()));
        for (int i = 0; i < group.members().size(); i++) {
            fighters.add(monsterFighter(-(i + 1), group.members().get(i), defenderCells.get(i)));
        }
        Fight fight = new Fight(nextFightId.getAndIncrement(), map.id(), group, places, fighters);
        fight.useCatalog(catalog);
        Running running = new Running(fight, map, new FightGrid(layout), player.character().id().value(),
                clock.instant());
        running.starBonus(populations.starBonus(group));
        synchronized (running) {
            fightsByCharacter.put(player.character().id(), running);
            presence.place(player.inFight(true));
            GameNotification playerGone = new GameNotification.PlayerDisappeared(player.character().id());
            GameNotification groupGone = new GameNotification.InhabitantRemoved(group.actorId());
            presence.playersOn(map.id()).forEach(other -> {
                other.connection().notify(playerGone);
                other.connection().notify(groupGone);
            });
            player.connection().notify(new GameNotification.FightJoined(FightTeam.CHALLENGERS, places,
                    (int) PLACEMENT_TIME.toMillis(), FightType.PVM));
            player.connection().notify(new GameNotification.FightersShown(fight.fighters()));
            running.plantFlags(player.cellId(), group.actorId(), group.cellId());
            GameNotification flags = flagsOf(running);
            presence.playersOn(map.id()).stream().filter(other -> !other.fighting())
                    .forEach(other -> other.connection().notify(flags));
        }
        scheduler.schedule(PLACEMENT_TIME, () -> {
            synchronized (running) {
                if (running.active() && fight.state() == Fight.State.PLACEMENT) {
                    beginFight(running);
                }
            }
        });
    }

    // ------------------------------------------------------------------ entre joueurs

    @Override
    public boolean challenge(CharacterId characterId, CharacterId targetId) {
        Optional<OnlinePlayer[]> pair = opponents(characterId, targetId);
        if (pair.isEmpty() || challenges.containsKey(characterId) || challenges.containsValue(targetId)) {
            return false;
        }
        challenges.put(characterId, targetId);
        GameNotification proposed = new GameNotification.ChallengeProposed(characterId.value(), targetId.value());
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
        GameNotification answer = new GameNotification.ChallengeAnswered(challenger.value(), target.value(),
                accepted && pair.isPresent());
        presence.find(challenger).ifPresent(player -> presence.playersOn(player.mapId())
                .forEach(other -> other.connection().notify(answer)));
        if (accepted) {
            pair.ifPresent(players -> startBetweenPlayers(FightType.CHALLENGE, players[0], players[1]));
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
        if (pair.isEmpty()) {
            return false;
        }
        GameNotification aggressed = new GameNotification.PlayerAggressed(characterId.value(), targetId.value());
        presence.playersOn(pair.get()[0].mapId()).forEach(other -> other.connection().notify(aggressed));
        startBetweenPlayers(FightType.AGGRESSION, pair.get()[0], pair.get()[1]);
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

    private boolean free(OnlinePlayer player) {
        return !player.fighting() && player.movement().isEmpty()
                && !fightsByCharacter.containsKey(player.character().id());
    }

    /** Combat entre deux joueurs : celui qui attaque d'un côté, l'autre en face. */
    private void startBetweenPlayers(FightType type, OnlinePlayer attacker, OnlinePlayer target) {
        Optional<GameMap> map = maps.findById(attacker.mapId());
        if (map.isEmpty()) {
            return;
        }
        MapLayout layout = MapLayout.of(map.get());
        FightPlaces places = maps.findFightPlaces(map.get().id()).filter(stored -> stored.fits(1, 1))
                .orElseGet(() -> FightPlacement.around(layout, attacker.cellId(), target.cellId(),
                        GENERATED_PLACES_PER_TEAM));
        if (!places.fits(1, 1)) {
            return;
        }
        List<Fighter> fighters = List.of(
                playerFighter(attacker, shuffled(places.challengers()).getFirst()),
                playerFighter(target, shuffled(places.defenders()).getFirst()).inTeam(FightTeam.DEFENDERS));
        Fight fight = new Fight(nextFightId.getAndIncrement(), map.get().id(), type, Optional.empty(), places,
                fighters);
        fight.useCatalog(catalog);
        Running running = new Running(fight, map.get(), new FightGrid(layout), attacker.character().id().value(),
                clock.instant());
        synchronized (running) {
            for (OnlinePlayer player : List.of(attacker, target)) {
                fightsByCharacter.put(player.character().id(), running);
                presence.place(player.inFight(true));
                GameNotification gone = new GameNotification.PlayerDisappeared(player.character().id());
                presence.playersOn(map.get().id()).forEach(other -> other.connection().notify(gone));
            }
            for (Fighter fighter : fighters) {
                presence.find(new CharacterId(fighter.id())).ifPresent(player -> {
                    player.connection().notify(new GameNotification.FightJoined(fighter.team(), places,
                            (int) PLACEMENT_TIME.toMillis(), type));
                    player.connection().notify(new GameNotification.FightersShown(fight.fighters()));
                });
            }
        }
        scheduler.schedule(PLACEMENT_TIME, () -> {
            synchronized (running) {
                if (running.active() && fight.state() == Fight.State.PLACEMENT) {
                    beginFight(running);
                }
            }
        });
    }

    private List<Integer> shuffled(List<Integer> cells) {
        List<Integer> copy = new ArrayList<>(cells);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Integer swapped = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, swapped);
        }
        return copy;
    }

    private Fighter playerFighter(OnlinePlayer player, int cellId) {
        Inventory inventory = inventories.of(player.character().id());
        CharacterSheet sheet = inventories.sheetOf(player.character(), inventory);
        Characteristics stats = sheet.characteristics();
        Resistances resistances = new Resistances(stats.total(Stat.NEUTRAL_RESISTANCE_PERCENT),
                stats.total(Stat.EARTH_RESISTANCE_PERCENT), stats.total(Stat.FIRE_RESISTANCE_PERCENT),
                stats.total(Stat.WATER_RESISTANCE_PERCENT), stats.total(Stat.AIR_RESISTANCE_PERCENT),
                stats.total(Stat.ACTION_POINT_DODGE), stats.total(Stat.MOVEMENT_POINT_DODGE));
        FighterStats fighterStats = new FighterStats(stats.total(Stat.STRENGTH), stats.total(Stat.INTELLIGENCE),
                stats.total(Stat.CHANCE), stats.total(Stat.AGILITY), stats.total(Stat.DAMAGE),
                stats.total(Stat.DAMAGE_PERCENT), stats.total(Stat.HEALS), stats.total(Stat.CRITICAL_HITS),
                stats.total(Stat.RANGE), stats.total(Stat.NEUTRAL_RESISTANCE), stats.total(Stat.EARTH_RESISTANCE),
                stats.total(Stat.FIRE_RESISTANCE), stats.total(Stat.WATER_RESISTANCE),
                stats.total(Stat.AIR_RESISTANCE), stats.total(Stat.WISDOM), stats.prospection());
        List<ItemEffect> worn = inventory.items().stream().filter(Item::isEquipped)
                .flatMap(item -> item.effects().stream()).toList();
        Map<Integer, SpellLevel> spells = new HashMap<>();
        for (SpellSlot slot : spellbooks.load(player.character().id()).slots()) {
            combatData.findSpell(slot.spellId()).flatMap(spell -> spell.level(slot.level()))
                    .ifPresent(level -> spells.put(slot.spellId(), GearSpellModifiers.apply(level, worn)));
        }
        int maxLife = Math.max(1, stats.maxLife());
        return new Fighter(player.character().id().value(), FightTeam.CHALLENGERS,
                new Combatant.Player(sheet.character(), player.accessories(), player.mount(), weaponOf(inventory),
                        gearOf(stats)),
                sheet.character().level().value(),
                cellId, Math.clamp(stats.life(), 1, maxLife), maxLife, Math.max(0, stats.actionPoints()),
                Math.max(0, stats.movementPoints()), stats.initiative(), resistances, fighterStats, spells, false,
                false);
    }

    /** Ce que l'équipement apporte en combat en plus des caractéristiques de la fiche. */
    private static Gear gearOf(Characteristics stats) {
        return new Gear(stats.total(Stat.PHYSICAL_DAMAGE), stats.total(Stat.PHYSICAL_REDUCTION),
                stats.total(Stat.MAGIC_REDUCTION), stats.total(Stat.CRITICAL_FAILURES), stats.total(Stat.SUMMONS),
                stats.total(Stat.DAMAGE_REFLECTION), stats.total(Stat.TRAP_DAMAGE),
                stats.total(Stat.TRAP_DAMAGE_PERCENT),
                new Gear.Elemental(stats.total(Stat.NEUTRAL_PVP_RESISTANCE_PERCENT),
                        stats.total(Stat.EARTH_PVP_RESISTANCE_PERCENT), stats.total(Stat.FIRE_PVP_RESISTANCE_PERCENT),
                        stats.total(Stat.WATER_PVP_RESISTANCE_PERCENT), stats.total(Stat.AIR_PVP_RESISTANCE_PERCENT)),
                new Gear.Elemental(stats.total(Stat.NEUTRAL_PVP_RESISTANCE), stats.total(Stat.EARTH_PVP_RESISTANCE),
                        stats.total(Stat.FIRE_PVP_RESISTANCE), stats.total(Stat.WATER_PVP_RESISTANCE),
                        stats.total(Stat.AIR_PVP_RESISTANCE)));
    }

    /** L'arme portée, avec ses effets d'exemplaire (forgemagie comprise) ; vide à mains nues. */
    private Optional<Weapon> weaponOf(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.WEAPON).flatMap(item -> combatData.findWeapon(item.template().id())
                .map(stats -> new Weapon(item.template().id(), item.template().typeId(), stats, item.effects())));
    }

    private Fighter monsterFighter(long id, MonsterGroup.Member member, int cellId) {
        Optional<MonsterGradeStats> grade = combatData.findMonsterGrades(member.monster().id()).stream()
                .filter(stats -> stats.level() == member.level())
                .findFirst();
        if (grade.isEmpty()) {
            int life = Math.max(1, member.level() * FALLBACK_LIFE_PER_LEVEL);
            return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(member.monster(), 1), member.level(),
                    cellId, life, life, FALLBACK_ACTION_POINTS, FALLBACK_MOVEMENT_POINTS, 0, Resistances.NONE,
                    FighterStats.NONE, Map.of(), true, false);
        }
        MonsterGradeStats stats = grade.get();
        int life = Math.max(1, stats.life());
        MonsterGradeStats.MonsterCharacteristics characteristics = stats.characteristics();
        FighterStats fighterStats = FighterStats.ofCharacteristics(characteristics.strength(),
                characteristics.intelligence(), characteristics.chance(), characteristics.agility());
        Map<Integer, SpellLevel> spells = new HashMap<>();
        for (MonsterGradeStats.MonsterSpell known : stats.spells()) {
            combatData.findSpell(known.spellId()).flatMap(spell -> spell.level(known.level()))
                    .ifPresent(level -> spells.put(known.spellId(), level));
        }
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(member.monster(), stats.grade()),
                member.level(), cellId, life, life, stats.actionPoints(), stats.movementPoints(), stats.initiative(),
                stats.resistances(), fighterStats, spells, true, false);
    }

    // ------------------------------------------------------------------ placement

    @Override
    public boolean isFighting(CharacterId characterId) {
        return fightsByCharacter.containsKey(characterId);
    }

    @Override
    public void changePlace(CharacterId characterId, int cellId) {
        withFight(characterId, running -> {
            if (running.fight().changePlace(characterId.value(), cellId)) {
                notifyPlayers(running, new GameNotification.FighterPlaced(characterId.value(), cellId));
            }
        });
    }

    @Override
    public void setReady(CharacterId characterId, boolean ready) {
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.setReady(characterId.value(), ready)) {
                notifyPlayers(running, new GameNotification.FighterReadinessChanged(characterId.value(), ready));
                if (fight.everyPlayerReady()) {
                    beginFight(running);
                }
            }
        });
    }

    @Override
    public void showFighters(CharacterId characterId) {
        withFight(characterId, running -> presence.find(characterId).ifPresent(player -> {
            Fight fight = running.fight();
            player.connection().notify(new GameNotification.FightersShown(fight.fighters()));
            if (fight.state() == Fight.State.ACTIVE) {
                // Retour en plein combat : le combat a déjà commencé, et quelqu'un joue.
                player.connection().notify(new GameNotification.FightStarted(fight.fighters(), fight.order()));
                Map<Long, List<Buff>> buffs = new LinkedHashMap<>();
                // L'état « Chevauchant » est déjà remontré avec le début du combat
                fight.fighters().stream().filter(Fighter::alive).forEach(fighter -> {
                    List<Buff> shown = fight.buffs(fighter.id()).stream()
                            .filter(buff -> !Fight.isRidingState(buff)).toList();
                    if (!shown.isEmpty()) {
                        buffs.put(fighter.id(), shown);
                    }
                });
                if (!buffs.isEmpty()) {
                    player.connection().notify(new GameNotification.BuffsShown(buffs));
                }
                fight.current().ifPresent(current -> player.connection().notify(
                        new GameNotification.TurnStarted(current.id(), (int) TURN_TIME.toMillis())));
            }
        }));
    }

    @Override
    public void disconnect(CharacterId characterId) {
        cancelChallengesOf(characterId);
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.state() != Fight.State.ACTIVE) {
                if (fight.type() == FightType.PVM && otherPlayers(running, characterId.value()) > 0) {
                    leavePlacement(running, characterId);
                } else {
                    close(running, Optional.empty());
                }
                return;
            }
            running.disconnect(characterId.value());
            notifyPlayers(running, new GameNotification.FighterDisconnected(characterId.value(),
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
            GameNotification gone = new GameNotification.PlayerDisappeared(characterId);
            presence.playersOn(running.map().id()).stream()
                    .filter(other -> !other.character().id().equals(characterId))
                    .forEach(other -> other.connection().notify(gone));
            Fighter fighter = running.fight().fighter(characterId.value()).orElseThrow();
            player.get().connection().notify(new GameNotification.FightJoined(fighter.team(),
                    running.fight().places(), 0, running.fight().type()));
        });
        return rejoined[0];
    }

    private void beginFight(Running running) {
        Fight fight = running.fight();
        fight.start();
        removeFlags(running);
        notifyPlayers(running, new GameNotification.FightStarted(fight.fighters(), fight.order()));
        if (fight.type() == FightType.PVM) {
            FightChallenges challenges = FightChallenges.draw(fight, CHALLENGES_PER_FIGHT, random);
            running.challenges(challenges);
            for (Challenge challenge : challenges.challenges()) {
                notifyPlayers(running, new GameNotification.ChallengeShown(challenge));
                challenge.target().ifPresent(target -> fight.fighter(target).ifPresent(found -> notifyPlayers(
                        running, new GameNotification.ChallengeTargetShown(found.id(), found.cellId()))));
            }
        }
        beginTurn(running);
    }

    // ------------------------------------------------------------------ tours

    private void beginTurn(Running running) {
        Fight fight = running.fight();
        Optional<Fighter> next = fight.beginNextTurn();
        if (next.isEmpty()) {
            return;
        }
        int turn = fight.turnCount();
        if (!attempt("turn of fighter " + next.get().id(), () -> playTurn(running, next.get(), turn))) {
            // Le combat ne doit pas rester figé : ce tour est écourté et la main passe au suivant.
            endTurnAfter(MONSTER_TURN_TIME, running, turn);
        }
    }

    private void playTurn(Running running, Fighter fighter, int turn) {
        Fight fight = running.fight();
        showEndedBuffs(running);
        notifyPlayers(running, new GameNotification.TurnStarted(fighter.id(), (int) TURN_TIME.toMillis()));
        running.challenges().ifPresent(challenges -> showChallenges(running,
                challenges.turnStarted(fight, fighter.id())));
        List<Mark> expired = fight.takeExpiredMarks();
        if (!expired.isEmpty()) {
            notifyPlayers(running, new GameNotification.MarksRemoved(expired));
        }
        List<SpellCasting.Event> lasting = SpellCasting.startTurn(fight, running.grid(), fighter.id(), random);
        if (!lasting.isEmpty()) {
            notifyPlayers(running, new GameNotification.LastingEffectsTriggered(fighter.id(), lasting));
            running.challenges().ifPresent(challenges -> showChallenges(running,
                    challenges.effectsApplied(fight, fighter.id(), lasting)));
            afterAction(running, fighter.id(), false);
            if (!running.active() || fight.turnCount() != turn) {
                return;
            }
        }
        if (running.disconnected(fighter.id())) {
            if (running.missTurn(fighter.id()) > MAX_MISSED_TURNS) {
                fight.kill(fighter.id());
                fight.forbidRevival(fighter.id());
                notifyPlayers(running, new GameNotification.FighterAbandoned(fighter.id(), nameOf(fighter)));
                afterAction(running, fighter.id(), false);
            } else {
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
    private void endTurnAfter(Duration wait, Running running, int turn) {
        scheduler.schedule(wait, () -> {
            synchronized (running) {
                if (running.active() && running.fight().turnCount() == turn) {
                    endTurn(running);
                }
            }
        });
    }

    /**
     * Joue une étape du combat ; une erreur est notée et n'empêche pas la suite.
     *
     * @return faux si l'étape a échoué
     */
    private static boolean attempt(String step, Runnable action) {
        try {
            action.run();
            return true;
        } catch (RuntimeException failure) {
            LOGGER.log(System.Logger.Level.ERROR, "Fight step failed: " + step, failure);
            return false;
        }
    }

    /**
     * Le monstre joue tout son tour d'un coup ; les joueurs voient ses actions dans l'ordre.
     *
     * @return le temps à laisser avant de passer la main
     */
    private Duration playMonster(Running running, Fighter monster) {
        Fight fight = running.fight();
        Duration wait = MONSTER_TURN_TIME;
        for (AiStep action : monsterAi.play(fight, running.grid(), monster.id(), random)) {
            switch (action) {
                case AiStep.Move move -> {
                    notifyPlayers(running, new GameNotification.FighterMoving(monster.id(), move.path()));
                    notifyPlayers(running, new GameNotification.FighterMoved(monster.id(), move.cost()));
                    wait = wait.plus(MONSTER_STEP_TIME.multipliedBy(move.cost()));
                }
                case AiStep.Cast cast -> {
                    SpellCasting.Outcome.Cast done = cast.outcome();
                    stealKamas(running, done.events());
                    notifyPlayers(running, new GameNotification.SpellCast(monster.id(), cast.spellId(),
                            done.level().grade(), done.targetCell(), done.kind(), done.level().actionPoints(),
                            done.events(), animationOf(cast.spellId())));
                    running.challenges().ifPresent(challenges -> showChallenges(running,
                            challenges.spellCast(fight, monster.id(), done.level(), done.kind(), done.events())));
                    wait = wait.plus(MONSTER_CAST_TIME);
                }
                case AiStep.Tackled tackled -> notifyPlayers(running,
                        new GameNotification.FighterTackled(monster.id(), tackled.lostMovementPoints()));
                case AiStep.Trap trap -> {
                    notifyPlayers(running, new GameNotification.TrapTriggered(trap.triggered()));
                    running.challenges().ifPresent(challenges -> showChallenges(running,
                            challenges.effectsApplied(fight, monster.id(), trap.triggered().events())));
                    wait = wait.plus(MONSTER_CAST_TIME);
                }
            }
        }
        afterAction(running, monster.id(), false);
        return wait;
    }

    private void endTurn(Running running) {
        running.fight().current().ifPresent(fighter ->
                attempt("end of turn of fighter " + fighter.id(), () -> closeTurn(running, fighter)));
        if (running.active()) {
            beginTurn(running);
        }
    }

    /** Fin du tour d'un combattant : challenges et effets de fin de tour, qui peuvent terminer le combat. */
    private void closeTurn(Running running, Fighter fighter) {
        Fight fight = running.fight();
        fight.finishMove(fighter.id());
        running.challenges().ifPresent(challenges -> showChallenges(running,
                challenges.turnEnded(fight, running.grid(), fighter.id())));
        List<SpellCasting.Event> lasting = SpellCasting.endTurn(fight, fighter.id());
        if (!lasting.isEmpty()) {
            notifyPlayers(running, new GameNotification.LastingEffectsTriggered(fighter.id(), lasting));
            running.challenges().ifPresent(challenges -> showChallenges(running,
                    challenges.effectsApplied(fight, fighter.id(), lasting)));
            showEndedBuffs(running);
            Optional<FightTeam> winner = fight.winner();
            if (winner.isPresent()) {
                finishWith(running, winner.get());
                return;
            }
        }
        notifyPlayers(running, new GameNotification.TurnEnded(fighter.id(), fight.fighters()));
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
                notifyPlayers(running, new GameNotification.FighterMoving(characterId.value(), stopped));
            }
        });
        return moved[0];
    }

    /** Au contact d'ennemis, il faut d'abord leur échapper : sinon, plus de PM pour ce tour. */
    private boolean tackled(Running running, Fighter fighter) {
        List<Fighter> enemies = running.fight().adjacentEnemies(fighter.id(), running.grid());
        if (enemies.isEmpty()) {
            return false;
        }
        int escape = FightFormulas.escapeChance(fighter.stats().agility(),
                enemies.stream().map(enemy -> enemy.stats().agility()).toList());
        if (random.nextInt(PERCENT) < escape) {
            return false;
        }
        int lost = running.fight().tackle(fighter.id());
        notifyPlayers(running, new GameNotification.FighterTackled(fighter.id(), lost));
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
                notifyPlayers(running, new GameNotification.SpellCast(characterId.value(), spellId,
                        done.level().grade(), cellId, done.kind(), done.level().actionPoints(), done.events(),
                        animationOf(spellId)));
                running.challenges().ifPresent(challenges -> showChallenges(running, challenges.spellCast(fight,
                        characterId.value(), done.level(), done.kind(), done.events())));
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
                notifyPlayers(running, new GameNotification.SpellCast(characterId.value(), Weapon.SPELL_ID,
                        done.level().grade(), cellId, done.kind(), done.level().actionPoints(), done.events(),
                        SpellAnimation.NONE));
                running.challenges().ifPresent(challenges -> showChallenges(running, challenges.spellCast(fight,
                        characterId.value(), done.level(), done.kind(), done.events())));
                afterAction(running, characterId.value(), done.endsTurn());
            }
        });
        return attacked[0];
    }

    /**
     * Vol de kamas (Arnaque) : une victime joueur perd au plus ce qu'elle a ; un voleur joueur gagne ce qui a été
     * pris, ou tout le jet sur un monstre, qui n'a pas de bourse.
     */
    private void stealKamas(Running running, List<SpellCasting.Event> events) {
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
    private void afterAction(Running running, long actorId, boolean endsTurn) {
        Fight fight = running.fight();
        showEndedBuffs(running);
        Optional<FightTeam> winner = fight.winner();
        if (winner.isPresent()) {
            finishWith(running, winner.get());
            return;
        }
        if (fight.fighter(actorId).map(Fighter::dead).orElse(true)) {
            // Tombé pendant son propre tour : son tour s'arrête là.
            notifyPlayers(running, new GameNotification.TurnEnded(actorId, fight.fighters()));
            beginTurn(running);
        } else if (endsTurn) {
            endTurn(running);
        }
    }

    /** Les effets partis (fin de durée, mort de leur lanceur) se retirent de l'écran des joueurs. */
    private void showEndedBuffs(Running running) {
        List<Fight.EndedBuff> ended = running.fight().takeEndedBuffs();
        if (!ended.isEmpty()) {
            notifyPlayers(running, new GameNotification.BuffsEnded(ended));
        }
    }

    @Override
    public void finishMove(CharacterId characterId) {
        withFight(characterId, running -> running.fight().finishMove(characterId.value()).ifPresent(cost -> {
            notifyPlayers(running, new GameNotification.FighterMoved(characterId.value(), cost));
            SpellCasting.enterCell(running.fight(), running.grid(), characterId.value(), random).ifPresent(trap -> {
                notifyPlayers(running, new GameNotification.TrapTriggered(trap));
                running.challenges().ifPresent(challenges -> showChallenges(running,
                        challenges.effectsApplied(running.fight(), characterId.value(), trap.events())));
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
        withFight(characterId, running -> {
            Fight fight = running.fight();
            if (fight.type() != FightType.PVM) {
                // Entre joueurs, fuir (même pendant le placement), c'est perdre : l'autre équipe gagne.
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
            player.ifPresent(found -> found.connection().notify(new GameNotification.FightLeft()));
            close(running, Optional.empty());
        });
    }

    /** Les autres joueurs encore dans le combat (et debout, une fois le combat commencé). */
    private long otherPlayers(Running running, long fighterId) {
        Fight fight = running.fight();
        return fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && fighter.id() != fighterId && !running.departed(fighter.id()))
                .filter(fighter -> fight.state() == Fight.State.PLACEMENT || fighter.alive())
                .count();
    }

    /** Pendant le placement : le joueur sort du combat sans rien perdre et revient sur la carte. */
    private void leavePlacement(Running running, CharacterId characterId) {
        Fight fight = running.fight();
        Optional<Fighter> fighter = fight.fighter(characterId.value());
        if (fighter.isEmpty() || !fight.withdraw(characterId.value())) {
            return;
        }
        fightsByCharacter.remove(characterId, running);
        notifyPlayers(running, new GameNotification.PlayerDisappeared(characterId));
        notifyMap(running, new GameNotification.FightTeamChanged(running.leaderOf(fighter.get().team()), List.of(),
                List.of(characterId.value())));
        presence.find(characterId).ifPresent(player -> {
            player.connection().notify(new GameNotification.FightLeft());
            rejoinMap(player, fighter.get(), Optional.empty(), false);
        });
        if (fight.everyPlayerReady()) {
            beginFight(running);
        }
    }

    /** En plein combat : le joueur tombe, quitte le combat et retourne à son point de sauvegarde. */
    private void abandon(Running running, CharacterId characterId) {
        Fight fight = running.fight();
        long id = characterId.value();
        boolean hisTurn = fight.isTurnOf(id);
        fight.kill(id);
        fight.forbidRevival(id);
        Fighter fighter = fight.fighter(id).orElseThrow();
        notifyPlayers(running, new GameNotification.FighterFled(id, nameOf(fighter)));
        running.depart(id);
        fightsByCharacter.remove(characterId, running);
        MapPosition savePoint = savePoints.sendBack(characterId);
        presence.find(characterId).ifPresentOrElse(player -> {
            player.connection().notify(new GameNotification.FightLeft());
            rejoinMap(player, fighter, Optional.of(savePoint), true);
        }, () -> keepLife(characterId, fighter));
        if (hisTurn) {
            afterAction(running, id, false);
        } else {
            fight.winner().ifPresent(winner -> finishWith(running, winner));
        }
    }

    // ------------------------------------------------------------------ rejoindre un combat

    @Override
    public boolean joinFight(CharacterId characterId, int fightId, long teamId) {
        Optional<OnlinePlayer> found = presence.find(characterId).filter(this::free);
        Optional<Running> target = fightsByCharacter.values().stream()
                .filter(running -> running.fight().id() == fightId).findFirst();
        if (found.isEmpty() || target.isEmpty()) {
            return false;
        }
        Running running = target.get();
        synchronized (running) {
            Fight fight = running.fight();
            OnlinePlayer player = found.get();
            if (!running.active() || fight.type() != FightType.PVM || fight.state() != Fight.State.PLACEMENT
                    || fight.mapId() != player.mapId() || running.leaderOf(FightTeam.CHALLENGERS) != teamId) {
                return false;
            }
            List<Integer> free = shuffled(fight.freePlaces(FightTeam.CHALLENGERS));
            if (free.isEmpty()) {
                return false;
            }
            Fighter newcomer = playerFighter(player, free.getFirst());
            if (!fight.join(newcomer)) {
                return false;
            }
            notifyPlayers(running, new GameNotification.FightersShown(List.of(newcomer)));
            fightsByCharacter.put(characterId, running);
            presence.place(player.inFight(true));
            GameNotification gone = new GameNotification.PlayerDisappeared(characterId);
            presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(gone));
            notifyMap(running, new GameNotification.FightTeamChanged(teamId, List.of(newcomer), List.of()));
            player.connection().notify(new GameNotification.FightJoined(FightTeam.CHALLENGERS, fight.places(),
                    (int) PLACEMENT_TIME.toMillis(), FightType.PVM));
            player.connection().notify(new GameNotification.FightersShown(fight.fighters()));
            return true;
        }
    }

    @Override
    public int showFightsOnMap(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return 0;
        }
        List<Running> onMap = fightsByCharacter.values().stream().distinct()
                .filter(running -> running.fight().mapId() == player.get().mapId())
                .toList();
        int count = 0;
        for (Running running : onMap) {
            synchronized (running) {
                if (running.active()) {
                    count++;
                    if (running.flagsShown()) {
                        player.get().connection().notify(flagsOf(running));
                    }
                }
            }
        }
        return count;
    }

    private GameNotification flagsOf(Running running) {
        Fight fight = running.fight();
        List<GameNotification.FightFlag> flags = new ArrayList<>();
        for (FightTeam team : List.of(FightTeam.CHALLENGERS, FightTeam.DEFENDERS)) {
            List<Fighter> members = fight.fighters().stream()
                    .filter(fighter -> fighter.team() == team && !fight.isSummon(fighter.id())).toList();
            flags.add(new GameNotification.FightFlag(running.leaderOf(team), running.flagCellOf(team),
                    team == FightTeam.DEFENDERS && fight.type() == FightType.PVM, members));
        }
        return new GameNotification.FightFlagShown(fight.id(), fight.type(), flags);
    }

    private void removeFlags(Running running) {
        if (running.flagsShown()) {
            running.removeFlags();
            notifyMap(running, new GameNotification.FightFlagRemoved(running.fight().id()));
        }
    }

    /** Les joueurs de la carte qui ne sont pas en combat. */
    private void notifyMap(Running running, GameNotification notification) {
        presence.playersOn(running.map().id()).stream().filter(other -> !other.fighting())
                .forEach(other -> other.connection().notify(notification));
    }


    /**
     * Commande des maîtres du jeu : tous les monstres du combat tombent, le joueur gagne.
     *
     * @return faux s'il n'est pas en combat
     */
    public boolean winFight(CharacterId characterId) {
        boolean[] won = new boolean[1];
        withFight(characterId, running -> {
            running.fight().defeat(FightTeam.DEFENDERS);
            won[0] = true;
            finishWith(running, FightTeam.CHALLENGERS);
        });
        return won[0];
    }

    private void finishWith(Running running, FightTeam winner) {
        attempt("results", () -> shareResults(running, winner));
        close(running, Optional.of(winner));
    }

    private void shareResults(Running running, FightTeam winner) {
        Fight fight = running.fight();
        running.challenges().ifPresent(challenges -> showChallenges(running, challenges.fightEnded(fight, winner)));
        Map<Long, FightRewards.Reward> rewards = winner == FightTeam.CHALLENGERS && fight.type() == FightType.PVM
                ? reward(running) : Map.of();
        List<GameNotification.FightResult> results = fight.fighters().stream()
                .filter(fighter -> !fight.isSummon(fighter.id()))
                .map(fighter -> result(fighter, fighter.team() == winner,
                        rewards.getOrDefault(fighter.id(), FightRewards.Reward.NONE)))
                .toList();
        notifyPlayers(running, new GameNotification.FightEnded(
                Duration.between(running.startedAt(), clock.instant()).toMillis(), running.starBonus(),
                running.initiatorId(), results));
    }

    /** Les joueurs vainqueurs (sauf ceux qui ont abandonné) se partagent expérience, kamas et objets. */
    private Map<Long, FightRewards.Reward> reward(Running running) {
        Fight fight = running.fight();
        List<Fighter> winners = fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && fighter.team() == FightTeam.CHALLENGERS
                        && !fight.isSummon(fighter.id()) && !running.departed(fighter.id()))
                .toList();
        List<FightRewards.Defeated> defeated = new ArrayList<>();
        Map<Integer, MonsterLoot> loot = new HashMap<>();
        Map<Integer, Integer> defeatedSpecies = new HashMap<>();
        for (Fighter fighter : fight.fighters()) {
            if (fighter.combatant() instanceof Combatant.Monster monster && fighter.team() == FightTeam.DEFENDERS
                    && !fight.isSummon(fighter.id())) {
                int monsterId = monster.monster().id();
                defeatedSpecies.merge(monsterId, 1, Integer::sum);
                long experience = combatData.findMonsterGrades(monsterId).stream()
                        .filter(grade -> grade.level() == fighter.level())
                        .mapToLong(MonsterGradeStats::experience).findFirst().orElse(0);
                defeated.add(new FightRewards.Defeated(monsterId, fighter.level(), experience));
                loot.computeIfAbsent(monsterId, combatData::findMonsterLoot);
            }
        }
        int bonus = running.starBonus() + running.challenges().map(FightChallenges::bonus).orElse(0);
        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(winners, defeated, loot, EXPERIENCE_RATE,
                bonus, random);
        rewards.forEach((fighterId, reward) -> attempt("reward of fighter " + fighterId, () -> {
            CharacterId id = new CharacterId(fighterId);
            int riderLevel = progressions.find(id).map(character -> character.level().value()).orElse(1);
            progressions.gainExperience(id, riderExperience.keep(id, riderLevel, reward.experience()));
            if (reward.kamas() > 0) {
                gifts.giveKamas(id, reward.kamas());
            }
            reward.items().forEach((templateId, quantity) -> gifts.giveItem(id, templateId, quantity, false));
        }));
        winners.forEach(winner -> victoryListeners.forEach(listener -> attempt("victory of fighter " + winner.id(),
                () -> listener.accept(new CharacterId(winner.id()), Map.copyOf(defeatedSpecies)))));
        return rewards;
    }

    private GameNotification.FightResult result(Fighter fighter, boolean winner, FightRewards.Reward reward) {
        if (fighter.combatant() instanceof Combatant.Player player) {
            PlayerCharacter character = presence.find(player.character().id()).map(OnlinePlayer::character)
                    .or(() -> progressions.find(player.character().id())).orElse(player.character());
            CharacterSheet sheet = inventories.sheetOf(character, inventories.of(character.id()));
            return new GameNotification.FightResult(fighter, winner, sheet.experienceFloor(),
                    sheet.character().progress().experience(), sheet.experienceCeiling(), reward);
        }
        return new GameNotification.FightResult(fighter, winner, 0, 0, 0, FightRewards.Reward.NONE);
    }

    /**
     * Fin du combat : chacun retrouve la carte. Un perdant d'un combat contre des monstres ou d'une agression revient
     * à son point de sauvegarde ; après un défi, chacun garde la vie qu'il avait avant. Les vainqueurs d'une salle de
     * donjon passent dans la salle suivante.
     *
     * @param winner l'équipe gagnante ; vide si les joueurs ont fui (ils ont perdu)
     */
    private void close(Running running, Optional<FightTeam> winner) {
        Fight fight = running.fight();
        fight.finish();
        running.deactivate();
        attempt("flags", () -> removeFlags(running));
        // Victoire dans une salle de donjon : les vainqueurs passent ensemble à la salle suivante.
        Optional<MapPosition> nextRoom = fight.type() == FightType.PVM
                && winner.filter(team -> team == FightTeam.CHALLENGERS).isPresent()
                ? dungeons.flatMap(found -> found.nextRoomAfterVictory(running.map().id()))
                : Optional.empty();
        for (Fighter fighter : fight.fighters()) {
            if (fighter.isPlayer() && !fight.isSummon(fighter.id()) && !running.departed(fighter.id())) {
                fightsByCharacter.remove(new CharacterId(fighter.id()), running);
                attempt("return of fighter " + fighter.id(), () -> sendBack(fight, fighter, winner, nextRoom));
            }
        }
        fight.group().ifPresent(group -> {
            if (winner.filter(team -> team == FightTeam.CHALLENGERS).isEmpty()) {
                showGroup(running.map(), populations.returnGroup(running.map(), group));
            } else {
                scheduler.schedule(RESPAWN_TIME, () -> populations.respawn(running.map(), group)
                        .ifPresent(respawned -> showGroup(running.map(), respawned)));
            }
        });
    }

    private void sendBack(Fight fight, Fighter fighter, Optional<FightTeam> winner, Optional<MapPosition> nextRoom) {
        CharacterId id = new CharacterId(fighter.id());
        boolean lost = winner.map(team -> team != fighter.team()).orElse(true);
        boolean keepsLife = fight.type() != FightType.CHALLENGE;
        if (lost && keepsLife) {
            // Défaite (ou fuite) : retour au point de sauvegarde, avec ce qui lui reste de vie.
            MapPosition savePoint = savePoints.sendBack(id);
            presence.find(id).ifPresentOrElse(
                    player -> rejoinMap(player, fighter, Optional.of(savePoint), true),
                    () -> keepLife(id, fighter));
        } else {
            nextRoom.ifPresent(room -> dungeons.orElseThrow().enter(id, room));
            presence.find(id).ifPresent(player -> rejoinMap(player, fighter, nextRoom, keepsLife));
        }
    }

    private void showGroup(GameMap map, MonsterGroup group) {
        GameNotification appeared = new GameNotification.InhabitantsAppeared(List.of(), List.of(group));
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
        GameNotification appeared = new GameNotification.PlayerAppeared(back.toActor());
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

    /** Les joueurs voient les challenges réussis ou ratés, et les nouvelles cibles. */
    private void showChallenges(Running running, List<ChallengeUpdate> updates) {
        for (ChallengeUpdate update : updates) {
            notifyPlayers(running, switch (update) {
                case ChallengeUpdate.TargetDesignated target ->
                        new GameNotification.ChallengeTargetShown(target.fighterId(), target.cellId());
                case ChallengeUpdate.Succeeded succeeded ->
                        new GameNotification.ChallengeResolved(succeeded.type(), true);
                case ChallengeUpdate.Failed failed -> new GameNotification.ChallengeResolved(failed.type(), false);
            });
        }
    }

    private void withFight(CharacterId characterId, Consumer<Running> action) {
        Running running = fightsByCharacter.get(characterId);
        if (running == null) {
            return;
        }
        synchronized (running) {
            if (running.active()) {
                action.accept(running);
            }
        }
    }

    private void notifyPlayers(Running running, GameNotification notification) {
        for (Fighter fighter : running.fight().fighters()) {
            if (fighter.isPlayer() && !running.departed(fighter.id())) {
                presence.find(new CharacterId(fighter.id()))
                        .ifPresent(player -> player.connection().notify(notification));
            }
        }
    }

    /** Un combat en cours et ce qu'il faut garder à côté ; sert aussi de verrou. */
    private static final class Running {

        private final Fight fight;
        private final GameMap map;
        private final FightGrid grid;
        private final long initiatorId;
        private final Instant startedAt;
        private boolean active = true;
        /** Joueurs partis en plein combat, avec les tours qu'ils ont manqués depuis. */
        private final Map<Long, Integer> missedTurns = new HashMap<>();
        /** Joueurs qui ont abandonné : ils ne sont plus du combat, même s'ils y restent comme morts. */
        private final Set<Long> departed = new HashSet<>();
        /** Meneur et cellule des épées de chaque équipe tant que le combat est en placement ; vide sinon. */
        private long[] flags = new long[0];
        /** Bonus des étoiles du groupe attaqué, figé au début du combat. */
        private int starBonus;
        /** Challenges d'un combat contre des monstres, une fois le combat commencé. */
        private FightChallenges challenges;

        Running(Fight fight, GameMap map, FightGrid grid, long initiatorId, Instant startedAt) {
            this.fight = fight;
            this.map = map;
            this.grid = grid;
            this.initiatorId = initiatorId;
            this.startedAt = startedAt;
        }

        Fight fight() {
            return fight;
        }

        GameMap map() {
            return map;
        }

        MapLayout layout() {
            return grid.layout();
        }

        FightGrid grid() {
            return grid;
        }

        long initiatorId() {
            return initiatorId;
        }

        Instant startedAt() {
            return startedAt;
        }

        boolean active() {
            return active;
        }

        void deactivate() {
            active = false;
        }

        int starBonus() {
            return starBonus;
        }

        void starBonus(int bonus) {
            starBonus = bonus;
        }

        Optional<FightChallenges> challenges() {
            return Optional.ofNullable(challenges);
        }

        void challenges(FightChallenges drawn) {
            challenges = drawn;
        }


        void disconnect(long fighterId) {
            missedTurns.putIfAbsent(fighterId, 0);
        }

        /** Les épées des deux équipes : le meneur et la cellule de chacune, sur la carte. */
        void plantFlags(int challengersCell, long defendersLeader, int defendersCell) {
            flags = new long[] {initiatorId, challengersCell, defendersLeader, defendersCell};
        }

        boolean flagsShown() {
            return flags.length > 0;
        }

        void removeFlags() {
            flags = new long[0];
        }

        long leaderOf(FightTeam team) {
            if (flags.length == 0) {
                return team == FightTeam.CHALLENGERS ? initiatorId : 0;
            }
            return team == FightTeam.CHALLENGERS ? flags[0] : flags[2];
        }

        int flagCellOf(FightTeam team) {
            return (int) (team == FightTeam.CHALLENGERS ? flags[1] : flags[3]);
        }

        void depart(long fighterId) {
            departed.add(fighterId);
        }

        boolean departed(long fighterId) {
            return departed.contains(fighterId);
        }

        /** @return il était déconnecté */
        boolean reconnect(long fighterId) {
            return missedTurns.remove(fighterId) != null;
        }

        boolean disconnected(long fighterId) {
            return missedTurns.containsKey(fighterId);
        }

        /** @return les tours manqués, celui-ci compris */
        int missTurn(long fighterId) {
            return missedTurns.merge(fighterId, 1, Integer::sum);
        }
    }
}
