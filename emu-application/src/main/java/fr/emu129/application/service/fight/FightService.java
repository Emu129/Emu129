package fr.emu129.application.service.fight;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightFormulas;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlacement;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.item.Stat;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.PathStep;

/**
 * Combats d'un joueur contre un groupe de monstres : engagement, placement, tours et déplacements, fin du
 * combat, sorts (portée, ligne de vue, zones, dégâts, soins, coups critiques) et tacle. L'intelligence des
 * monstres et les gains viendront ensuite : pour l'instant, un monstre passe son tour.
 *
 * <p>Chaque combat n'est touché que par un fil à la fois (verrou sur le combat) : les demandes des joueurs et
 * les minuteurs peuvent arriver en même temps.
 */
public final class FightService implements FightUseCase {

    /** Temps de placement, comme sur les serveurs officiels. */
    public static final Duration PLACEMENT_TIME = Duration.ofSeconds(45);
    /** Temps d'un tour de joueur. */
    public static final Duration TURN_TIME = Duration.ofSeconds(30);
    /** Sans intelligence, un monstre rend la main après ce court délai. */
    public static final Duration MONSTER_TURN_TIME = Duration.ofMillis(800);
    /** Cellules de placement générées par équipe, pour une carte qui n'en a pas. */
    static final int GENERATED_PLACES_PER_TEAM = 8;
    /** Monstre dont la base n'a pas les caractéristiques du grade : de quoi combattre quand même. */
    private static final int FALLBACK_LIFE_PER_LEVEL = 10;
    private static final int FALLBACK_ACTION_POINTS = 6;
    private static final int FALLBACK_MOVEMENT_POINTS = 3;
    private static final int PERCENT = 100;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final CombatDataRepository combatData;
    private final Inventories inventories;
    private final SpellbookRepository spellbooks;
    private final Lives lives;
    private final FightScheduler scheduler;
    private final Clock clock;
    private final RandomGenerator random;
    private final AtomicInteger nextFightId = new AtomicInteger(1);
    private final Map<CharacterId, Running> fightsByCharacter = new ConcurrentHashMap<>();

    public FightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                        CombatDataRepository combatData, Inventories inventories, SpellbookRepository spellbooks,
                        Lives lives, FightScheduler scheduler, Clock clock, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.combatData = Objects.requireNonNull(combatData, "combatData");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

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
        Running running = new Running(fight, map, new FightGrid(layout), player.character().id().value(),
                clock.instant());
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
                    (int) PLACEMENT_TIME.toMillis()));
            player.connection().notify(new GameNotification.FightersShown(fight.fighters()));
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
        CharacterSheet sheet = inventories.sheetOf(player.character(), inventories.of(player.character().id()));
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
                stats.total(Stat.AIR_RESISTANCE));
        Map<Integer, SpellLevel> spells = new HashMap<>();
        for (SpellSlot slot : spellbooks.load(player.character().id()).slots()) {
            combatData.findSpell(slot.spellId()).flatMap(spell -> spell.level(slot.level()))
                    .ifPresent(level -> spells.put(slot.spellId(), level));
        }
        int maxLife = Math.max(1, stats.maxLife());
        return new Fighter(player.character().id().value(), FightTeam.CHALLENGERS,
                new Combatant.Player(sheet.character(), player.accessories()), sheet.character().level().value(),
                cellId, Math.clamp(stats.life(), 1, maxLife), maxLife, Math.max(0, stats.actionPoints()),
                Math.max(0, stats.movementPoints()), stats.initiative(), resistances, fighterStats, spells, false,
                false);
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
        withFight(characterId, running -> presence.find(characterId).ifPresent(player -> player.connection()
                .notify(new GameNotification.FightersShown(running.fight().fighters()))));
    }

    private void beginFight(Running running) {
        Fight fight = running.fight();
        fight.start();
        notifyPlayers(running, new GameNotification.FightStarted(fight.fighters(), fight.order()));
        beginTurn(running);
    }

    // ------------------------------------------------------------------ tours

    private void beginTurn(Running running) {
        Fight fight = running.fight();
        Optional<Fighter> next = fight.beginNextTurn();
        if (next.isEmpty()) {
            return;
        }
        Fighter fighter = next.get();
        notifyPlayers(running, new GameNotification.TurnStarted(fighter.id(), (int) TURN_TIME.toMillis()));
        int turn = fight.turnCount();
        scheduler.schedule(fighter.isPlayer() ? TURN_TIME : MONSTER_TURN_TIME, () -> {
            synchronized (running) {
                if (running.active() && fight.turnCount() == turn) {
                    endTurn(running);
                }
            }
        });
    }

    private void endTurn(Running running) {
        Fight fight = running.fight();
        fight.current().ifPresent(fighter -> {
            fight.finishMove(fighter.id());
            notifyPlayers(running, new GameNotification.TurnEnded(fighter.id(), fight.fighters()));
        });
        beginTurn(running);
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
            MovementPath stopped = fight.stopAtContact(characterId.value(), validated.get(), running.layout());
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
                notifyPlayers(running, new GameNotification.SpellCast(characterId.value(), spellId,
                        done.level().grade(), cellId, done.kind(), done.level().actionPoints(), done.events()));
                afterAction(running, characterId.value(), done.endsTurn());
            }
        });
        return cast[0];
    }

    /** Après un sort : le combat peut être fini, ou le tour du lanceur (tombé, ou échec critique). */
    private void afterAction(Running running, long actorId, boolean endsTurn) {
        Fight fight = running.fight();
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

    @Override
    public void finishMove(CharacterId characterId) {
        withFight(characterId, running -> running.fight().finishMove(characterId.value()).ifPresent(cost ->
                notifyPlayers(running, new GameNotification.FighterMoved(characterId.value(), cost))));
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
            Optional<OnlinePlayer> player = presence.find(characterId);
            player.ifPresent(found -> found.connection().notify(new GameNotification.FightLeft()));
            close(running, false);
        });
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
        Fight fight = running.fight();
        List<GameNotification.FightResult> results = fight.fighters().stream()
                .map(fighter -> result(fighter, fighter.team() == winner))
                .toList();
        notifyPlayers(running, new GameNotification.FightEnded(
                Duration.between(running.startedAt(), clock.instant()).toMillis(), running.initiatorId(), results));
        close(running, winner == FightTeam.CHALLENGERS);
    }

    private GameNotification.FightResult result(Fighter fighter, boolean winner) {
        if (fighter.combatant() instanceof Combatant.Player player) {
            CharacterSheet sheet = inventories.sheetOf(player.character(), inventories.of(player.character().id()));
            return new GameNotification.FightResult(fighter, winner, sheet.experienceFloor(),
                    sheet.character().progress().experience(), sheet.experienceCeiling());
        }
        return new GameNotification.FightResult(fighter, winner, 0, 0, 0);
    }

    /**
     * Le combat s'arrête : les joueurs reviennent sur la carte, là où ils se tenaient au début ; le groupe y
     * revient aussi s'il n'a pas été vaincu.
     */
    private void close(Running running, boolean groupDefeated) {
        Fight fight = running.fight();
        fight.finish();
        running.deactivate();
        for (Fighter fighter : fight.fighters()) {
            if (fighter.isPlayer()) {
                CharacterId id = new CharacterId(fighter.id());
                fightsByCharacter.remove(id, running);
                presence.find(id).ifPresent(player -> rejoinMap(player, fighter));
            }
        }
        if (!groupDefeated) {
            MonsterGroup back = populations.returnGroup(running.map(), fight.group());
            GameNotification appeared = new GameNotification.InhabitantsAppeared(List.of(), List.of(back));
            presence.playersOn(running.map().id()).forEach(other -> other.connection().notify(appeared));
        }
    }

    private void rejoinMap(OnlinePlayer player, Fighter fighter) {
        // La vie du combat devient celle du personnage ; la régénération repart de la fin du combat.
        int roleplayMaxLife = inventories.sheetOf(player.character(), inventories.of(player.character().id()))
                .characteristics().maxLife();
        lives.setLifeLost(player.character().id(), Math.max(0, roleplayMaxLife - Math.max(1, fighter.life())));
        OnlinePlayer back = presence.find(player.character().id()).orElse(player).inFight(false);
        presence.place(back);
        MapPosition position = back.character().position();
        GameNotification appeared = new GameNotification.PlayerAppeared(back.toActor());
        presence.playersOn(position.mapId()).stream()
                .filter(other -> !other.character().id().equals(back.character().id()))
                .forEach(other -> other.connection().notify(appeared));
    }

    // ------------------------------------------------------------------ outils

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
            if (fighter.isPlayer()) {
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
    }
}
