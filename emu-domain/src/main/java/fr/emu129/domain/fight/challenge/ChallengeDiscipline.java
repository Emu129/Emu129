package fr.emu129.domain.fight.challenge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import fr.emu129.domain.character.Gender;
import fr.emu129.domain.fight.DamageForecast;
import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Ce qu'un combattant joué par l'IA s'interdit, le temps d'un tour, pour ne pas faire échouer les challenges en
 * cours : où s'arrêter, qui attaquer, quels sorts lancer. Créé au début de son tour ; l'IA lui dit ensuite chaque
 * sort parti ({@link #cast}), car le suivi des challenges n'apprend ce qu'elle a fait qu'une fois le tour joué.
 *
 * <p>Les challenges qui demandent une vraie stratégie d'équipe (Duel, Partage, Blitzkrieg, Mains propres...) ne
 * changent rien à son jeu.
 *
 * <p>Mieux vaut gagner le combat que le challenge : quand plus aucun adversaire ne tombe depuis longtemps, il joue
 * librement. Certains challenges peuvent en effet l'empêcher pour de bon d'atteindre ou d'achever un monstre.
 */
public final class ChallengeDiscipline {

    /** Rien à respecter : c'est le cas des monstres. */
    public static final ChallengeDiscipline NONE = new ChallengeDiscipline();

    /** Tours de combat sans qu'aucun adversaire tombe au bout desquels il renonce aux challenges. */
    static final int PATIENCE_ROUNDS = 15;

    /** Les challenges à respecter, avec leur cible au début du tour. */
    private final Map<ChallengeType, OptionalLong> rules = new HashMap<>();
    private final Fight fight;
    private final FightGrid grid;
    private final long fighterId;
    /** Le personnage à qui les challenges comptent ses actions : lui-même, ou celui qui l'a invoqué. */
    private final Fighter owner;
    private final int startCell;
    private final int startMovementPoints;
    private final boolean othersCanAttack;

    // Ce que les challenges retiennent, tenu à jour pendant le tour.
    private final Set<Integer> spellsOfFight = new HashSet<>();
    private final Set<Integer> spellsOfTurn = new HashSet<>();
    private final Set<Long> engaged = new HashSet<>();
    private Integer firstSpell;
    private Element element;

    private ChallengeDiscipline() {
        fight = null;
        grid = null;
        fighterId = 0;
        owner = null;
        startCell = -1;
        startMovementPoints = 0;
        othersCanAttack = false;
    }

    private ChallengeDiscipline(Fight fight, FightGrid grid, long fighterId, Fighter owner,
                                FightChallenges.Memory memory) {
        this.fight = fight;
        this.grid = grid;
        this.fighterId = fighterId;
        this.owner = owner;
        startCell = memory.turnStartCell();
        startMovementPoints = memory.turnStartMovementPoints();
        othersCanAttack = memory.othersCanAttack();
        spellsOfFight.addAll(memory.spellsOfFight());
        spellsOfTurn.addAll(memory.spellsOfTurn());
        engaged.addAll(memory.engaged());
        firstSpell = memory.firstSpell().orElse(null);
        element = memory.element().orElse(null);
    }

    /**
     * Ce que ce combattant doit respecter pendant le tour qui commence.
     *
     * @param tracked les challenges du combat, les plus importants d'abord : quand deux se contredisent (ceux des
     *                succès s'ajoutent aux autres), seul le premier compte
     */
    public static ChallengeDiscipline of(Fight fight, FightGrid grid, long fighterId, List<FightChallenges> tracked) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(grid, "grid");
        Optional<Fighter> owner = fight.fighter(FightChallenges.ownerOf(fight, fighterId))
                .filter(found -> FightChallenges.isAlly(fight, found));
        List<Challenge> running = tracked.stream().flatMap(challenges -> challenges.challenges().stream())
                .filter(challenge -> challenge.status() == Challenge.Status.RUNNING).toList();
        if (owner.isEmpty() || running.isEmpty()) {
            return NONE;
        }
        FightChallenges.Memory memory = tracked.getFirst().memoryOf(fight, owner.get().id());
        if (memory.roundsSinceLastFall() > PATIENCE_ROUNDS) {
            return NONE;
        }
        ChallengeDiscipline discipline = new ChallengeDiscipline(fight, grid, fighterId, owner.get(), memory);
        for (Challenge challenge : running) {
            if (discipline.rules.keySet().stream().allMatch(challenge.type()::compatibleWith)) {
                discipline.rules.put(challenge.type(), challenge.target());
            }
        }
        return discipline;
    }

    /** Aucun challenge à respecter. */
    public boolean free() {
        return rules.isEmpty();
    }

    private boolean follows(ChallengeType type) {
        return rules.containsKey(type);
    }

    /** Il joue lui-même, ce n'est pas une de ses invocations : elles se déplacent et lancent leurs sorts librement. */
    private boolean inPerson() {
        return owner != null && owner.id() == fighterId;
    }

    // ------------------------------------------------------------------ déplacements

    /** Les PM qu'il peut dépenser, parmi ceux qui lui restent. */
    public int spendable(int movementPoints) {
        if (!inPerson()) {
            return movementPoints;
        }
        if (follows(ChallengeType.STATUE)) {
            return 0;
        }
        return follows(ChallengeType.ZOMBIE) ? Math.min(movementPoints, zombieSteps(movementPoints)) : movementPoints;
    }

    /** Les PM qu'il doit encore dépenser avant la fin de son tour. */
    public int owed(int movementPoints) {
        if (!inPerson()) {
            return 0;
        }
        if (follows(ChallengeType.NOMAD)) {
            return movementPoints;
        }
        return follows(ChallengeType.ZOMBIE) ? Math.min(movementPoints, zombieSteps(movementPoints)) : 0;
    }

    private int zombieSteps(int movementPoints) {
        return Math.max(0, 1 - (startMovementPoints - movementPoints));
    }

    /** Il peut finir son tour sur cette case. */
    public boolean mayStop(int cell) {
        if (!inPerson()) {
            return true;
        }
        return !(follows(ChallengeType.STATUE) && cell != startCell
                || follows(ChallengeType.FAINTHEARTED) && nextTo(cell, false)
                || follows(ChallengeType.BOLD) && !nextTo(cell, false)
                || follows(ChallengeType.HERMIT) && nextTo(cell, true)
                || follows(ChallengeType.STICKY) && !nextTo(cell, true));
    }

    private boolean nextTo(int cell, boolean ally) {
        return fight.fighters().stream()
                .filter(other -> other.alive() && other.id() != fighterId)
                .filter(other -> (other.team() == owner.team()) == ally)
                .anyMatch(other -> grid.adjacent(cell, other.cellId()));
    }

    // ------------------------------------------------------------------ cibles

    /** Ceux qu'il doit attaquer, parmi ces ennemis. */
    public List<Fighter> prey(List<Fighter> enemies) {
        if (free()) {
            return enemies;
        }
        Set<Long> wounded = follows(ChallengeType.FOCUS) ? standingEngaged() : onlyTarget();
        if (!wounded.isEmpty()) {
            return among(enemies, wounded);
        }
        // Ceux qu'il peut achever d'abord ; à défaut, les autres, qu'il peut blesser sans les achever.
        List<Fighter> mayFall = enemies.stream().filter(enemy -> !mustSurvive(enemy)).toList();
        return mayFall.isEmpty() ? enemies : mayFall;
    }

    /** Le seul que l'équipe ou lui a le droit de blesser ; vide s'il n'y en a pas, ou s'il est tombé. */
    private Set<Long> onlyTarget() {
        Set<Long> targets = new HashSet<>();
        Stream.of(ChallengeType.ELITIST, ChallengeType.UNPREDICTABLE).filter(this::follows).map(rules::get)
                .filter(this::standing).forEach(target -> targets.add(target.getAsLong()));
        return targets;
    }

    private static List<Fighter> among(List<Fighter> enemies, Set<Long> wanted) {
        return enemies.stream().filter(enemy -> wanted.contains(enemy.id())).toList();
    }

    private List<Fighter> standingGroup() {
        return FightChallenges.enemies(fight).stream().filter(Fighter::alive).toList();
    }

    private boolean standing(OptionalLong target) {
        return target.isPresent() && FightChallenges.standing(fight, target.getAsLong());
    }

    private Set<Long> standingEngaged() {
        Set<Long> wounded = new HashSet<>(engaged);
        wounded.removeIf(id -> !FightChallenges.standing(fight, id));
        return wounded;
    }

    /** Le voir tomber maintenant, de sa main, ferait échouer un challenge. */
    private boolean mustSurvive(Fighter enemy) {
        if (enemy.team() != FightTeam.DEFENDERS || fight.isSummon(enemy.id())) {
            return false;
        }
        return rules.entrySet().stream().anyMatch(rule -> {
            OptionalLong target = rule.getValue();
            boolean isTarget = target.isPresent() && target.getAsLong() == enemy.id();
            return switch (rule.getKey()) {
                case DESIGNATED_VOLUNTEER -> standing(target) && !isTarget;
                case HITMAN -> !isTarget;
                case REPRIEVE -> isTarget && standingGroup().size() > 1;
                case CRUEL -> standingGroup().stream().anyMatch(other -> other.level() < enemy.level());
                case ORDERED -> standingGroup().stream().anyMatch(other -> other.level() > enemy.level());
                case NO_MEN_KILLING -> onlyOthersMayFinish(ally -> !isOf(ally, Gender.MALE));
                case NO_WOMEN_KILLING -> onlyOthersMayFinish(ally -> !isOf(ally, Gender.FEMALE));
                case LITTLE_ONES_FIRST, MULES_FIRST -> onlyOthersMayFinish(ally -> ally.level() == lowestLevel());
                default -> false;
            };
        });
    }

    /** Achever revient à d'autres que lui ; s'ils sont tous tombés, mieux vaut gagner le combat que le challenge. */
    private boolean onlyOthersMayFinish(Predicate<Fighter> mayFinish) {
        return !mayFinish.test(owner)
                && FightChallenges.allies(fight).stream().filter(Fighter::alive).anyMatch(mayFinish);
    }

    private int lowestLevel() {
        return FightChallenges.allies(fight).stream().mapToInt(Fighter::level).min().orElse(owner.level());
    }

    private static boolean isOf(Fighter fighter, Gender gender) {
        return FightChallenges.gender(fighter).filter(found -> found == gender).isPresent();
    }

    // ------------------------------------------------------------------ sorts

    /** Ce sort reste permis, quelle que soit sa cible. */
    public boolean permits(SpellLevel spell) {
        if (free()) {
            return true;
        }
        return (!inPerson() || permitsAgain(spell)) && !removesForbiddenPoints(spell)
                && !(follows(ChallengeType.INCURABLE) && heals(spell))
                && !(follows(ChallengeType.ELEMENTAL) && !sameElement(spell));
    }

    private boolean permitsAgain(SpellLevel spell) {
        int spellId = spell.spellId();
        return !(follows(ChallengeType.THRIFTY) && spellsOfFight.contains(spellId) && someoneCanStillAttack()
                || follows(ChallengeType.VERSATILE) && spellsOfTurn.contains(spellId)
                || follows(ChallengeType.STUBBORN) && !onlySpell(spell));
    }

    /** Économe : quand plus personne n'a d'attaque nouvelle, il recommence, plutôt que de laisser perdre le combat. */
    private boolean someoneCanStillAttack() {
        return othersCanAttack || FightChallenges.hasFreshAttack(owner, spellsOfFight);
    }

    /** Borné : son premier sort du combat sera le seul, autant que ce soit une attaque qu'il pourra relancer. */
    private boolean onlySpell(SpellLevel spell) {
        if (firstSpell != null) {
            return firstSpell == spell.spellId();
        }
        return repeatableAttack(spell) && spell.actionPoints() <= owner.actionPoints()
                || TeamAbilities.castable(owner).stream().noneMatch(ChallengeDiscipline::repeatableAttack);
    }

    private static boolean repeatableAttack(SpellLevel spell) {
        return spell.limits().cooldown() == 0 && TeamAbilities.hurtsAtOnce(spell);
    }

    private boolean removesForbiddenPoints(SpellLevel spell) {
        return effectsOf(spell).map(TeamAbilities::removal).flatMap(Optional::stream)
                .anyMatch(removal -> follows(FightChallenges.forbidding(removal)));
    }

    private static boolean heals(SpellLevel spell) {
        return kindsOf(spell).anyMatch(TeamAbilities::heals);
    }

    private boolean sameElement(SpellLevel spell) {
        Set<Element> used = elementsOf(spell);
        return element == null ? used.size() <= 1 : used.isEmpty() || used.equals(EnumSet.of(element));
    }

    private static Set<Element> elementsOf(SpellLevel spell) {
        Set<Element> used = EnumSet.noneOf(Element.class);
        kindsOf(spell).map(TeamAbilities::elementOf).flatMap(Optional::stream).forEach(used::add);
        return used;
    }

    private static Stream<SpellEffect> effectsOf(SpellLevel spell) {
        return Stream.of(spell.effects(), spell.criticalEffects()).flatMap(Collection::stream);
    }

    private static Stream<EffectKind> kindsOf(SpellLevel spell) {
        return effectsOf(spell).map(TeamAbilities::kindOf).flatMap(Optional::stream);
    }

    /** Ce sort reste permis, lancé sur cette case d'où il est. */
    public boolean permits(SpellLevel spell, int targetCell) {
        if (free()) {
            return true;
        }
        if (!permits(spell) || inPerson() && !staysInPlace(spell, targetCell)) {
            return false;
        }
        Fighter caster = fight.fighter(fighterId).orElseThrow();
        List<Fighter> reached = DamageForecast.reached(fight, grid, caster, spell, targetCell);
        if (follows(ChallengeType.SELF_DENIAL) && heals(spell)
                && reached.stream().anyMatch(target -> target.id() == owner.id())) {
            return false;
        }
        Map<Long, Integer> losses = DamageForecast.highest(fight, grid, caster, spell, targetCell);
        losses.keySet().removeIf(id -> fight.fighter(id)
                .filter(hurt -> hurt.team() == FightTeam.DEFENDERS).isEmpty());
        return hurtsOnlyPrey(losses.keySet()) && losses.entrySet().stream().noneMatch(loss ->
                fight.fighter(loss.getKey()).filter(hurt -> loss.getValue() >= hurt.life())
                        .filter(this::mustSurvive).isPresent());
    }

    /** Un sort qui déplace son lanceur, ou attire un ennemi à lui, n'empêche pas de bien finir le tour. */
    private boolean staysInPlace(SpellLevel spell, int targetCell) {
        boolean lands = kindsOf(spell).anyMatch(kind -> kind instanceof EffectKind.Teleport
                || kind instanceof EffectKind.Swap);
        boolean slides = kindsOf(spell).anyMatch(kind -> kind instanceof EffectKind.Advance
                || kind instanceof EffectKind.StepBack);
        if (follows(ChallengeType.STATUE)) {
            return !lands && !slides;
        }
        if (follows(ChallengeType.FAINTHEARTED) || follows(ChallengeType.HERMIT)) {
            boolean pulls = kindsOf(spell).anyMatch(EffectKind.Pull.class::isInstance);
            return !slides && !pulls && (!lands || mayStop(targetCell));
        }
        return true;
    }

    private boolean hurtsOnlyPrey(Set<Long> hurt) {
        if (follows(ChallengeType.FOCUS)) {
            Set<Long> wounded = standingEngaged();
            return wounded.isEmpty() ? hurt.size() <= 1 : wounded.containsAll(hurt);
        }
        Set<Long> only = onlyTarget();
        return only.isEmpty() || only.containsAll(hurt);
    }

    /** Ce sort vient de partir : la suite du tour en tient compte. */
    public void cast(SpellLevel spell, List<Event> events) {
        if (free()) {
            return;
        }
        if (inPerson()) {
            spellsOfFight.add(spell.spellId());
            spellsOfTurn.add(spell.spellId());
            firstSpell = firstSpell == null ? Integer.valueOf(spell.spellId()) : firstSpell;
        }
        List<Long> hurt = new ArrayList<>();
        for (Event event : events) {
            if (event instanceof Event.LifeChanged changed && changed.delta() < 0
                    && fight.fighter(changed.fighterId())
                    .filter(found -> found.team() == FightTeam.DEFENDERS).isPresent()) {
                hurt.add(changed.fighterId());
            }
        }
        engaged.addAll(hurt);
        if (!hurt.isEmpty() && element == null) {
            element = elementsOf(spell).stream().findFirst().orElse(null);
        }
    }
}
