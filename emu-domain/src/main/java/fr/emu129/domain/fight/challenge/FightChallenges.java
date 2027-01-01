package fr.emu129.domain.fight.challenge;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.domain.character.Gender;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Les challenges d'un combat contre des monstres : tirés au début, suivis au fil des actions, réussis dès que
 * plus rien ne peut les faire échouer, au plus tard à la victoire.
 *
 * <p>Les « alliés » sont les personnages des joueurs (pas leurs invocations), les « adversaires » les monstres
 * du groupe (pas les leurs). Ce qu'une invocation fait compte pour celui qui l'a invoquée. Un monstre achevé
 * par un piège, un poison ou un glyphe l'est par celui dont c'est le tour, comme sur les serveurs de l'époque.
 *
 * <p>Le combat appelle {@link #turnStarted}, {@link #turnEnded}, {@link #spellCast} (sorts lancés),
 * {@link #effectsApplied} (pièges, effets qui durent) et {@link #fightEnded} ; chacun rend ce qu'il faut
 * montrer aux joueurs.
 */
public final class FightChallenges {

    /** Écart de niveau à partir duquel le joueur le plus faible est une mule. */
    private static final int MULE_LEVEL_GAP = 10;
    /** Tours laissés pour achever un allié contaminé. */
    private static final int CONTAMINATION_TURNS = 3;
    /** Un duo ou un trio doit gagner avant ce tour. */
    private static final int TRIAL_ROUNDS = 20;

    private final Map<ChallengeType, Tracked> tracked = new EnumMap<>(ChallengeType.class);
    private final RandomGenerator random;

    // Ce que les challenges retiennent du combat.
    private final Map<Long, Set<Integer>> spellsOfFight = new HashMap<>();
    private final Map<Long, Set<Integer>> spellsOfTurn = new HashMap<>();
    private final Map<Long, Integer> firstSpell = new HashMap<>();
    private final Map<Long, Long> attackerOf = new HashMap<>();
    private final Map<Long, Integer> kills = new HashMap<>();
    private final Set<Long> attacked = new HashSet<>();
    /** Tours commencés par chaque allié depuis qu'il a perdu de la vie. */
    private final Map<Long, Integer> contaminated = new HashMap<>();
    private Element element;
    /** Adversaires attaqués et pas encore achevés. */
    private final Set<Long> engaged = new HashSet<>();
    /** Numéro de chaque challenge dans le client, quand ce n'est pas celui de son type. */
    private final Map<ChallengeType, Integer> numbers = new EnumMap<>(ChallengeType.class);
    /** Le gardien de donjon, seule cible possible des challenges de succès ; vide pour les autres challenges. */
    private Long guardian;

    // Le tour en cours.
    private long turnFighter;
    private int turnStartCell = -1;
    private int turnStartMovementPoints;
    private int killsThisTurn;
    /** Le tour de combat où un adversaire est tombé pour la dernière fois ; 0 tant qu'aucun n'est tombé. */
    private int lastFallRound;

    private FightChallenges(List<ChallengeType> types, int monsters, RandomGenerator random) {
        this.random = random;
        for (ChallengeType type : types) {
            tracked.put(type, new Tracked(type.bonus(monsters)));
        }
    }

    /**
     * Tire les challenges d'un combat qui commence : parmi ceux que ces équipes peuvent réussir comme rater, et
     * compatibles entre eux.
     *
     * @param count nombre de challenges voulus (1, 2 en donjon) ; moins si trop peu conviennent
     */
    public static FightChallenges draw(Fight fight, int count, RandomGenerator random) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(random, "random");
        List<Fighter> allies = allies(fight);
        boolean bothSexes = allies.stream().map(FightChallenges::gender).flatMap(Optional::stream)
                .distinct().count() > 1;
        Set<Integer> castableSpells = new HashSet<>();
        allies.forEach(ally -> TeamAbilities.castable(ally).forEach(level -> castableSpells.add(level.spellId())));
        ChallengeType.Teams teams = new ChallengeType.Teams(allies.stream().map(Fighter::level).toList(),
                enemies(fight).stream().map(Fighter::level).toList(), bothSexes, hasMule(allies), castableSpells,
                TeamAbilities.of(fight, allies));
        List<ChallengeType> candidates = new ArrayList<>();
        for (ChallengeType type : ChallengeType.values()) {
            if (type.fits(teams)) {
                candidates.add(type);
            }
        }
        List<ChallengeType> chosen = new ArrayList<>();
        while (chosen.size() < count && !candidates.isEmpty()) {
            ChallengeType type = candidates.remove(random.nextInt(candidates.size()));
            if (chosen.stream().allMatch(type::compatibleWith)) {
                chosen.add(type);
            }
        }
        return of(fight, chosen, random);
    }

    /** Ces challenges-là, pour ce combat : leurs cibles sont désignées tout de suite. */
    public static FightChallenges of(Fight fight, List<ChallengeType> types, RandomGenerator random) {
        Objects.requireNonNull(fight, "fight");
        FightChallenges challenges = new FightChallenges(types, enemies(fight).size(),
                Objects.requireNonNull(random, "random"));
        for (ChallengeType type : types) {
            if (type.designatesTarget()) {
                challenges.designate(fight, type, new ArrayList<>());
            }
        }
        return challenges;
    }

    /**
     * Les challenges de succès d'un combat contre un gardien de donjon : ceux du client qui portent un autre numéro,
     * visent toujours le gardien et ne donnent pas de bonus.
     *
     * @param numbers    numéros dans le client ; ceux que le serveur ne sait pas suivre sont ignorés
     * @param guardianId le gardien, parmi les combattants
     */
    public static FightChallenges trials(Fight fight, Set<Integer> numbers, long guardianId, RandomGenerator random) {
        Map<ChallengeType, Integer> types = new EnumMap<>(ChallengeType.class);
        numbers.forEach(number -> Trials.typeOf(number).ifPresent(type -> types.put(type, number)));
        FightChallenges challenges = of(fight, List.of(), random);
        challenges.guardian = guardianId;
        challenges.numbers.putAll(types);
        types.keySet().forEach(type -> {
            challenges.tracked.put(type, new Tracked(0));
            if (type.designatesTarget()) {
                challenges.designate(fight, type, new ArrayList<>());
            }
        });
        return challenges;
    }

    /** Numéro de ce challenge dans le client. */
    public int numberOf(ChallengeType type) {
        return numbers.getOrDefault(type, type.id());
    }

    /** Numéros, dans le client, des challenges réussis. */
    public Set<Integer> succeeded() {
        Set<Integer> succeeded = new HashSet<>();
        tracked.forEach((type, state) -> {
            if (state.status == Challenge.Status.SUCCEEDED) {
                succeeded.add(numberOf(type));
            }
        });
        return succeeded;
    }

    /** Les challenges du combat, par numéro. */
    public List<Challenge> challenges() {
        List<Challenge> views = new ArrayList<>();
        tracked.forEach((type, state) -> views.add(new Challenge(type,
                state.target == null ? OptionalLong.empty() : OptionalLong.of(state.target), state.bonus,
                state.status)));
        return views;
    }

    /** Bonus en pour cent des challenges réussis. */
    public int bonus() {
        return tracked.values().stream().filter(state -> state.status == Challenge.Status.SUCCEEDED)
                .mapToInt(state -> state.bonus).sum();
    }

    /** Ce que les challenges retiennent de ce personnage et du combat, au moment où on le demande. */
    Memory memoryOf(Fight fight, long allyId) {
        return new Memory(spellsOfFight.getOrDefault(allyId, Set.of()), spellsOfTurn.getOrDefault(allyId, Set.of()),
                Optional.ofNullable(firstSpell.get(allyId)), Optional.ofNullable(element), engaged, turnStartCell,
                turnStartMovementPoints, allies(fight).stream()
                .filter(ally -> ally.id() != allyId && ally.alive())
                .anyMatch(ally -> hasFreshAttack(ally, spellsOfFight.getOrDefault(ally.id(), Set.of()))),
                fight.round() - lastFallRound);
    }

    /** Il lui reste une attaque à lancer qu'il n'a pas encore utilisée dans ce combat. */
    static boolean hasFreshAttack(Fighter ally, Set<Integer> used) {
        return TeamAbilities.castable(ally).stream()
                .anyMatch(level -> !used.contains(level.spellId()) && TeamAbilities.hurtsAtOnce(level));
    }

    // ------------------------------------------------------------------ tours

    /** Le tour de ce combattant commence (après que ses PM lui sont rendus). */
    public List<ChallengeUpdate> turnStarted(Fight fight, long fighterId) {
        List<ChallengeUpdate> updates = new ArrayList<>();
        Optional<Fighter> fighter = fight.fighter(fighterId);
        if (fighter.isEmpty()) {
            return updates;
        }
        if (isEnemy(fight, fighter.get()) && attacked.contains(fighterId)) {
            fail(ChallengeType.BLITZKRIEG, updates);
        }
        turnFighter = fighterId;
        turnStartCell = fighter.get().cellId();
        turnStartMovementPoints = fight.remainingMovementPoints();
        killsThisTurn = 0;
        spellsOfTurn.clear();
        if (isAlly(fight, fighter.get()) && running(ChallengeType.UNPREDICTABLE)) {
            designate(fight, ChallengeType.UNPREDICTABLE, updates);
        }
        countContaminatedTurn(fighterId, updates);
        return updates;
    }

    /** Un allié qui a perdu de la vie doit tomber avant d'avoir joué trois tours de plus. */
    private void countContaminatedTurn(long fighterId, List<ChallengeUpdate> updates) {
        Integer turns = contaminated.computeIfPresent(fighterId, (id, played) -> played + 1);
        if (turns != null && turns > CONTAMINATION_TURNS) {
            fail(ChallengeType.CONTAMINATION, updates);
        }
    }

    /** Le tour de ce combattant se termine normalement (temps écoulé ou tour passé), déplacement achevé. */
    public List<ChallengeUpdate> turnEnded(Fight fight, FightGrid grid, long fighterId) {
        List<ChallengeUpdate> updates = new ArrayList<>();
        Optional<Fighter> found = fight.fighter(fighterId);
        if (found.isEmpty() || fighterId != turnFighter || !isAlly(fight, found.get()) || found.get().dead()) {
            return updates;
        }
        Fighter fighter = found.get();
        int used = turnStartMovementPoints - fight.remainingMovementPoints();
        if (used != 1) {
            fail(ChallengeType.ZOMBIE, updates);
        }
        if (fighter.cellId() != turnStartCell) {
            fail(ChallengeType.STATUE, updates);
        }
        if (fight.remainingMovementPoints() > 0) {
            fail(ChallengeType.NOMAD, updates);
        }
        if (fight.remainingActionPoints() > 0) {
            fail(ChallengeType.PETULANT, updates);
        }
        boolean nextToEnemy = fight.fighters().stream().filter(Fighter::alive)
                .filter(other -> other.team() != fighter.team())
                .anyMatch(other -> grid.adjacent(fighter.cellId(), other.cellId()));
        boolean nextToAlly = fight.fighters().stream().filter(Fighter::alive)
                .filter(other -> other.team() == fighter.team() && other.id() != fighter.id())
                .anyMatch(other -> grid.adjacent(fighter.cellId(), other.cellId()));
        if (!nextToEnemy) {
            fail(ChallengeType.BOLD, updates);
        }
        if (nextToEnemy) {
            fail(ChallengeType.FAINTHEARTED, updates);
        }
        if (!nextToAlly) {
            fail(ChallengeType.STICKY, updates);
        }
        if (nextToAlly) {
            fail(ChallengeType.HERMIT, updates);
        }
        if (killsThisTurn == 1) {
            fail(ChallengeType.TWO_FOR_ONE, updates);
        }
        for (ChallengeType type : ChallengeType.values()) {
            if (type.requiredSpell().isPresent()
                    && fight.couldHaveCast(fighterId, type.requiredSpell().getAsInt())) {
                fail(type, updates);
            }
        }
        return updates;
    }

    // ------------------------------------------------------------------ actions

    /** Un sort vient d'être lancé, avec ce qu'il a fait (vide sur un échec critique). */
    public List<ChallengeUpdate> spellCast(Fight fight, long casterId, SpellLevel level, SpellCasting.Kind kind,
                                           List<Event> events) {
        List<ChallengeUpdate> updates = new ArrayList<>();
        long owner = ownerOf(fight, casterId);
        Optional<Fighter> ownerFighter = fight.fighter(owner);
        if (ownerFighter.isPresent() && isAlly(fight, ownerFighter.get())) {
            checkAction(fight, casterId, owner, level, kind, events, updates);
        }
        updates.addAll(effectsApplied(fight, casterId, events));
        return updates;
    }

    private void checkAction(Fight fight, long casterId, long owner, SpellLevel level, SpellCasting.Kind kind,
                             List<Event> events, List<ChallengeUpdate> updates) {
        int spellId = level.spellId();
        boolean byCharacter = casterId == owner;
        if (byCharacter) {
            fail(spellId == Weapon.SPELL_ID ? ChallengeType.MYSTIC : ChallengeType.BARBARIAN, updates);
            if (!spellsOfFight.computeIfAbsent(owner, id -> new HashSet<>()).add(spellId)) {
                fail(ChallengeType.THRIFTY, updates);
            }
            if (!spellsOfTurn.computeIfAbsent(owner, id -> new HashSet<>()).add(spellId)) {
                fail(ChallengeType.VERSATILE, updates);
            }
            if (firstSpell.computeIfAbsent(owner, id -> spellId) != spellId) {
                fail(ChallengeType.STUBBORN, updates);
            }
        }
        List<SpellEffect> effects = kind == SpellCasting.Kind.CRITICAL_HIT && !level.criticalEffects().isEmpty()
                ? level.criticalEffects() : level.effects();
        List<EffectKind> kinds = effects.stream().map(TeamAbilities::kindOf).flatMap(Optional::stream).toList();
        if (kinds.stream().anyMatch(TeamAbilities::heals)) {
            for (Event event : events) {
                if (event instanceof Event.LifeChanged changed && changed.delta() > 0) {
                    fail(ChallengeType.INCURABLE, updates);
                    if (changed.fighterId() == owner && owner == turnFighter) {
                        fail(ChallengeType.SELF_DENIAL, updates);
                    }
                }
            }
        }
        if (byCharacter && finishesDirectly(fight, kinds, events)) {
            fail(ChallengeType.CLEAN_HANDS, updates);
        }
        Set<Long> touchedEnemies = new LinkedHashSet<>();
        Set<Long> hurtEnemies = new LinkedHashSet<>();
        for (Event event : events) {
            OptionalLong target = subjectOf(event);
            if (target.isEmpty() || fight.fighter(target.getAsLong())
                    .filter(found -> found.team() == FightTeam.DEFENDERS).isEmpty()) {
                continue;
            }
            touchedEnemies.add(target.getAsLong());
            if (event instanceof Event.LifeChanged changed && changed.delta() < 0) {
                hurtEnemies.add(changed.fighterId());
            }
        }
        if (!touchedEnemies.isEmpty()) {
            effects.stream().map(TeamAbilities::removal).flatMap(Optional::stream)
                    .forEach(removal -> fail(forbidding(removal), updates));
        }
        if (hurtEnemies.isEmpty()) {
            return;
        }
        for (EffectKind effect : kinds) {
            TeamAbilities.elementOf(effect).ifPresent(used -> {
                if (element == null) {
                    element = used;
                } else if (element != used) {
                    fail(ChallengeType.ELEMENTAL, updates);
                }
            });
        }
        engage(fight, hurtEnemies, updates);
        for (ChallengeType concentrated : List.of(ChallengeType.ELITIST, ChallengeType.UNPREDICTABLE)) {
            Tracked state = tracked.get(concentrated);
            if (state != null && state.target != null
                    && hurtEnemies.stream().anyMatch(hurt -> hurt.longValue() != state.target)) {
                fail(concentrated, updates);
            }
        }
        attacked.addAll(hurtEnemies);
        for (long hurt : hurtEnemies) {
            Long first = attackerOf.putIfAbsent(hurt, owner);
            if (first != null && first != owner) {
                fail(ChallengeType.DUEL, updates);
                fail(ChallengeType.EACH_HIS_OWN_MONSTER, updates);
            }
        }
    }

    static ChallengeType forbidding(Ability removal) {
        return switch (removal) {
            case REMOVE_ACTION_POINTS -> ChallengeType.RUNNING_TIME;
            case REMOVE_MOVEMENT_POINTS -> ChallengeType.MOVE_ALONG;
            case REMOVE_RANGE -> ChallengeType.OUT_OF_SIGHT;
            default -> throw new IllegalArgumentException("Not a removal: " + removal);
        };
    }

    /**
     * Focus : un adversaire attaqué doit être achevé avant qu'un autre le soit. Un coup qui en achève un et en blesse
     * un autre est permis, le blessé est alors celui à achever ; un coup qui en laisse deux debout ne l'est pas.
     */
    private void engage(Fight fight, Set<Long> hurtEnemies, List<ChallengeUpdate> updates) {
        engaged.removeIf(id -> !standing(fight, id));
        boolean another = !engaged.isEmpty() && !engaged.containsAll(hurtEnemies);
        hurtEnemies.stream().filter(id -> standing(fight, id)).forEach(engaged::add);
        if (another || engaged.size() > 1) {
            fail(ChallengeType.FOCUS, updates);
        }
    }

    static boolean standing(Fight fight, long fighterId) {
        return fight.fighter(fighterId).filter(Fighter::alive).isPresent();
    }

    /**
     * Mains propres : ce sort ou ce coup d'arme achève un monstre du groupe par des dégâts directs. Blesser sans
     * achever est permis, et achever en poussant contre un obstacle aussi : ces dégâts-là n'ont pas d'élément.
     */
    private static boolean finishesDirectly(Fight fight, List<EffectKind> kinds, List<Event> events) {
        boolean pushes = kinds.stream().anyMatch(effect -> effect instanceof EffectKind.Push
                || effect instanceof EffectKind.PushTowardTarget);
        Set<Long> pushedLast = new HashSet<>();
        for (Event event : events) {
            if (event instanceof Event.LifeChanged changed && changed.delta() < 0) {
                if (pushes && changed.element().isEmpty()) {
                    pushedLast.add(changed.fighterId());
                } else {
                    pushedLast.remove(changed.fighterId());
                }
            } else if (event instanceof Event.Died died && !pushedLast.contains(died.fighterId())
                    && fight.fighter(died.fighterId()).map(dead -> isEnemy(fight, dead)).orElse(false)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Des effets viennent de s'appliquer : vie perdue ou gagnée, combattants tombés.
     *
     * @param actorId celui qui agit (lanceur du sort, ou celui dont c'est le tour pour un piège ou un poison)
     */
    public List<ChallengeUpdate> effectsApplied(Fight fight, long actorId, List<Event> events) {
        List<ChallengeUpdate> updates = new ArrayList<>();
        for (Event event : events) {
            if (event instanceof Event.LifeChanged changed && changed.delta() < 0
                    && fight.fighter(changed.fighterId()).map(hurt -> isAlly(fight, hurt)).orElse(false)) {
                fail(ChallengeType.UNTOUCHABLE, updates);
                contaminated.putIfAbsent(changed.fighterId(), 0);
            }
            if (event instanceof Event.Died died) {
                fight.fighter(died.fighterId()).ifPresent(dead -> died(fight, dead, actorId, updates));
            }
        }
        if (events.stream().anyMatch(Event.Died.class::isInstance)) {
            succeedWhatIsSettled(fight, updates);
        }
        return updates;
    }

    /**
     * Des combattants sont tombés : les challenges que plus rien ne peut faire échouer sont réussis sans attendre
     * la fin du combat. À appeler une fois toutes les chutes d'une même action prises en compte.
     *
     * <p>Les challenges qui dépendent des coups portés (Focus, Imprévisible, Duel...) n'en font pas partie, même
     * contre un dernier monstre : il peut encore invoquer, et ses invocations comptent.
     */
    private void succeedWhatIsSettled(Fight fight, List<ChallengeUpdate> updates) {
        List<Fighter> alive = enemies(fight).stream().filter(Fighter::alive).toList();
        for (ChallengeType type : List.copyOf(tracked.keySet())) {
            if (running(type) && settled(fight, type, alive)) {
                // La cible qui vient d'être désignée n'a plus à être montrée.
                updates.removeIf(update -> update instanceof ChallengeUpdate.TargetDesignated
                        && update.type() == type);
                succeed(type, updates);
            }
        }
    }

    /** Ce challenge en cours ne peut plus échouer, quoi que fassent les joueurs jusqu'à la victoire. */
    private boolean settled(Fight fight, ChallengeType type, List<Fighter> alive) {
        return switch (type) {
            // Il ne reste que la cible, ou plus personne.
            case REPRIEVE, HITMAN -> alive.size() <= 1;
            // Les monstres restants ont tous le même niveau : leur ordre n'importe plus.
            case CRUEL, ORDERED -> alive.stream().mapToInt(Fighter::level).distinct().count() <= 1;
            // La cible est tombée : les autres monstres peuvent être attaqués librement.
            case ELITIST -> tracked.get(type).target == null;
            case SHARING -> allies(fight).stream().allMatch(ally -> kills.getOrDefault(ally.id(), 0) > 0);
            default -> false;
        };
    }

    private void died(Fight fight, Fighter dead, long actorId, List<ChallengeUpdate> updates) {
        if (isAlly(fight, dead)) {
            contaminated.remove(dead.id());
            fail(ChallengeType.SURVIVOR, updates);
            fail(ChallengeType.PROTECT_YOUR_MULES, updates);
            return;
        }
        if (!isEnemy(fight, dead)) {
            return;
        }
        lastFallRound = fight.round();
        List<Fighter> alive = enemies(fight).stream().filter(Fighter::alive).toList();
        for (Map.Entry<ChallengeType, Tracked> entry : List.copyOf(tracked.entrySet())) {
            ChallengeType type = entry.getKey();
            Tracked state = entry.getValue();
            boolean wasTarget = state.target != null && state.target == dead.id();
            switch (type) {
                case DESIGNATED_VOLUNTEER -> {
                    if (wasTarget) {
                        succeed(type, updates);
                    } else {
                        fail(type, updates);
                    }
                }
                case REPRIEVE -> {
                    if (wasTarget && !alive.isEmpty()) {
                        fail(type, updates);
                    }
                }
                case CRUEL -> {
                    if (alive.stream().anyMatch(other -> other.level() < dead.level())) {
                        fail(type, updates);
                    }
                    designate(fight, type, updates);
                }
                case ORDERED -> {
                    if (alive.stream().anyMatch(other -> other.level() > dead.level())) {
                        fail(type, updates);
                    }
                    designate(fight, type, updates);
                }
                case HITMAN -> {
                    if (!wasTarget) {
                        fail(type, updates);
                    }
                    designate(fight, type, updates);
                }
                case ELITIST, UNPREDICTABLE -> {
                    if (wasTarget) {
                        state.target = null;
                    }
                }
                default -> {
                }
            }
        }
        long killer = ownerOf(fight, actorId);
        Optional<Fighter> killerFighter = fight.fighter(killer).filter(found -> isAlly(fight, found));
        if (killerFighter.isEmpty()) {
            return;
        }
        Optional<Gender> gender = gender(killerFighter.get());
        if (gender.filter(found -> found == Gender.MALE).isPresent()) {
            fail(ChallengeType.NO_MEN_KILLING, updates);
        }
        if (gender.filter(found -> found == Gender.FEMALE).isPresent()) {
            fail(ChallengeType.NO_WOMEN_KILLING, updates);
        }
        int lowest = allies(fight).stream().mapToInt(Fighter::level).min().orElse(0);
        if (killerFighter.get().level() > lowest) {
            fail(ChallengeType.LITTLE_ONES_FIRST, updates);
            fail(ChallengeType.MULES_FIRST, updates);
        }
        kills.merge(killer, 1, Integer::sum);
        if (killer == ownerOf(fight, turnFighter) && ++killsThisTurn > 2) {
            fail(ChallengeType.TWO_FOR_ONE, updates);
        }
    }

    /**
     * Le combat est fini : à la victoire des joueurs, les challenges qui n'ont pas échoué sont réussis ; sinon
     * ils échouent tous.
     */
    public List<ChallengeUpdate> fightEnded(Fight fight, FightTeam winner) {
        List<ChallengeUpdate> updates = new ArrayList<>();
        if (winner != FightTeam.CHALLENGERS) {
            List.copyOf(tracked.keySet()).forEach(type -> fail(type, updates));
            return updates;
        }
        if (allies(fight).stream().anyMatch(ally -> kills.getOrDefault(ally.id(), 0) == 0)) {
            fail(ChallengeType.SHARING, updates);
            fail(ChallengeType.EACH_HIS_OWN_MONSTER, updates);
        }
        if (killsThisTurn == 1) {
            fail(ChallengeType.TWO_FOR_ONE, updates);
        }
        int allies = allies(fight).size();
        if (allies > 2 || fight.round() >= TRIAL_ROUNDS) {
            fail(ChallengeType.DUO, updates);
        }
        if (allies > 3 || fight.round() >= TRIAL_ROUNDS) {
            fail(ChallengeType.TRIO, updates);
        }
        List.copyOf(tracked.keySet()).forEach(type -> succeed(type, updates));
        return updates;
    }

    // ------------------------------------------------------------------ outils

    private boolean running(ChallengeType type) {
        Tracked state = tracked.get(type);
        return state != null && state.status == Challenge.Status.RUNNING;
    }

    private void fail(ChallengeType type, List<ChallengeUpdate> updates) {
        if (running(type)) {
            tracked.get(type).status = Challenge.Status.FAILED;
            tracked.get(type).target = null;
            updates.add(new ChallengeUpdate.Failed(type));
        }
    }

    private void succeed(ChallengeType type, List<ChallengeUpdate> updates) {
        if (running(type)) {
            tracked.get(type).status = Challenge.Status.SUCCEEDED;
            tracked.get(type).target = null;
            updates.add(new ChallengeUpdate.Succeeded(type));
        }
    }

    /** Choisit la cible du challenge parmi les adversaires debout. */
    private void designate(Fight fight, ChallengeType type, List<ChallengeUpdate> updates) {
        if (!running(type)) {
            return;
        }
        List<Fighter> alive = enemies(fight).stream().filter(Fighter::alive).toList();
        Tracked state = tracked.get(type);
        if (alive.isEmpty()) {
            state.target = null;
            return;
        }
        Fighter chosen = switch (type) {
            case CRUEL -> alive.stream().min((a, b) -> Integer.compare(a.level(), b.level())).orElseThrow();
            case ORDERED -> alive.stream().max((a, b) -> Integer.compare(a.level(), b.level())).orElseThrow();
            case REPRIEVE, DESIGNATED_VOLUNTEER -> alive.stream()
                    .filter(enemy -> guardian != null && guardian == enemy.id()).findFirst()
                    .orElseGet(() -> alive.get(random.nextInt(alive.size())));
            default -> alive.get(random.nextInt(alive.size()));
        };
        state.target = chosen.id();
        updates.add(new ChallengeUpdate.TargetDesignated(type, chosen.id(), chosen.cellId()));
    }

    static long ownerOf(Fight fight, long fighterId) {
        long owner = fighterId;
        for (int depth = 0; depth < 8; depth++) {
            Optional<Long> summoner = fight.summonerOf(owner);
            if (summoner.isEmpty()) {
                return owner;
            }
            owner = summoner.get();
        }
        return owner;
    }

    static boolean isAlly(Fight fight, Fighter fighter) {
        return fighter.team() == FightTeam.CHALLENGERS && fighter.isPlayer() && !fight.isSummon(fighter.id());
    }

    private static boolean isEnemy(Fight fight, Fighter fighter) {
        return fighter.team() == FightTeam.DEFENDERS && !fight.isSummon(fighter.id());
    }

    static List<Fighter> allies(Fight fight) {
        return fight.fighters().stream().filter(fighter -> isAlly(fight, fighter)).toList();
    }

    static List<Fighter> enemies(Fight fight) {
        return fight.fighters().stream().filter(fighter -> isEnemy(fight, fighter)).toList();
    }

    /** Le joueur le plus faible a plus de dix niveaux de moins que le suivant. */
    private static boolean hasMule(List<Fighter> allies) {
        List<Integer> levels = allies.stream().map(Fighter::level).distinct().sorted().toList();
        return levels.size() > 1 && levels.get(1) - levels.getFirst() > MULE_LEVEL_GAP;
    }

    static Optional<Gender> gender(Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Player player
                ? Optional.of(player.character().gender()) : Optional.empty();
    }

    /** Le combattant que l'effet touche, s'il y en a un seul. */
    private static OptionalLong subjectOf(Event event) {
        return switch (event) {
            case Event.LifeChanged changed -> OptionalLong.of(changed.fighterId());
            case Event.BuffAdded added -> OptionalLong.of(added.fighterId());
            case Event.PointsDodged dodged -> OptionalLong.of(dodged.fighterId());
            default -> OptionalLong.empty();
        };
    }

    /**
     * @param spellsOfFight sorts déjà lancés par le personnage dans ce combat
     * @param spellsOfTurn  sorts déjà lancés par le personnage pendant ce tour
     * @param element       élément des dommages de l'équipe, une fois choisi
     * @param engaged       adversaires attaqués et pas encore achevés
     * @param othersCanAttack un autre allié debout a encore une attaque qu'il n'a pas lancée dans ce combat
     */
    record Memory(Set<Integer> spellsOfFight, Set<Integer> spellsOfTurn, Optional<Integer> firstSpell,
                  Optional<Element> element, Set<Long> engaged, int turnStartCell, int turnStartMovementPoints,
                  boolean othersCanAttack, int roundsSinceLastFall) {

        Memory {
            spellsOfFight = Set.copyOf(spellsOfFight);
            spellsOfTurn = Set.copyOf(spellsOfTurn);
            engaged = Set.copyOf(engaged);
        }
    }

    /** L'état d'un challenge. */
    private static final class Tracked {
        private final int bonus;
        private Challenge.Status status = Challenge.Status.RUNNING;
        private Long target;

        private Tracked(int bonus) {
            this.bonus = bonus;
        }
    }
}
