package fr.emu129.domain.fight.challenge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

class FightChallengesTest {

    private static final int WIDTH = 15;
    private static final MapLayout LAYOUT = MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479)));
    private static final FightGrid GRID = new FightGrid(LAYOUT);
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2, 4, 6));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2)));
    private static final FightPlaces PLACES = new FightPlaces(List.of(200, 202), List.of(260, 262, 264));
    private static final long PLAYER = 7;
    private static final long FRIEND = 8;

    /** Pression : 10 dégâts terre. */
    private static final SpellLevel PRESSURE = level(161, effect(97));
    /** Un sort de feu. */
    private static final SpellLevel FLAME = level(162, effect(99));
    /** Un soin. */
    private static final SpellLevel CARE = level(121, effect(108));
    /** Retire des PM. */
    private static final SpellLevel SLOWDOWN = level(130, effect(127));

    private static SpellLevel level(int spellId, SpellEffect effect) {
        return new SpellLevel(spellId, 1, 1, 3, new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(effect), List.of(), Set.of(), Set.of());
    }

    private static SpellEffect effect(int effectId) {
        return new SpellEffect(effectId, 10, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    private static Fighter player(long id, Gender gender, int level, int cell) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(id), new AccountId(1),
                new CharacterName(id == PLAYER ? "Combattant" : "Equipier"), Breed.IOP, gender, new Level(level),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        // L'initiative décide de l'ordre : les joueurs avant les monstres.
        return new Fighter(id, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), level,
                cell, 50, 50, 6, 3, 100 + (int) id, Resistances.NONE, FighterStats.NONE, Map.of(), false, false);
    }

    private static Fighter monster(long id, int level, int cell) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), level, cell, 30, 30, 4, 2, 0,
                Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private static Fight started(Fighter... fighters) {
        Fight fight = new Fight(1, 1, GROUP, PLACES, List.of(fighters));
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    private static FightChallenges track(Fight fight, ChallengeType... types) {
        return FightChallenges.of(fight, List.of(types), new SplittableRandom(3));
    }

    /** Le combattant tombe : la vie qui lui restait, puis sa chute. */
    private static List<Event> kill(Fight fight, long id) {
        int life = fight.damage(id, 1000);
        return List.of(new Event.LifeChanged(id, -life), new Event.Died(id));
    }

    private static List<Event> hit(Fight fight, long id) {
        return List.of(new Event.LifeChanged(id, -fight.damage(id, 5)));
    }

    /** Des dégâts de terre sur le premier monstre, et sa chute s'il n'a plus de vie. */
    private static List<Event> directHit(Fight fight, int amount) {
        List<Event> events = new ArrayList<>();
        events.add(new Event.LifeChanged(-1, -fight.damage(-1, amount), Optional.of(Element.EARTH)));
        if (fight.fighter(-1).orElseThrow().dead()) {
            events.add(new Event.Died(-1));
        }
        return events;
    }

    // ------------------------------------------------------------------ tirage

    @Test
    void theDrawOnlyPicksChallengesThatMakeSenseForTheTeams() {
        Set<ChallengeType> drawn = EnumSet.noneOf(ChallengeType.class);
        for (int seed = 0; seed < 300; seed++) {
            Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
            List<Challenge> challenges = FightChallenges.draw(fight, 2, new SplittableRandom(seed)).challenges();
            assertThat(challenges).hasSize(2);
            assertThat(challenges.stream().map(challenge -> challenge.type().family())
                    .filter(family -> family != ChallengeType.Family.NONE))
                    .as("never two challenges of the same family").doesNotHaveDuplicates();
            challenges.forEach(challenge -> drawn.add(challenge.type()));
        }
        assertThat(drawn).as("alone against one monster").doesNotContain(ChallengeType.DESIGNATED_VOLUNTEER,
                ChallengeType.CRUEL, ChallengeType.SURVIVOR, ChallengeType.DUEL, ChallengeType.STICKY,
                ChallengeType.NO_MEN_KILLING, ChallengeType.TWO_FOR_ONE);
        assertThat(drawn).contains(ChallengeType.ZOMBIE, ChallengeType.UNTOUCHABLE, ChallengeType.THRIFTY);
    }

    @Test
    void twoChallengesThatContradictEachOtherAreNeverDrawnTogether() {
        assertThat(ChallengeType.PETULANT.compatibleWith(ChallengeType.THRIFTY)).isFalse();
        assertThat(ChallengeType.THRIFTY.compatibleWith(ChallengeType.PETULANT)).isFalse();
        assertThat(ChallengeType.TWO_FOR_ONE.compatibleWith(ChallengeType.SHARING)).isFalse();
        assertThat(ChallengeType.EACH_HIS_OWN_MONSTER.compatibleWith(ChallengeType.TWO_FOR_ONE)).isFalse();
        assertThat(ChallengeType.ZOMBIE.compatibleWith(ChallengeType.STATUE)).as("same family").isFalse();
        assertThat(ChallengeType.UNTOUCHABLE.compatibleWith(ChallengeType.PETULANT)).as("no family").isTrue();
        assertThat(ChallengeType.ZOMBIE.compatibleWith(ChallengeType.CRUEL)).isTrue();
        for (int seed = 0; seed < 300; seed++) {
            Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
            assertThat(FightChallenges.draw(fight, 2, new SplittableRandom(seed)).challenges())
                    .extracting(Challenge::type).hasSize(2)
                    .isNotEqualTo(List.of(ChallengeType.THRIFTY, ChallengeType.PETULANT));
        }
    }

    @Test
    void eachOfTwoChallengesSucceedsOrFailsOnItsOwn() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.STATUE, ChallengeType.PETULANT);
        challenges.turnStarted(fight, PLAYER);

        assertThat(challenges.turnEnded(fight, GRID, PLAYER))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.PETULANT));
        assertThat(challenges.fightEnded(fight, FightTeam.CHALLENGERS))
                .containsExactly(new ChallengeUpdate.Succeeded(ChallengeType.STATUE));
        assertThat(challenges.bonus()).isEqualTo(ChallengeType.STATUE.bonus(1));
    }

    @Test
    void theBonusGrowsWithTheSizeOfTheGroup() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262));

        assertThat(track(fight, ChallengeType.ZOMBIE).challenges().getFirst().bonus()).isEqualTo(40 + 2 * 2);
    }

    // ------------------------------------------------------------------ déplacements

    @Test
    void zombieWantsExactlyOneMovementPointEachTurn() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.ZOMBIE, ChallengeType.STATUE);
        challenges.turnStarted(fight, PLAYER);

        MovementPath oneCell = MovementPath.validate(LAYOUT, 200, List.of(new PathStep(Orientation.EAST, 201)))
                .orElseThrow();
        fight.move(PLAYER, oneCell, LAYOUT);
        fight.finishMove(PLAYER);

        assertThat(challenges.turnEnded(fight, GRID, PLAYER))
                .as("one step: Zombie holds, Statue does not")
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.STATUE));
        assertThat(challenges.challenges()).extracting(Challenge::status)
                .containsExactly(Challenge.Status.RUNNING, Challenge.Status.FAILED);
    }

    @Test
    void standingStillFailsZombieAndNomadButNotStatue() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.ZOMBIE, ChallengeType.STATUE, ChallengeType.NOMAD,
                ChallengeType.PETULANT);
        challenges.turnStarted(fight, PLAYER);

        assertThat(challenges.turnEnded(fight, GRID, PLAYER)).containsExactlyInAnyOrder(
                new ChallengeUpdate.Failed(ChallengeType.ZOMBIE), new ChallengeUpdate.Failed(ChallengeType.NOMAD),
                new ChallengeUpdate.Failed(ChallengeType.PETULANT));
    }

    @Test
    void boldWantsToEndNextToAnEnemyAndFaintheartedTheOpposite() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 200 + WIDTH));
        FightChallenges challenges = track(fight, ChallengeType.BOLD, ChallengeType.FAINTHEARTED);
        challenges.turnStarted(fight, PLAYER);

        assertThat(challenges.turnEnded(fight, GRID, PLAYER))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.FAINTHEARTED));
    }

    // ------------------------------------------------------------------ cibles et ordre

    @Test
    void theDesignatedVolunteerMustFallFirst() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.DESIGNATED_VOLUNTEER);
        long target = challenges.challenges().getFirst().target().orElseThrow();
        long other = target == -1 ? -2 : -1;

        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, target)))
                .containsExactly(new ChallengeUpdate.Succeeded(ChallengeType.DESIGNATED_VOLUNTEER));
        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, other))).isEmpty();
        assertThat(challenges.bonus()).isEqualTo(20 + 4 * 2);
    }

    @Test
    void killingAnotherMonsterFirstFailsTheDesignatedVolunteer() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.DESIGNATED_VOLUNTEER);
        long target = challenges.challenges().getFirst().target().orElseThrow();

        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, target == -1 ? -2 : -1)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.DESIGNATED_VOLUNTEER));
        assertThat(challenges.challenges().getFirst().target()).as("no more target to show").isEmpty();
    }

    @Test
    void cruelKillsTheWeakestFirstAndDesignatesTheNextOne() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262),
                monster(-3, 6, 264));
        FightChallenges challenges = track(fight, ChallengeType.CRUEL, ChallengeType.ORDERED);
        assertThat(challenges.challenges()).extracting(challenge -> challenge.target().orElseThrow())
                .containsExactly(-1L, -3L);

        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -1))).containsExactly(
                new ChallengeUpdate.TargetDesignated(ChallengeType.CRUEL, -2, 262),
                new ChallengeUpdate.Failed(ChallengeType.ORDERED));
        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -3))).containsExactly(
                new ChallengeUpdate.Failed(ChallengeType.CRUEL));
    }

    @Test
    void elitistAttacksOnlyTheTargetUntilItFalls() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.ELITIST);
        long target = challenges.challenges().getFirst().target().orElseThrow();
        long other = target == -1 ? -2 : -1;

        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, target)))
                .isEmpty();
        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, other)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.ELITIST));
    }

    // ------------------------------------------------------------------ réussite acquise avant la fin

    private static ChallengeUpdate.Succeeded succeeded(ChallengeType type) {
        return new ChallengeUpdate.Succeeded(type);
    }

    @Test
    void theOrderOfDeathsIsSettledOnceOneMonsterIsLeft() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262),
                monster(-3, 6, 264));
        FightChallenges challenges = track(fight, ChallengeType.CRUEL);

        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -1))).as("two levels are left")
                .containsExactly(new ChallengeUpdate.TargetDesignated(ChallengeType.CRUEL, -2, 262));
        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -2))).as("no more target to show")
                .containsExactly(succeeded(ChallengeType.CRUEL));
        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -3))).isEmpty();
        assertThat(challenges.fightEnded(fight, FightTeam.CHALLENGERS)).as("announced only once").isEmpty();
        assertThat(challenges.bonus()).isEqualTo(35 + 10 * 3);
    }

    @Test
    void theOrderOfDeathsIsSettledWhenTheRemainingMonstersShareALevel() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 6, 260), monster(-2, 4, 262),
                monster(-3, 4, 264));
        FightChallenges challenges = track(fight, ChallengeType.ORDERED);

        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -1)))
                .containsExactly(succeeded(ChallengeType.ORDERED));
    }

    @Test
    void theHitmanIsSettledOnceOnlyHisLastTargetIsLeft() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262),
                monster(-3, 6, 264));
        FightChallenges challenges = track(fight, ChallengeType.HITMAN);

        long first = challenges.challenges().getFirst().target().orElseThrow();
        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, first))).hasSize(1)
                .first().isInstanceOf(ChallengeUpdate.TargetDesignated.class);
        long second = challenges.challenges().getFirst().target().orElseThrow();
        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, second)))
                .containsExactly(succeeded(ChallengeType.HITMAN));
    }

    @Test
    void everyDeathOfAnActionCountsBeforeAChallengeIsSettled() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262),
                monster(-3, 6, 264));
        FightChallenges challenges = track(fight, ChallengeType.ORDERED);

        List<Event> blast = new ArrayList<>(kill(fight, -3));
        blast.addAll(kill(fight, -1));

        assertThat(challenges.effectsApplied(fight, PLAYER, blast)).as("-1 fell while -2 was stronger")
                .contains(new ChallengeUpdate.Failed(ChallengeType.ORDERED))
                .doesNotContain(succeeded(ChallengeType.ORDERED));
    }

    @Test
    void theReprieveIsSettledOnceOnlyTheTargetIsLeft() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262),
                monster(-3, 6, 264));
        FightChallenges challenges = track(fight, ChallengeType.REPRIEVE);
        long spared = challenges.challenges().getFirst().target().orElseThrow();
        List<Long> others = List.of(-1L, -2L, -3L).stream().filter(id -> id != spared).toList();

        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, others.getFirst()))).isEmpty();
        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, others.getLast())))
                .containsExactly(succeeded(ChallengeType.REPRIEVE));
    }

    @Test
    void theElitistIsSettledWhenItsTargetFalls() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.ELITIST);
        long target = challenges.challenges().getFirst().target().orElseThrow();
        long other = target == -1 ? -2 : -1;

        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, kill(fight, target)))
                .containsExactly(succeeded(ChallengeType.ELITIST));
        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, other)))
                .isEmpty();
    }

    @Test
    void sharingIsSettledOnceEveryoneHasFinishedAMonster() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), player(FRIEND, Gender.MALE, 10, 202),
                monster(-1, 2, 260), monster(-2, 4, 262), monster(-3, 6, 264));
        FightChallenges challenges = track(fight, ChallengeType.SHARING);

        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -1))).isEmpty();
        assertThat(challenges.effectsApplied(fight, FRIEND, kill(fight, -2)))
                .containsExactly(succeeded(ChallengeType.SHARING));
    }

    @Test
    void whatCanStillFailIsNotSettledBeforeTheEnd() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.UNTOUCHABLE, ChallengeType.FOCUS,
                ChallengeType.UNPREDICTABLE, ChallengeType.STATUE);

        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -1))).isEmpty();
        assertThat(challenges.challenges()).extracting(Challenge::status)
                .containsOnly(Challenge.Status.RUNNING);
    }

    @Test
    void focusFinishesOneEnemyBeforeAttackingAnother() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.FOCUS);

        challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, -1));
        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, kill(fight, -1)))
                .isEmpty();
        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, -2)))
                .as("the first one is down: a new one can be attacked").isEmpty();
    }

    @Test
    void blitzkriegFailsWhenAnAttackedMonsterStillPlays() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.BLITZKRIEG);

        challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, -1));

        assertThat(challenges.turnStarted(fight, -2)).isEmpty();
        assertThat(challenges.turnStarted(fight, -1))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.BLITZKRIEG));
    }

    // ------------------------------------------------------------------ sorts demandés, armes, contamination, mules

    /** Cawotte : 3 PA, cinq tours de relance. */
    private static final SpellLevel CARROT = new SpellLevel(367, 1, 1, 3,
            new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0, false,
            new SpellLevel.CastLimits(0, 0, 5), List.of(effect(185)), List.of(), Set.of(), Set.of());

    private static Fighter knowing(Fighter fighter, SpellLevel... spells) {
        return new Fighter(fighter.id(), fighter.team(), fighter.combatant(), fighter.level(), fighter.cellId(),
                fighter.life(), fighter.maxLife(), fighter.actionPoints(), fighter.movementPoints(),
                fighter.initiative(), fighter.resistances(), fighter.stats(),
                Arrays.stream(spells).collect(Collectors.toMap(SpellLevel::spellId, spell -> spell)),
                fighter.ready(), fighter.dead());
    }

    private static Set<ChallengeType> drawable(Fighter... fighters) {
        Set<ChallengeType> drawn = EnumSet.noneOf(ChallengeType.class);
        for (int seed = 0; seed < 600; seed++) {
            Fight fight = started(fighters);
            fight.useCatalog(CATALOG);
            FightChallenges.draw(fight, 2, new SplittableRandom(seed)).challenges()
                    .forEach(challenge -> drawn.add(challenge.type()));
        }
        return drawn;
    }

    @Test
    void everyChallengeOfTheClientIsTracked() {
        // Les 46 challenges ordinaires, puis le duo et le trio des succès.
        assertThat(ChallengeType.values()).hasSize(48);
        assertThat(ChallengeType.values()).extracting(ChallengeType::id).doesNotHaveDuplicates();
    }

    @Test
    void aSpellChallengeIsOnlyDrawnWhenSomeoneKnowsTheSpell() {
        Fighter player = player(PLAYER, Gender.MALE, 10, 200);

        assertThat(drawable(player, monster(-1, 2, 260))).doesNotContain(ChallengeType.GARDENER,
                ChallengeType.GRAVEDIGGER, ChallengeType.CASINO_ROYAL, ChallengeType.ARACHNOPHILE,
                ChallengeType.DUO, ChallengeType.TRIO);
        assertThat(drawable(knowing(player, CARROT), monster(-1, 2, 260))).contains(ChallengeType.GARDENER)
                .doesNotContain(ChallengeType.GRAVEDIGGER);
    }

    @Test
    void theMulesChallengeNeedsAPlayerFarBelowTheOthers() {
        Fighter strong = player(PLAYER, Gender.MALE, 50, 200);

        assertThat(drawable(strong, player(FRIEND, Gender.MALE, 40, 202), monster(-1, 2, 260)))
                .contains(ChallengeType.CONTAMINATION).doesNotContain(ChallengeType.MULES_FIRST);
        assertThat(drawable(strong, player(FRIEND, Gender.MALE, 39, 202), monster(-1, 2, 260)))
                .contains(ChallengeType.MULES_FIRST);
        assertThat(drawable(strong, monster(-1, 2, 260)))
                .doesNotContain(ChallengeType.MULES_FIRST, ChallengeType.CONTAMINATION);
    }

    @Test
    void gardenerPlantsACarrotWheneverItCan() {
        Fight fight = started(knowing(player(PLAYER, Gender.MALE, 10, 200), CARROT), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.GARDENER);

        challenges.turnStarted(fight, PLAYER);
        fight.recordCast(PLAYER, CARROT, 201);
        assertThat(challenges.turnEnded(fight, GRID, PLAYER)).isEmpty();
        fight.beginNextTurn();
        fight.beginNextTurn();
        challenges.turnStarted(fight, PLAYER);
        assertThat(challenges.turnEnded(fight, GRID, PLAYER)).as("still cooling down").isEmpty();
    }

    @Test
    void gardenerFailsWhenTheCarrotWasAvailable() {
        Fight fight = started(knowing(player(PLAYER, Gender.MALE, 10, 200), CARROT), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.GARDENER);

        challenges.turnStarted(fight, PLAYER);

        assertThat(challenges.turnEnded(fight, GRID, PLAYER))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.GARDENER));
    }

    @Test
    void whoDoesNotKnowTheSpellCannotFailTheChallenge() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.GARDENER);

        challenges.turnStarted(fight, PLAYER);

        assertThat(challenges.turnEnded(fight, GRID, PLAYER)).isEmpty();
    }

    @Test
    void barbarianOnlyStrikesAndMysticOnlyCasts() {
        SpellLevel closeCombat = level(Weapon.SPELL_ID, effect(97));
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));

        assertThat(track(fight, ChallengeType.BARBARIAN, ChallengeType.MYSTIC).spellCast(fight, PLAYER,
                closeCombat, SpellCasting.Kind.NORMAL, hit(fight, -1)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.MYSTIC));
        assertThat(track(fight, ChallengeType.BARBARIAN, ChallengeType.MYSTIC).spellCast(fight, PLAYER,
                PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, -1)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.BARBARIAN));
    }

    @Test
    void aContaminatedAllyMustFallWithinThreeTurns() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), player(FRIEND, Gender.MALE, 10, 202),
                monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.CONTAMINATION);

        challenges.effectsApplied(fight, -1, hit(fight, FRIEND));
        for (int turn = 0; turn < 3; turn++) {
            assertThat(challenges.turnStarted(fight, FRIEND)).isEmpty();
            assertThat(challenges.turnStarted(fight, PLAYER)).isEmpty();
        }

        assertThat(challenges.turnStarted(fight, FRIEND))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.CONTAMINATION));
    }

    @Test
    void contaminationIsLiftedWhenTheAllyFalls() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), player(FRIEND, Gender.MALE, 10, 202),
                monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.CONTAMINATION);

        challenges.effectsApplied(fight, -1, hit(fight, FRIEND));
        challenges.effectsApplied(fight, PLAYER, kill(fight, FRIEND));
        for (int turn = 0; turn < 5; turn++) {
            assertThat(challenges.turnStarted(fight, FRIEND)).isEmpty();
        }
        assertThat(challenges.fightEnded(fight, FightTeam.CHALLENGERS))
                .containsExactly(new ChallengeUpdate.Succeeded(ChallengeType.CONTAMINATION));
    }

    @Test
    void onlyTheMuleFinishesTheMonsters() {
        Fight fight = started(player(PLAYER, Gender.MALE, 50, 200), player(FRIEND, Gender.MALE, 10, 202),
                monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.MULES_FIRST);

        assertThat(challenges.spellCast(fight, FRIEND, PRESSURE, SpellCasting.Kind.NORMAL, kill(fight, -1)))
                .isEmpty();
        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, kill(fight, -2)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.MULES_FIRST));
    }

    @Test
    void theDevelopersCheatOnlyAsksForVictory() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.DEVELOPERS_CHEAT);

        assertThat(challenges.fightEnded(fight, FightTeam.CHALLENGERS))
                .containsExactly(new ChallengeUpdate.Succeeded(ChallengeType.DEVELOPERS_CHEAT));
        assertThat(challenges.bonus()).isEqualTo(1);
    }

    // ------------------------------------------------------------------ tirage selon ce que les joueurs savent faire

    private static final int CREATURE = 45;
    private static final int TRAPPED_SPELL = 900;
    private static final int HARMLESS_SPELL = 901;

    /** La créature 45 lance Flamme, retire des PM et soigne ; le sort 900 blesse, le 901 non. */
    private static final CombatCatalog CATALOG = new CombatCatalog() {
        @Override
        public Optional<SpellLevel> spellLevel(int spellId, int level) {
            return switch (spellId) {
                case TRAPPED_SPELL -> Optional.of(PRESSURE);
                case HARMLESS_SPELL -> Optional.of(CARE);
                default -> Optional.empty();
            };
        }

        @Override
        public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
            return monsterId == CREATURE
                    ? Optional.of(knowing(monster(id, 1, cellId), FLAME, SLOWDOWN, CARE).inTeam(team)) : Optional.empty();
        }
    };

    private static SpellEffect lasting(int effectId, int duration) {
        return new SpellEffect(effectId, 10, 0, 0, duration, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    private static SpellEffect aimed(int effectId, int mask) {
        return new SpellEffect(effectId, 10, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL, new EffectTargets(mask));
    }

    private static SpellEffect calling(int effectId, int called) {
        return new SpellEffect(effectId, called, 1, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    private static SpellLevel costing(int spellId, int actionPoints, SpellLevel.CastLimits limits, SpellEffect effect) {
        return new SpellLevel(spellId, 1, 1, actionPoints, new SpellLevel.CastRange(0, 8, false, false, false, false), 0,
                0, false, limits, List.of(effect), List.of(), Set.of(), Set.of());
    }

    private static Fighter armed(Fighter fighter, int... effectIds) {
        PlayerCharacter character = ((Combatant.Player) fighter.combatant()).character();
        Weapon weapon = new Weapon(1, Weapon.SWORD, new WeaponStats(4, 1, 1, 0, 0, 0, false, false),
                Arrays.stream(effectIds).mapToObj(id -> new ItemEffect(id, 5, 10, "")).toList());
        return new Fighter(fighter.id(), fighter.team(), new Combatant.Player(character, Accessories.NONE,
                Optional.empty(), Optional.of(weapon)), fighter.level(), fighter.cellId(), fighter.life(),
                fighter.maxLife(), fighter.actionPoints(), fighter.movementPoints(), fighter.initiative(),
                fighter.resistances(), fighter.stats(), fighter.spells(), fighter.ready(), fighter.dead());
    }

    /** Ce qu'un joueur seul contre deux monstres peut tirer quand il connaît ces sorts. */
    private static Set<ChallengeType> drawableWith(SpellLevel... spells) {
        return drawable(knowing(player(PLAYER, Gender.MALE, 10, 200), spells), monster(-1, 2, 260),
                monster(-2, 4, 262));
    }

    private static Set<ChallengeType> drawableWith(SpellEffect effect) {
        return drawableWith(level(170, effect));
    }

    @Test
    void aRemovalIsOnlyForbiddenToWhoCanDoIt() {
        assertThat(drawableWith(PRESSURE)).doesNotContain(ChallengeType.RUNNING_TIME, ChallengeType.MOVE_ALONG,
                ChallengeType.OUT_OF_SIGHT);
        for (int effectId : List.of(101, 168, 84)) {
            assertThat(drawableWith(effect(effectId))).as("effect " + effectId).contains(ChallengeType.RUNNING_TIME)
                    .doesNotContain(ChallengeType.MOVE_ALONG, ChallengeType.OUT_OF_SIGHT);
        }
        for (int effectId : List.of(127, 169, 77)) {
            assertThat(drawableWith(effect(effectId))).as("effect " + effectId).contains(ChallengeType.MOVE_ALONG)
                    .doesNotContain(ChallengeType.RUNNING_TIME, ChallengeType.OUT_OF_SIGHT);
        }
        for (int effectId : List.of(116, 320)) {
            assertThat(drawableWith(effect(effectId))).as("effect " + effectId).contains(ChallengeType.OUT_OF_SIGHT)
                    .doesNotContain(ChallengeType.RUNNING_TIME, ChallengeType.MOVE_ALONG);
        }
        assertThat(drawableWith(effect(117))).as("giving range").doesNotContain(ChallengeType.OUT_OF_SIGHT);
        assertThat(drawableWith(aimed(168, EffectTargets.ONLY_CASTER))).as("a cost for the caster")
                .doesNotContain(ChallengeType.RUNNING_TIME);
    }

    @Test
    void aSpellTooExpensiveToCastDoesNotCount() {
        assertThat(drawableWith(costing(130, 7, SpellLevel.CastLimits.NONE, effect(127))))
                .doesNotContain(ChallengeType.MOVE_ALONG);
        assertThat(drawableWith(costing(130, 6, SpellLevel.CastLimits.NONE, effect(127))))
                .contains(ChallengeType.MOVE_ALONG);
        assertThat(drawableWith(costing(367, 7, SpellLevel.CastLimits.NONE, effect(185))))
                .doesNotContain(ChallengeType.GARDENER);
    }

    @Test
    void oneCapableAllyIsEnough() {
        assertThat(drawable(player(PLAYER, Gender.MALE, 10, 200),
                knowing(player(FRIEND, Gender.MALE, 10, 202), SLOWDOWN), monster(-1, 2, 260)))
                .contains(ChallengeType.MOVE_ALONG);
    }

    @Test
    void cleanHandsNeedsAWayToHurtIndirectly() {
        assertThat(drawableWith(PRESSURE)).as("direct hits only").doesNotContain(ChallengeType.CLEAN_HANDS);
        assertThat(drawableWith(calling(400, HARMLESS_SPELL))).as("a trap that does not hurt")
                .doesNotContain(ChallengeType.CLEAN_HANDS);
        assertThat(drawableWith(calling(181, 46))).as("an unknown creature").doesNotContain(ChallengeType.CLEAN_HANDS);
        assertThat(drawableWith(calling(185, CREATURE))).as("a creature that never plays")
                .doesNotContain(ChallengeType.CLEAN_HANDS);
        assertThat(drawableWith(aimed(5, EffectTargets.NOT_ENEMIES))).as("pushes allies only")
                .doesNotContain(ChallengeType.CLEAN_HANDS);
        Map<String, SpellEffect> indirect = Map.of("poison", lasting(97, 3), "endless poison", lasting(97, -1),
                "AP poison", lasting(131, 3), "push", effect(5), "fear", effect(783), "reflection", lasting(107, 3),
                "trap", calling(400, TRAPPED_SPELL), "glyph", calling(401, TRAPPED_SPELL),
                "creature", calling(181, CREATURE), "turned into a creature", calling(405, CREATURE));
        indirect.forEach((name, effect) ->
                assertThat(drawableWith(effect)).as(name).contains(ChallengeType.CLEAN_HANDS));
    }

    @Test
    void whatACreatureDoesCountsForItsSummoner() {
        assertThat(drawableWith(calling(181, CREATURE)))
                .contains(ChallengeType.MOVE_ALONG, ChallengeType.INCURABLE)
                .doesNotContain(ChallengeType.SELF_DENIAL, ChallengeType.RUNNING_TIME);
    }

    @Test
    void healingIsOnlyForbiddenToWhoCanHeal() {
        assertThat(drawableWith(PRESSURE)).doesNotContain(ChallengeType.INCURABLE, ChallengeType.SELF_DENIAL);
        assertThat(drawableWith(CARE)).contains(ChallengeType.INCURABLE, ChallengeType.SELF_DENIAL);
        assertThat(drawableWith(effect(143))).contains(ChallengeType.INCURABLE, ChallengeType.SELF_DENIAL);
        assertThat(drawableWith(aimed(108, EffectTargets.NOT_CASTER))).as("heals the others only")
                .contains(ChallengeType.INCURABLE).doesNotContain(ChallengeType.SELF_DENIAL);
        assertThat(drawableWith(effect(90))).as("gives one's own life")
                .contains(ChallengeType.INCURABLE).doesNotContain(ChallengeType.SELF_DENIAL);
    }

    @Test
    void elementalNeedsTwoElementsToChooseFrom() {
        assertThat(drawableWith(PRESSURE)).doesNotContain(ChallengeType.ELEMENTAL);
        assertThat(drawableWith(PRESSURE, level(163, effect(92)))).as("earth twice")
                .doesNotContain(ChallengeType.ELEMENTAL);
        assertThat(drawableWith(PRESSURE, level(163, lasting(99, 3)))).as("a poison strikes nobody at once")
                .doesNotContain(ChallengeType.ELEMENTAL);
        assertThat(drawableWith(PRESSURE, FLAME)).contains(ChallengeType.ELEMENTAL);
        assertThat(drawable(armed(knowing(player(PLAYER, Gender.MALE, 10, 200), PRESSURE), 100), monster(-1, 2, 260)))
                .as("a neutral weapon").contains(ChallengeType.ELEMENTAL);
    }

    @Test
    void barbarianAndMysticNeedTheChoiceBetweenWeaponAndSpells() {
        Fighter player = player(PLAYER, Gender.MALE, 10, 200);
        Fighter target = monster(-1, 2, 260);

        assertThat(drawable(knowing(player, PRESSURE), target)).as("bare hands")
                .doesNotContain(ChallengeType.BARBARIAN, ChallengeType.MYSTIC);
        assertThat(drawable(knowing(armed(player, 97), PRESSURE), target))
                .contains(ChallengeType.BARBARIAN, ChallengeType.MYSTIC);
        assertThat(drawable(knowing(armed(player, 97), CARE), target)).as("no spell to win with")
                .contains(ChallengeType.BARBARIAN).doesNotContain(ChallengeType.MYSTIC);
        assertThat(drawable(knowing(armed(player, 97), level(170, lasting(97, 3))), target)).as("a poison is enough")
                .contains(ChallengeType.MYSTIC);
        assertThat(drawable(knowing(armed(player, 108), PRESSURE), target)).as("a weapon that only heals")
                .contains(ChallengeType.INCURABLE)
                .doesNotContain(ChallengeType.BARBARIAN, ChallengeType.SELF_DENIAL);
    }

    @Test
    void petulantNeedsActionsThatAddUpToEveryActionPoint() {
        SpellLevel.CastLimits once = new SpellLevel.CastLimits(1, 0, 0);

        assertThat(drawableWith(PRESSURE)).as("3 + 3").contains(ChallengeType.PETULANT);
        assertThat(drawableWith(costing(170, 4, SpellLevel.CastLimits.NONE, effect(97)))).as("4, then 2 left")
                .doesNotContain(ChallengeType.PETULANT);
        assertThat(drawableWith(costing(170, 3, once, effect(97)))).as("3 once")
                .doesNotContain(ChallengeType.PETULANT);
        assertThat(drawableWith(costing(170, 4, once, effect(97)), costing(171, 2, once, effect(97)))).as("4 + 2")
                .contains(ChallengeType.PETULANT);
        assertThat(drawableWith(costing(170, 3, new SpellLevel.CastLimits(0, 0, 2), effect(97))))
                .as("not available every turn").doesNotContain(ChallengeType.PETULANT);
        assertThat(drawable(knowing(armed(player(PLAYER, Gender.MALE, 10, 200), 97),
                costing(170, 2, once, effect(97))), monster(-1, 2, 260))).as("4 with the weapon + 2")
                .contains(ChallengeType.PETULANT);
        assertThat(drawable(knowing(player(PLAYER, Gender.MALE, 10, 200), PRESSURE),
                player(FRIEND, Gender.MALE, 10, 202), monster(-1, 2, 260))).as("the friend cannot")
                .doesNotContain(ChallengeType.PETULANT);
    }

    @Test
    void anOrderOfLevelsNeedsDifferentLevels() {
        Fighter player = player(PLAYER, Gender.MALE, 10, 200);

        assertThat(drawable(player, monster(-1, 4, 260), monster(-2, 4, 262)))
                .contains(ChallengeType.DESIGNATED_VOLUNTEER)
                .doesNotContain(ChallengeType.CRUEL, ChallengeType.ORDERED);
        assertThat(drawable(player, monster(-1, 2, 260), monster(-2, 4, 262)))
                .contains(ChallengeType.CRUEL, ChallengeType.ORDERED);
        assertThat(drawable(player, player(FRIEND, Gender.MALE, 10, 202), monster(-1, 2, 260)))
                .doesNotContain(ChallengeType.LITTLE_ONES_FIRST);
        assertThat(drawable(player, player(FRIEND, Gender.MALE, 9, 202), monster(-1, 2, 260)))
                .contains(ChallengeType.LITTLE_ONES_FIRST);
    }

    @Test
    void stealingRangeFailsOutOfSightAndPayingActionPointsDoesNotFailRunningTime() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.OUT_OF_SIGHT, ChallengeType.RUNNING_TIME);

        assertThat(challenges.spellCast(fight, PLAYER, level(171, aimed(168, EffectTargets.ONLY_CASTER)),
                SpellCasting.Kind.NORMAL, hit(fight, -1))).isEmpty();
        assertThat(challenges.spellCast(fight, PLAYER, level(170, effect(320)), SpellCasting.Kind.NORMAL,
                hit(fight, -1))).containsExactly(new ChallengeUpdate.Failed(ChallengeType.OUT_OF_SIGHT));
    }

    // ------------------------------------------------------------------ focus

    private static List<Event> both(List<Event> first, List<Event> second) {
        List<Event> events = new ArrayList<>(first);
        events.addAll(second);
        return events;
    }

    private static Fight againstThree() {
        return started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 4, 262),
                monster(-3, 6, 264));
    }

    private static List<ChallengeUpdate> strike(FightChallenges challenges, Fight fight, List<Event> events) {
        return challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, events);
    }

    private static final ChallengeUpdate FOCUS_FAILED = new ChallengeUpdate.Failed(ChallengeType.FOCUS);

    @Test
    void focusFailsWhenAnotherEnemyIsAttackedOrEvenKilledFirst() {
        Fight hurt = againstThree();
        FightChallenges hurting = track(hurt, ChallengeType.FOCUS);
        assertThat(strike(hurting, hurt, hit(hurt, -1))).isEmpty();
        assertThat(strike(hurting, hurt, hit(hurt, -1))).isEmpty();
        assertThat(strike(hurting, hurt, hit(hurt, -2))).containsExactly(FOCUS_FAILED);

        Fight killed = againstThree();
        FightChallenges killing = track(killed, ChallengeType.FOCUS);
        strike(killing, killed, hit(killed, -1));
        assertThat(strike(killing, killed, kill(killed, -2))).containsExactly(FOCUS_FAILED);
    }

    @Test
    void focusFailsWhenOneSpellLeavesTwoEnemiesHurt() {
        Fight fight = againstThree();
        FightChallenges challenges = track(fight, ChallengeType.FOCUS);

        assertThat(strike(challenges, fight, both(hit(fight, -1), hit(fight, -2)))).containsExactly(FOCUS_FAILED);
    }

    @Test
    void focusMovesToTheEnemyHurtByTheSpellThatFinishedTheOther() {
        Fight fight = againstThree();
        FightChallenges challenges = track(fight, ChallengeType.FOCUS);

        assertThat(strike(challenges, fight, both(hit(fight, -2), kill(fight, -1)))).isEmpty();
        assertThat(strike(challenges, fight, hit(fight, -2))).isEmpty();
        assertThat(strike(challenges, fight, hit(fight, -3))).as("-2 is still standing").containsExactly(FOCUS_FAILED);
    }

    @Test
    void focusAcceptsThatOneSpellKillsSeveralEnemies() {
        Fight fight = againstThree();
        FightChallenges challenges = track(fight, ChallengeType.FOCUS);

        assertThat(strike(challenges, fight, both(kill(fight, -1), kill(fight, -2)))).isEmpty();
        assertThat(strike(challenges, fight, kill(fight, -3))).isEmpty();
        assertThat(challenges.fightEnded(fight, FightTeam.CHALLENGERS))
                .containsExactly(new ChallengeUpdate.Succeeded(ChallengeType.FOCUS));
    }

    @Test
    void focusIsFreeAgainOnceAPoisonFinishesTheTarget() {
        Fight fight = againstThree();
        FightChallenges challenges = track(fight, ChallengeType.FOCUS);

        strike(challenges, fight, hit(fight, -1));
        challenges.effectsApplied(fight, -1, kill(fight, -1));

        assertThat(strike(challenges, fight, hit(fight, -2))).isEmpty();
    }

    // ------------------------------------------------------------------ actions

    @Test
    void thriftyAndVersatileForbidTheSameSpellTwice() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.THRIFTY, ChallengeType.VERSATILE,
                ChallengeType.STUBBORN);
        challenges.turnStarted(fight, PLAYER);

        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, -1)))
                .isEmpty();
        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.CRITICAL_FAILURE, List.of()))
                .containsExactlyInAnyOrder(new ChallengeUpdate.Failed(ChallengeType.THRIFTY),
                        new ChallengeUpdate.Failed(ChallengeType.VERSATILE));
        assertThat(challenges.spellCast(fight, PLAYER, FLAME, SpellCasting.Kind.NORMAL, hit(fight, -1)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.STUBBORN));
    }

    @Test
    void elementalKeepsTheFirstElementUsed() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.ELEMENTAL);

        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, -1)))
                .isEmpty();
        assertThat(challenges.spellCast(fight, PLAYER, FLAME, SpellCasting.Kind.NORMAL, hit(fight, -1)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.ELEMENTAL));
    }

    @Test
    void cleanHandsAllowsHurtingButNotFinishingWithADirectHit() {
        for (SpellLevel attack : List.of(PRESSURE, level(Weapon.SPELL_ID, effect(97)))) {
            Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
            FightChallenges challenges = track(fight, ChallengeType.CLEAN_HANDS);

            assertThat(challenges.spellCast(fight, PLAYER, attack, SpellCasting.Kind.NORMAL,
                    directHit(fight, 5))).as("hurt, still standing").isEmpty();
            assertThat(challenges.spellCast(fight, PLAYER, attack, SpellCasting.Kind.NORMAL,
                    directHit(fight, 1000)))
                    .containsExactly(new ChallengeUpdate.Failed(ChallengeType.CLEAN_HANDS));
        }
    }

    @Test
    void cleanHandsAllowsFinishingWithAPoisonOrATrapAfterDirectHits() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.CLEAN_HANDS);
        challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, directHit(fight, 5));

        assertThat(challenges.effectsApplied(fight, PLAYER, directHit(fight, 1000))).isEmpty();
        assertThat(challenges.fightEnded(fight, FightTeam.CHALLENGERS))
                .containsExactly(new ChallengeUpdate.Succeeded(ChallengeType.CLEAN_HANDS));
    }

    @Test
    void cleanHandsLooksAtWhatFinishesTheMonsterWhenASpellHitsAndPushes() {
        SpellLevel hitAndPush = new SpellLevel(163, 1, 1, 3,
                new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0, false,
                SpellLevel.CastLimits.NONE, List.of(effect(97), effect(5)), List.of(), Set.of(), Set.of());

        Fight pushed = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        List<Event> collision = new ArrayList<>(directHit(pushed, 5));
        collision.addAll(kill(pushed, -1));
        assertThat(track(pushed, ChallengeType.CLEAN_HANDS).spellCast(pushed, PLAYER, hitAndPush,
                SpellCasting.Kind.NORMAL, collision)).as("finished against an obstacle").isEmpty();

        Fight struck = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        assertThat(track(struck, ChallengeType.CLEAN_HANDS).spellCast(struck, PLAYER, hitAndPush,
                SpellCasting.Kind.NORMAL, directHit(struck, 1000))).as("finished by the hit itself")
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.CLEAN_HANDS));
    }

    @Test
    void healingFailsIncurableAndHealingOneselfFailsSelfDenial() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        fight.damage(PLAYER, 20);
        FightChallenges challenges = track(fight, ChallengeType.INCURABLE, ChallengeType.SELF_DENIAL);
        challenges.turnStarted(fight, PLAYER);

        assertThat(challenges.spellCast(fight, PLAYER, CARE, SpellCasting.Kind.NORMAL,
                List.of(new Event.LifeChanged(PLAYER, fight.heal(PLAYER, 10))))).containsExactlyInAnyOrder(
                new ChallengeUpdate.Failed(ChallengeType.INCURABLE),
                new ChallengeUpdate.Failed(ChallengeType.SELF_DENIAL));
    }

    @Test
    void removingMovementPointsFromAnEnemyFailsMoveAlong() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.MOVE_ALONG, ChallengeType.RUNNING_TIME);

        assertThat(challenges.spellCast(fight, PLAYER, SLOWDOWN, SpellCasting.Kind.NORMAL,
                List.of(new Event.PointsDodged(-1, false, 1))))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.MOVE_ALONG));
    }

    @Test
    void losingLifeFailsUntouchable() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges challenges = track(fight, ChallengeType.UNTOUCHABLE);

        assertThat(challenges.spellCast(fight, -1, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, PLAYER)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.UNTOUCHABLE));
    }

    // ------------------------------------------------------------------ en équipe

    @Test
    void whoFinishesTheMonstersMatters() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), player(FRIEND, Gender.FEMALE, 5, 202),
                monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.NO_MEN_KILLING, ChallengeType.NO_WOMEN_KILLING,
                ChallengeType.LITTLE_ONES_FIRST, ChallengeType.SHARING);

        assertThat(challenges.effectsApplied(fight, FRIEND, kill(fight, -1)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.NO_WOMEN_KILLING));
        assertThat(challenges.effectsApplied(fight, PLAYER, kill(fight, -2))).as("each one finished a monster")
                .containsExactlyInAnyOrder(new ChallengeUpdate.Failed(ChallengeType.NO_MEN_KILLING),
                        new ChallengeUpdate.Failed(ChallengeType.LITTLE_ONES_FIRST),
                        new ChallengeUpdate.Succeeded(ChallengeType.SHARING));
        assertThat(challenges.fightEnded(fight, FightTeam.CHALLENGERS)).isEmpty();
    }

    @Test
    void duelForbidsTwoPlayersOnTheSameMonsterAndSurvivorAFallenAlly() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), player(FRIEND, Gender.FEMALE, 5, 202),
                monster(-1, 2, 260), monster(-2, 4, 262));
        FightChallenges challenges = track(fight, ChallengeType.DUEL, ChallengeType.SURVIVOR);

        assertThat(challenges.spellCast(fight, PLAYER, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, -1)))
                .isEmpty();
        assertThat(challenges.spellCast(fight, FRIEND, PRESSURE, SpellCasting.Kind.NORMAL, hit(fight, -1)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.DUEL));
        assertThat(challenges.effectsApplied(fight, -1, kill(fight, FRIEND)))
                .containsExactly(new ChallengeUpdate.Failed(ChallengeType.SURVIVOR));
    }

    // ------------------------------------------------------------------ fin du combat

    @Test
    void aWonFightValidatesWhatDidNotFailAndALostOneFailsEverything() {
        Fight won = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges kept = track(won, ChallengeType.UNTOUCHABLE, ChallengeType.ZOMBIE);
        kept.turnStarted(won, PLAYER);
        kept.turnEnded(won, GRID, PLAYER);

        assertThat(kept.fightEnded(won, FightTeam.CHALLENGERS))
                .containsExactly(new ChallengeUpdate.Succeeded(ChallengeType.UNTOUCHABLE));
        assertThat(kept.bonus()).isEqualTo(40 + 5);

        Fight lost = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260));
        FightChallenges failed = track(lost, ChallengeType.UNTOUCHABLE);
        List<ChallengeUpdate> updates = new ArrayList<>(failed.fightEnded(lost, FightTeam.DEFENDERS));

        assertThat(updates).containsExactly(new ChallengeUpdate.Failed(ChallengeType.UNTOUCHABLE));
        assertThat(failed.bonus()).isZero();
    }

    @Test
    void theTrialsOfAGuardianBearTheirOwnNumbersAndAimAtHim() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), monster(-1, 2, 260), monster(-2, 2, 262));
        FightChallenges trials = FightChallenges.trials(fight, Set.of(112, 89, 113, 9999), -2,
                new SplittableRandom(3));

        assertThat(trials.challenges()).extracting(challenge -> trials.numberOf(challenge.type()))
                .containsExactlyInAnyOrder(112, 89, 113);
        assertThat(trials.challenges()).filteredOn(challenge -> challenge.target().isPresent())
                .extracting(challenge -> challenge.target().getAsLong()).containsExactly(-2L);

        trials.effectsApplied(fight, PLAYER, kill(fight, -1));
        trials.fightEnded(fight, FightTeam.CHALLENGERS);
        assertThat(trials.succeeded()).as("the guardian did not fall first").containsExactlyInAnyOrder(89, 113);
        assertThat(trials.bonus()).isZero();
    }

    @Test
    void aDuoIsNoMoreThanTwoCharacters() {
        Fight fight = started(player(PLAYER, Gender.MALE, 10, 200), player(FRIEND, Gender.MALE, 10, 202),
                player(9, Gender.MALE, 10, 204), monster(-1, 2, 260));
        FightChallenges trials = FightChallenges.trials(fight, Set.of(113, 114), -1, new SplittableRandom(3));

        trials.fightEnded(fight, FightTeam.CHALLENGERS);

        assertThat(trials.succeeded()).containsExactly(114);
    }

}
