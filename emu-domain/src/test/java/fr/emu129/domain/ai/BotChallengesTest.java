package fr.emu129.domain.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.ai.core.AiStep;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.fight.challenge.ChallengeDiscipline;
import fr.emu129.domain.fight.challenge.ChallengeType;
import fr.emu129.domain.fight.challenge.FightChallenges;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Un bot joue son tour sans faire échouer le challenge du combat. */
class BotChallengesTest {

    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final long BOT = 7;
    private static final long FRIEND = 8;
    private static final AreaOfEffect CROSS = new AreaOfEffect('X', 2);

    private static final SpellLevel PUNCH = spell(1, 1, 100, 5, AreaOfEffect.SINGLE_CELL);
    private static final SpellLevel ARROW = spell(2, 6, 100, 5, AreaOfEffect.SINGLE_CELL);
    private static final SpellLevel BLAST = spell(3, 6, 100, 9, CROSS);
    private static final SpellLevel FLAME = spell(4, 6, 99, 4, AreaOfEffect.SINGLE_CELL);
    private static final SpellLevel CARE = spell(5, 6, 108, 10, AreaOfEffect.SINGLE_CELL);

    private static final SpellLevel FAR_ARROW = spell(6, 8, 100, 5, AreaOfEffect.SINGLE_CELL);

    private static SpellLevel spell(int id, int reach, int effect, int power, AreaOfEffect area) {
        return new SpellLevel(id, 1, 0, 3, new SpellLevel.CastRange(effect == 108 ? 0 : 1, reach, false, false, false,
                false), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(effect, power, 0, 0, 0, 0, "", area)), List.of(), Set.of(), Set.of());
    }

    private static int cell(int x, int y) {
        return GRID.cellAt(x, y).orElseThrow();
    }

    private static Fighter player(long id, Gender gender, int level, int cell, int life, SpellLevel... spells) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(id), new AccountId(1),
                new CharacterName(id == BOT ? "Robot" : "Equipier"), Breed.IOP, gender, new Level(level),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        return new Fighter(id, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), level, cell,
                life, 50, 6, 3, id == BOT ? 200 : 100, Resistances.NONE, FighterStats.NONE,
                Arrays.stream(spells).collect(Collectors.toMap(SpellLevel::spellId, Function.identity())), true, false);
    }

    private static Fighter bot(int cell, SpellLevel... spells) {
        return player(BOT, Gender.MALE, 20, cell, 50, spells);
    }

    private static Fighter monster(long id, int level, int cell, int life) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), level, cell, life, 100, 4, 2, 0,
                Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    /** Un combat suivi par ses challenges, où c'est au bot de jouer. */
    private static final class Scene {
        private final Fight fight;
        private final FightChallenges challenges;
        private final ChallengeType type;

        private Scene(ChallengeType type, int seed, Fighter... fighters) {
            this.type = type;
            fight = new Fight(1, 1, new MonsterGroup(-1, 1, Orientation.SOUTH_EAST,
                    List.of(new MonsterGroup.Member(LARVA, 2))), new FightPlaces(List.of(1), List.of(2)),
                    List.of(fighters));
            fight.start();
            fight.beginNextTurn();
            challenges = FightChallenges.of(fight, List.of(type), new SplittableRandom(seed));
            challenges.turnStarted(fight, BOT);
        }

        /** Personne ne fait rien jusqu'au tour du bot, à ce tour de combat. */
        private void reachRound(int round) {
            while (fight.round() < round || !fight.isTurnOf(BOT)) {
                fight.beginNextTurn();
            }
            challenges.turnStarted(fight, BOT);
        }

        private List<AiStep> play() {
            ChallengeDiscipline discipline = ChallengeDiscipline.of(fight, GRID, BOT, List.of(challenges));
            List<AiStep> steps = new MonsterAi().playTurn(fight, GRID, BOT, new SplittableRandom(1), discipline)
                    .steps();
            report(steps);
            return steps;
        }

        /** Les challenges apprennent ce que le bot a fait après coup, comme en jeu. */
        private void report(List<AiStep> steps) {
            for (AiStep step : steps) {
                if (step instanceof AiStep.Cast cast) {
                    challenges.spellCast(fight, BOT, cast.outcome().level(), cast.outcome().kind(),
                            cast.outcome().events());
                }
            }
            challenges.turnEnded(fight, GRID, BOT);
        }

        private Challenge.Status status() {
            return challenges.challenges().stream().filter(found -> found.type() == type).findFirst().orElseThrow()
                    .status();
        }

        private long target() {
            return challenges.challenges().getFirst().target().orElseThrow();
        }

        private int lifeOf(long id) {
            return fight.fighter(id).orElseThrow().life();
        }
    }

    private static List<AiStep> casts(List<AiStep> steps) {
        return steps.stream().filter(AiStep.Cast.class::isInstance).toList();
    }

    // ------------------------------------------------------------------ déplacements

    /** À trois cases d'un monstre et deux d'un ami : chaque challenge de déplacement est à sa portée. */
    @ParameterizedTest
    @EnumSource(value = ChallengeType.class,
            names = {"ZOMBIE", "STATUE", "NOMAD", "BOLD", "STICKY", "HERMIT", "FAINTHEARTED"})
    void itEndsItsTurnWhereTheChallengeAsks(ChallengeType type) {
        for (SpellLevel attack : List.of(PUNCH, ARROW)) {
            Scene scene = new Scene(type, 1, bot(cell(10, 3), attack),
                    player(FRIEND, Gender.FEMALE, 20, cell(12, 3), 50), monster(-1, 5, cell(10, 0), 90));

            scene.play();

            assertThat(scene.status()).as("%s with spell %d", type, attack.spellId())
                    .isEqualTo(Challenge.Status.RUNNING);
        }
    }

    @Test
    void aFaintheartedBotStillShootsFromAfar() {
        Scene scene = new Scene(ChallengeType.FAINTHEARTED, 1, bot(cell(10, 3), ARROW),
                monster(-1, 5, cell(10, 0), 90));

        assertThat(casts(scene.play())).hasSize(2);
    }

    @Test
    void aBoldBotShootsThenWalksToTheMonster() {
        Scene scene = new Scene(ChallengeType.BOLD, 1, bot(cell(10, 3), ARROW), monster(-1, 5, cell(10, 0), 90));

        assertThat(casts(scene.play())).hasSize(2);
        assertThat(scene.status()).isEqualTo(Challenge.Status.RUNNING);
    }

    // ------------------------------------------------------------------ cibles

    @Test
    void itFinishesTheWoundedMonsterBeforeAnother() {
        Scene scene = new Scene(ChallengeType.FOCUS, 1, bot(cell(10, 3), ARROW, BLAST),
                monster(-1, 5, cell(10, 0), 90), monster(-2, 5, cell(11, 0), 4));
        int wounded = scene.fight.damage(-1, 10);
        scene.challenges.spellCast(scene.fight, BOT, FLAME, SpellCasting.Kind.NORMAL,
                List.of(new SpellCasting.Event.LifeChanged(-1, -wounded)));

        scene.play();

        assertThat(scene.lifeOf(-1)).isLessThan(80);
        assertThat(scene.lifeOf(-2)).isEqualTo(4);
        assertThat(scene.status()).isEqualTo(Challenge.Status.RUNNING);
    }

    @ParameterizedTest
    @EnumSource(value = ChallengeType.class, names = {"ELITIST", "UNPREDICTABLE", "DESIGNATED_VOLUNTEER", "HITMAN"})
    void itOnlyHitsTheDesignatedMonster(ChallengeType type) {
        for (int seed = 0; seed < 8; seed++) {
            Scene scene = new Scene(type, seed, bot(cell(10, 3), ARROW, BLAST), monster(-1, 5, cell(10, 0), 60),
                    monster(-2, 5, cell(11, 0), 5), monster(-3, 5, cell(9, 1), 60));
            long target = scene.target();

            List<AiStep> steps = scene.play();

            assertThat(casts(steps)).isNotEmpty();
            assertThat(scene.lifeOf(target)).isLessThan(target == -2 ? 5 : 60);
            assertThat(scene.status()).isNotEqualTo(Challenge.Status.FAILED);
        }
    }

    @Test
    void itLeavesTheReprievedMonsterForTheEnd() {
        for (int seed = 0; seed < 8; seed++) {
            Scene scene = new Scene(ChallengeType.REPRIEVE, seed, bot(cell(10, 3), ARROW),
                    monster(-1, 5, cell(10, 0), 5), monster(-2, 5, cell(11, 0), 60));
            long target = scene.target();

            assertThat(casts(scene.play())).isNotEmpty();
            assertThat(scene.fight.fighter(target).orElseThrow().alive() || target == -1 && scene.lifeOf(-2) == 0)
                    .isTrue();
            assertThat(scene.status()).isNotEqualTo(Challenge.Status.FAILED);
        }
    }

    @Test
    void itKillsInTheOrderOfLevels() {
        Fighter[] group = {monster(-1, 9, cell(10, 0), 5), monster(-2, 3, cell(11, 0), 60)};

        Scene cruel = new Scene(ChallengeType.CRUEL, 1, bot(cell(10, 3), ARROW), group[0], group[1]);
        cruel.play();
        assertThat(cruel.lifeOf(-1)).isEqualTo(5);
        assertThat(cruel.lifeOf(-2)).isLessThan(60);

        Scene ordered = new Scene(ChallengeType.ORDERED, 1, bot(cell(10, 3), ARROW),
                monster(-1, 3, cell(10, 0), 5), monster(-2, 9, cell(11, 0), 60));
        ordered.play();
        assertThat(ordered.lifeOf(-1)).isEqualTo(5);
        assertThat(ordered.lifeOf(-2)).isLessThan(60);
    }

    @ParameterizedTest
    @EnumSource(value = ChallengeType.class, names = {"NO_MEN_KILLING", "LITTLE_ONES_FIRST", "MULES_FIRST"})
    void itLeavesTheLastBlowToTheRightPlayer(ChallengeType type) {
        Scene scene = new Scene(type, 1, bot(cell(10, 3), ARROW),
                player(FRIEND, Gender.FEMALE, 2, cell(12, 3), 50), monster(-1, 5, cell(10, 0), 5));

        scene.play();

        assertThat(scene.lifeOf(-1)).isEqualTo(5);
        assertThat(scene.status()).isEqualTo(Challenge.Status.RUNNING);
    }

    @Test
    void itFinishesTheMonstersItselfOnceTheOthersHaveFallen() {
        Scene scene = new Scene(ChallengeType.MULES_FIRST, 1, bot(cell(10, 3), ARROW),
                player(FRIEND, Gender.FEMALE, 2, cell(12, 3), 50), monster(-1, 5, cell(10, 0), 5));
        scene.fight.damage(FRIEND, 1000);

        scene.play();

        assertThat(scene.lifeOf(-1)).isZero();
    }

    /** Une poussée contre un obstacle, ou un effet qui ne part qu'une fois sur cinq, peut aussi achever. */
    @Test
    void itAvoidsTheBlowsThatCouldKillByChance() {
        SpellLevel push = new SpellLevel(7, 1, 0, 3, ARROW.range(), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(100, 2, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL),
                        new SpellEffect(5, 4, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        SpellLevel gamble = new SpellLevel(8, 1, 0, 3, ARROW.range(), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(100, 50, 0, 0, 0, 20, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        for (SpellLevel risky : List.of(push, gamble)) {
            Scene scene = new Scene(ChallengeType.NO_MEN_KILLING, 1, bot(cell(10, 3), risky),
                    player(FRIEND, Gender.FEMALE, 20, cell(12, 3), 50), monster(-1, 5, cell(10, 0), 30));

            assertThat(casts(scene.play())).isEmpty();
        }
    }

    // ------------------------------------------------------------------ sorts

    @ParameterizedTest
    @EnumSource(value = ChallengeType.class, names = {"THRIFTY", "VERSATILE"})
    void itNeverRepeatsASpell(ChallengeType type) {
        Scene scene = new Scene(type, 1, bot(cell(10, 3), ARROW),
                player(FRIEND, Gender.FEMALE, 20, cell(12, 3), 50, ARROW), monster(-1, 5, cell(10, 0), 90));

        assertThat(casts(scene.play())).hasSize(1);
        assertThat(scene.status()).isEqualTo(Challenge.Status.RUNNING);
    }

    @ParameterizedTest
    @EnumSource(value = ChallengeType.class, names = {"STUBBORN", "ELEMENTAL", "INCURABLE"})
    void itKeepsToTheSpellsTheChallengeAllows(ChallengeType type) {
        Scene scene = new Scene(type, 1, bot(cell(10, 3), ARROW, FLAME, CARE),
                player(FRIEND, Gender.FEMALE, 20, cell(12, 3), 5), monster(-1, 5, cell(10, 0), 90));

        assertThat(casts(scene.play())).hasSize(2);
        assertThat(scene.status()).isEqualTo(Challenge.Status.RUNNING);
    }

    @Test
    void itHealsItsFriendsButNotItself() {
        Scene scene = new Scene(ChallengeType.SELF_DENIAL, 1,
                player(BOT, Gender.MALE, 20, cell(10, 3), 4, ARROW, CARE),
                player(FRIEND, Gender.FEMALE, 20, cell(12, 3), 5), monster(-1, 5, cell(10, 0), 90));

        scene.play();

        assertThat(scene.lifeOf(BOT)).isEqualTo(4);
        assertThat(scene.lifeOf(FRIEND)).isGreaterThan(5);
        assertThat(scene.status()).isEqualTo(Challenge.Status.RUNNING);
    }

    @Test
    void itRepeatsItsSpellsOnceNobodyHasANewAttack() {
        Scene scene = new Scene(ChallengeType.THRIFTY, 1, bot(cell(10, 3), ARROW), monster(-1, 5, cell(10, 0), 90));

        assertThat(casts(scene.play())).hasSize(2);
    }

    @Test
    void itStaysInRangeOfTheAttackItMayNotRepeatThisTurn() {
        Scene scene = new Scene(ChallengeType.VERSATILE, 1, bot(cell(10, 5), FAR_ARROW),
                monster(-1, 5, cell(10, 0), 90));

        scene.play();

        assertThat(GRID.distance(scene.fight.fighter(BOT).orElseThrow().cellId(), cell(10, 0))).isBetween(5, 8);
    }

    @Test
    void stubbornItChoosesAnAttackItCanPayFor() {
        SpellLevel costly = new SpellLevel(7, 1, 0, 9, ARROW.range(), 0, 0, false, SpellLevel.CastLimits.NONE,
                ARROW.effects(), List.of(), Set.of(), Set.of());
        SpellLevel slow = new SpellLevel(8, 1, 0, 3, ARROW.range(), 0, 0, false, new SpellLevel.CastLimits(0, 0, 3),
                ARROW.effects(), List.of(), Set.of(), Set.of());
        Scene scene = new Scene(ChallengeType.STUBBORN, 1, bot(cell(10, 3), costly, slow),
                monster(-1, 5, cell(10, 0), 90));

        assertThat(casts(scene.play())).hasSize(1);
    }

    // ------------------------------------------------------------------ quand rien n'est à respecter

    @Test
    void aFailedChallengeNoLongerHoldsItBack() {
        Scene scene = new Scene(ChallengeType.STATUE, 1, bot(cell(10, 3), PUNCH), monster(-1, 5, cell(10, 0), 90));
        scene.challenges.fightEnded(scene.fight, FightTeam.DEFENDERS);

        assertThat(ChallengeDiscipline.of(scene.fight, GRID, BOT, List.of(scene.challenges)).free()).isTrue();
        assertThat(casts(scene.play())).hasSize(2);
    }

    @Test
    void monstersHaveNothingToRespect() {
        Scene scene = new Scene(ChallengeType.STATUE, 1, bot(cell(10, 3), PUNCH), monster(-1, 5, cell(10, 0), 90));

        assertThat(ChallengeDiscipline.of(scene.fight, GRID, -1, List.of(scene.challenges)).free()).isTrue();
    }

    @Test
    void itPutsTheFightFirstWhenNoMonsterFallsAnymore() {
        Scene scene = new Scene(ChallengeType.STATUE, 1, bot(cell(10, 5), PUNCH), monster(-1, 5, cell(10, 0), 90));

        scene.reachRound(15);
        scene.play();
        assertThat(scene.fight.fighter(BOT).orElseThrow().cellId()).isEqualTo(cell(10, 5));

        scene.reachRound(16);
        scene.play();
        assertThat(GRID.distance(scene.fight.fighter(BOT).orElseThrow().cellId(), cell(10, 0))).isLessThan(5);
    }

    @Test
    void itWaitsAgainForTheChallengeAfterAMonsterFalls() {
        Scene scene = new Scene(ChallengeType.STATUE, 1, bot(cell(10, 5), PUNCH), monster(-1, 5, cell(10, 0), 90),
                monster(-2, 5, cell(3, 0), 90));
        scene.reachRound(10);
        scene.challenges.effectsApplied(scene.fight, BOT, List.of(new SpellCasting.Event.Died(-2)));
        scene.reachRound(20);

        assertThat(ChallengeDiscipline.of(scene.fight, GRID, BOT, List.of(scene.challenges)).free()).isFalse();
    }
}
