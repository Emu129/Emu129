package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.ai.MonsterAi;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.Gear;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Les sorts de classe de la saison, lancés dans un vrai combat. */
class ClassSpellsTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve", 1563, "-1,-1,-1", List.of(2));
    private static final int PLAYER_CELL = 200;
    /** À deux cases du joueur, en ligne. */
    private static final int MONSTER_CELL = PLAYER_CELL + 2 * WIDTH;
    private static final long PLAYER = 7;
    private static final long MONSTER = -1;
    private static final int LIFE = 1000;

    private static final int QUIVER = 20300;
    private static final int CORDON = 20301;
    private static final int SWORN_ENEMY = 20302;
    private static final int SENTINEL = 20303;
    private static final int RETREAT = 20304;
    private static final int THREAT = 20351;
    private static final int ART_OF_WAR = 20352;
    private static final int COVER = 20353;
    private static final int CLEAVER = 20354;
    private static final int PICKPOCKET = 20401;
    private static final int AMBUSH = 20402;
    private static final int NET = 20403;
    private static final int TRAPDOOR = 20404;
    private static final long FRIEND = 8;
    private static final int FRIEND_CELL = PLAYER_CELL - (WIDTH - 1);
    private static final int SWORD_TYPE = Weapon.SWORD;
    /** 10 dommages de feu pour 4 PA, jusqu'à deux cases. */
    private static final Weapon SWORD = new Weapon(40, SWORD_TYPE, new WeaponStats(4, 1, 2, 0, 0, 0, false, false),
            List.of(new ItemEffect(99, 10, 10, "")));

    private final ClassSpells classSpells = ClassSpells.read();

    /** Un combat au tour d'un personnage de cette classe, dont tous les sorts sont à ce rang. */
    private Fight fight(Breed breed, int rank) {
        return fight(breed, rank, Optional.of(SWORD));
    }

    private Fight fight(Breed breed, int rank, Optional<Weapon> weapon) {
        return fight(breed, rank, weapon, Alignment.NEUTRAL);
    }

    private Fight fight(Breed breed, int rank, Optional<Weapon> weapon, Alignment alignment) {
        Map<Integer, SpellLevel> known = classSpells.byBreed().get(breed).stream().filter(spell -> !spell.passive())
                .map(spell -> spell.level(rank).orElseThrow())
                .collect(Collectors.toMap(SpellLevel::spellId, Function.identity()));
        PlayerCharacter character = new PlayerCharacter(new CharacterId(PLAYER), new AccountId(1),
                new CharacterName("Saison"), breed, Gender.MALE, new Level(100), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL))
                .withAllegiance(new Allegiance(alignment, 0, 0, 0, false, 0));
        Fighter player = new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE,
                Optional.empty(), weapon, Gear.NONE), 100, PLAYER_CELL, LIFE, LIFE, 20, 3, 100,
                Resistances.NONE, FighterStats.NONE, known, false, false);
        Fighter monster = new Fighter(MONSTER, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, MONSTER_CELL,
                LIFE, LIFE, 4, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
        Fighter friend = new Fighter(FRIEND, FightTeam.CHALLENGERS, new Combatant.Monster(LARVA, 1), 1, FRIEND_CELL,
                LIFE, LIFE, 4, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, MONSTER_CELL, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(LARVA, 2))), new FightPlaces(List.of(PLAYER_CELL, FRIEND_CELL),
                List.of(MONSTER_CELL)), List.of(player, friend, monster));
        fight.useCatalog(new CombatCatalog() {
            @Override
            public Optional<SpellLevel> spellLevel(int spellId, int level) {
                return classSpells.triggered().stream().filter(spell -> spell.id() == spellId).findFirst()
                        .flatMap(spell -> spell.level(level));
            }

            @Override
            public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
                return SeasonSummons.read().monsters().entrySet().stream()
                        .filter(entry -> entry.getKey().id() == monsterId).findFirst().map(entry -> {
                            MonsterGradeStats stats = entry.getValue().get(grade - 1);
                            return new Fighter(id, team, new Combatant.Monster(entry.getKey(), grade), stats.level(),
                                    cellId, stats.life(), stats.life(), stats.actionPoints(), stats.movementPoints(), 0,
                                    Resistances.NONE, FighterStats.NONE, spellsOf(stats, false).stream()
                                    .collect(Collectors.toMap(SpellLevel::spellId, Function.identity())), true, false);
                        });
            }

            @Override
            public List<SpellLevel> passivesOf(Fighter fighter) {
                Combatant.Monster monster = (Combatant.Monster) fighter.combatant();
                return spellsOf(SeasonSummons.read().monsters().get(monster.monster()).get(monster.grade() - 1), true);
            }

            private List<SpellLevel> spellsOf(MonsterGradeStats stats, boolean passive) {
                return stats.spells().stream().flatMap(known -> classSpells.triggered().stream()
                        .filter(spell -> spell.id() == known.spellId() && spell.passive() == passive)
                        .map(spell -> spell.level(known.level()).orElseThrow())).toList();
            }
        });
        fight.start();
        SpellCasting.applyPassives(fight, GRID, PLAYER, classSpells.byBreed().get(breed).stream()
                .filter(Spell::passive).map(spell -> spell.level(rank).orElseThrow()).toList(),
                new SplittableRandom(1));
        fight.beginNextTurn();
        return fight;
    }

    /** Lance le sort jusqu'à ce qu'il parte sans échec ni coup critique. */
    private static SpellCasting.Outcome cast(Fight fight, int spellId, int cell) {
        return SpellCasting.cast(fight, GRID, PLAYER, spellId, cell, new SplittableRandom(1));
    }

    private static int lifeLostByTheMonster(Fight fight) {
        return LIFE - fight.fighter(MONSTER).orElseThrow().life();
    }

    @Test
    void everySeasonClassHasAPassiveAndFourActivesThatTheFightKnows() {
        assertThat(classSpells.byBreed()).containsOnlyKeys(Breed.values()).allSatisfy((breed, spells) -> {
            assertThat(spells).extracting(Spell::passive).containsExactly(true, false, false, false, false);
            assertThat(spells).allSatisfy(spell -> {
                assertThat(spell.levels()).extracting(SpellLevel::requiredLevel).containsExactly(1, 50, 100);
                assertThat(spell.levels()).allSatisfy(level -> assertThat(level.effects()).isNotEmpty()
                        .allMatch(effect -> EffectKind.of(effect.effectId()).isPresent()));
            });
        });
    }

    @Test
    void theTextsGiveEverySpellItsNameAndDescription() {
        assertThat(classSpells.texts().lines()).hasSize(154)
                .allSatisfy(line -> assertThat(line).matches("S\\[20[2345]\\d\\d] = \\{l1: .+, l2: .+, l3: .+, "
                        + "d: \".{20,}\", n: \".{4,}\".*};"));
    }

    @Test
    void theMagicQuiverGivesRangeForTheWholeFight() {
        for (int rank = 1; rank <= 3; rank++) {
            Fight fight = fight(Breed.CRA, rank);
            assertThat(fight.buffs(PLAYER)).singleElement().satisfies(buff -> {
                assertThat(buff.spellId()).isEqualTo(QUIVER);
                assertThat(buff.remainingTurns()).isEqualTo(-1);
            });
            assertThat(fight.bonus(PLAYER, Statistic.RANGE)).isEqualTo(rank);
        }
    }

    @Test
    void theCordonHitsOnItsRingOnly() {
        Fight onTheRing = fight(Breed.CRA, 3);
        cast(onTheRing, CORDON, MONSTER_CELL);
        assertThat(lifeLostByTheMonster(onTheRing)).as("at the centre").isZero();

        Fight aimedBeyond = fight(Breed.CRA, 3);
        cast(aimedBeyond, CORDON, MONSTER_CELL + WIDTH - 1);
        assertThat(lifeLostByTheMonster(aimedBeyond)).as("5 in each of the five elements").isEqualTo(25);
    }

    @Test
    void theSwornEnemyTakesMoreDamageAndCannotBeChanged() {
        Fight without = fight(Breed.CRA, 3);
        cast(without, RETREAT, MONSTER_CELL);
        Fight with = fight(Breed.CRA, 3);
        cast(with, SWORN_ENEMY, MONSTER_CELL);
        cast(with, RETREAT, MONSTER_CELL);

        assertThat(lifeLostByTheMonster(with)).isEqualTo(lifeLostByTheMonster(without) * 140 / 100);
        assertThat(cast(with, SWORN_ENEMY, MONSTER_CELL)).isInstanceOf(SpellCasting.Outcome.Refused.class);
    }

    @Test
    void theSentinelStopsMovingToShootFurtherAndHarderThisTurn() {
        Fight fight = fight(Breed.CRA, 1);
        cast(fight, SENTINEL, PLAYER_CELL);

        assertThat(fight.remainingMovementPoints()).isZero();
        assertThat(fight.bonus(PLAYER, Statistic.RANGE)).as("with the quiver").isEqualTo(2);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE)).isEqualTo(20);

        fight.beginNextTurn();
        assertThat(fight.bonus(PLAYER, Statistic.RANGE)).as("the quiver stays").isEqualTo(1);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE)).isZero();
    }

    @Test
    void theRetreatShotHurtsAndTakesTheCasterOneCellBack() {
        Fight fight = fight(Breed.CRA, 1);
        cast(fight, RETREAT, MONSTER_CELL);

        assertThat(lifeLostByTheMonster(fight)).isBetween(9, 14);
        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL - WIDTH);
    }

    private static SpellCasting.Outcome strike(Fight fight) {
        SpellLevel fists = new SpellLevel(0, 1, 0, 4, new SpellLevel.CastRange(1, 1, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(), List.of(), Set.of(), Set.of());
        return SpellCasting.closeCombat(fight, GRID, PLAYER, fists, MONSTER_CELL, new SplittableRandom(1));
    }

    @Test
    void theIopPaysOneActionPointLessForHisWeapon() {
        Fight fight = fight(Breed.IOP, 1);
        strike(fight);
        assertThat(fight.remainingActionPoints()).as("4 minus 1").isEqualTo(17);
        assertThat(lifeLostByTheMonster(fight)).isEqualTo(10);
    }

    @Test
    void theArtOfWarRaisesEveryWeaponButDoesNotAddUpWithAMastery() {
        Fight fight = fight(Breed.IOP, 2);
        cast(fight, ART_OF_WAR, PLAYER_CELL);
        fight.addBuff(PLAYER, new Buff(PLAYER, 158, new SpellEffect(165, SWORD_TYPE, 40, 0, 5, 0, "",
                AreaOfEffect.SINGLE_CELL), 5, new Buff.Effect.WeaponMastery(SWORD_TYPE, 40)));
        strike(fight);
        assertThat(lifeLostByTheMonster(fight)).isEqualTo(16);
    }

    @Test
    void theIopWeakensHisEnemy() {
        Fight fight = fight(Breed.IOP, 3);
        cast(fight, THREAT, MONSTER_CELL);
        strike(fight);
        assertThat(lifeLostByTheMonster(fight)).as("20 % more").isEqualTo(12);
    }

    @Test
    void theCleaverHitsOneCellOutOfTwoAroundTheIop() {
        assertThat(cleaved(PLAYER_CELL + WIDTH)).isBetween(16, 25);
        assertThat(cleaved(MONSTER_CELL)).as("between two rings").isZero();
        assertThat(cleaved(PLAYER_CELL + 3 * WIDTH)).isBetween(16, 25);
    }

    private int cleaved(int monsterCell) {
        Fight fight = fight(Breed.IOP, 1);
        fight.relocate(MONSTER, monsterCell);
        cast(fight, CLEAVER, PLAYER_CELL);
        assertThat(life(fight, PLAYER)).isEqualTo(LIFE);
        return lifeLostByTheMonster(fight);
    }

    @Test
    void theCoverTakesThePlaceOfAFriendAndReflectsDamage() {
        Fight fight = fight(Breed.IOP, 3);
        cast(fight, COVER, FRIEND_CELL);

        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(FRIEND_CELL);
        assertThat(fight.fighter(FRIEND).orElseThrow().cellId()).isEqualTo(PLAYER_CELL);
        assertThat(fight.buffs(PLAYER)).extracting(Buff::effect).contains(new Buff.Effect.Reflect(10));

        Fight onAnEnemy = fight(Breed.IOP, 3);
        cast(onAnEnemy, COVER, MONSTER_CELL);
        assertThat(onAnEnemy.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL);
    }

    @Test
    void theSramIsNeverTackledAndRunsFurther() {
        Fight fight = fight(Breed.SRAM, 1);
        assertThat(fight.remainingMovementPoints()).isEqualTo(4);

        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        assertThat(fight.adjacentEnemies(PLAYER, GRID)).hasSize(1);
        assertThat(fight.tacklers(PLAYER, GRID)).isEmpty();
        assertThat(fight.tacklers(MONSTER, GRID)).as("he still tackles others").hasSize(1);
    }

    @Test
    void thePickpocketHurtsAndStealsKamas() {
        Fight fight = fight(Breed.SRAM, 1);
        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        SpellCasting.Outcome.Cast cast = (SpellCasting.Outcome.Cast) cast(fight, PICKPOCKET, PLAYER_CELL + WIDTH);

        assertThat(lifeLostByTheMonster(fight)).isBetween(9, 20);
        assertThat(cast.events()).filteredOn(SpellCasting.Event.KamasStolen.class::isInstance).singleElement()
                .satisfies(event -> assertThat(((SpellCasting.Event.KamasStolen) event).amount()).isBetween(2, 100));
    }

    @Test
    void theAmbushRaisesCriticalHits() {
        Fight fight = fight(Breed.SRAM, 3);
        cast(fight, AMBUSH, PLAYER_CELL);
        assertThat(fight.fighter(PLAYER).orElseThrow().stats().criticalHits()).isEqualTo(18);
    }

    @Test
    void theNetHurtsItsVictimAndDrawsItToItsCentre() {
        assertThat(damageOfTheNet(false)).isBetween(8, 12);
        assertThat(damageOfTheNet(true)).as("50 % more").isBetween(12, 18);
    }

    /** Le monstre marche au bord du piège : il est blessé, puis attiré au centre. */
    private int damageOfTheNet(boolean stronger) {
        Fight fight = fight(Breed.SRAM, 1);
        if (stronger) {
            cast(fight, TRAPDOOR, PLAYER_CELL);
        }
        int centre = PLAYER_CELL + 2 * (WIDTH - 1);
        assertThat(cast(fight, NET, centre)).isInstanceOf(SpellCasting.Outcome.Cast.class);
        fight.relocate(MONSTER, centre + WIDTH);
        SpellCasting.TrapTriggered triggered = SpellCasting.enterCell(fight, GRID, MONSTER, new SplittableRandom(1))
                .orElseThrow();
        assertThat(triggered.mark().spell().grade()).isEqualTo(1);
        assertThat(fight.fighter(MONSTER).orElseThrow().cellId()).isEqualTo(centre);
        return lifeLostByTheMonster(fight);
    }

    private static int life(Fight fight, long fighterId) {
        return fight.fighter(fighterId).orElseThrow().life();
    }

    private static List<SpellCasting.Event> endTurn(Fight fight) {
        return SpellCasting.endTurn(fight, GRID, PLAYER, new SplittableRandom(1));
    }

    @Test
    void theAuraOfTheFecaHurtsNearbyEnemiesAtTheEndOfHisTurn() {
        Fight fight = fight(Breed.FECA, 1);
        endTurn(fight);
        assertThat(lifeLostByTheMonster(fight)).as("two cells away").isBetween(9, 12);
        assertThat(life(fight, FRIEND)).isEqualTo(LIFE);

        fight.relocate(MONSTER, MONSTER_CELL + WIDTH);
        assertThat(endTurn(fight)).as("too far").isEmpty();
    }

    @Test
    void theShieldOfFaithGivesVitalityAndEveryResistance() {
        Fight fight = fight(Breed.FECA, 2);
        cast(fight, 20341, FRIEND_CELL);
        Fighter friend = fight.fighter(FRIEND).orElseThrow();
        assertThat(friend.maxLife()).isEqualTo(LIFE + 150);
        assertThat(friend.resistances()).isEqualTo(new Resistances(7, 7, 7, 7, 7, 0, 0));
    }

    @Test
    void theFecaTakesTheBlowsMeantForHisFriends() {
        Fight fight = fight(Breed.FECA, 1);
        cast(fight, 20342, PLAYER_CELL);
        assertThat(fight.buffs(FRIEND)).extracting(Buff::effect).containsExactly(new Buff.Effect.Sacrifice());
        assertThat(fight.buffs(MONSTER)).isEmpty();
    }

    @Test
    void theDivinePunishmentDependsOnTheCityOfTheFeca() {
        Fight neutral = punishment(Alignment.NEUTRAL);
        assertThat(life(neutral, PLAYER)).isEqualTo(LIFE - 100);
        assertThat(neutral.buffs(PLAYER)).extracting(Buff::effect).hasAtLeastOneElementOfType(Buff.Effect.Armor.class);

        assertThat(life(punishment(Alignment.BONTA), PLAYER)).as("healed").isBetween(LIFE - 94, LIFE - 91);

        Fight brakmarian = punishment(Alignment.BRAKMAR);
        assertThat(life(brakmarian, PLAYER)).as("half of the life stolen").isBetween(LIFE - 97, LIFE - 95);
        assertThat(brakmarian.buffs(PLAYER)).as("only his passive").hasSize(1);
    }

    private Fight punishment(Alignment city) {
        Fight fight = fight(Breed.FECA, 3, Optional.empty(), city);
        fight.damage(PLAYER, 100);
        cast(fight, 20343, MONSTER_CELL);
        assertThat(lifeLostByTheMonster(fight)).isBetween(11, 33);
        return fight;
    }

    @Test
    void theBravadoPushesARowBack() {
        Fight fight = fight(Breed.FECA, 1);
        fight.relocate(FRIEND, MONSTER_CELL + WIDTH - 1);
        cast(fight, 20344, MONSTER_CELL);
        assertThat(lifeLostByTheMonster(fight)).isBetween(7, 12);
        assertThat(life(fight, FRIEND)).isBetween(LIFE - 12, LIFE - 7);
        assertThat(fight.fighter(FRIEND).orElseThrow().cellId()).isNotEqualTo(MONSTER_CELL + WIDTH - 1);
    }

    @Test
    void theRageOfTheEnutrofGrowsWithEachBlowAtContactUntilTheEndOfHisTurn() {
        Fight fight = fight(Breed.ENUTROF, 1);
        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(fight, 20331, PLAYER_CELL + WIDTH);
        assertThat(lifeLostByTheMonster(fight)).isBetween(7, 14);
        assertThat(life(fight, PLAYER)).as("3 % of his life").isEqualTo(LIFE - 30);
        assertThat(fight.fighter(PLAYER).orElseThrow().stats().damage()).isEqualTo(7);
        cast(fight, 20333, PLAYER_CELL);
        assertThat(fight.fighter(PLAYER).orElseThrow().stats().damage()).isEqualTo(14);

        fight.beginNextTurn();
        assertThat(fight.fighter(PLAYER).orElseThrow().stats().damage()).isZero();
    }

    @Test
    void theRageDoesNotGrowFromAfar() {
        Fight fight = fight(Breed.ENUTROF, 1);
        fight.relocate(MONSTER, PLAYER_CELL + 3 * WIDTH);
        cast(fight, 20332, PLAYER_CELL + WIDTH);
        assertThat(lifeLostByTheMonster(fight)).isBetween(3, 8);
        assertThat(fight.fighter(PLAYER).orElseThrow().stats().damage()).isZero();
    }

    @Test
    void theWhirlwindHoldsEveryoneInPlace() {
        Fight fight = fight(Breed.ENUTROF, 1);
        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(fight, 20333, PLAYER_CELL);
        assertThat(lifeLostByTheMonster(fight)).isBetween(7, 14);
        assertThat(fight.fighter(MONSTER).orElseThrow().movementPoints()).isZero();
        assertThat(fight.remainingMovementPoints()).isZero();
        assertThat(fight.states(MONSTER)).contains(7);
        assertThat(fight.states(PLAYER)).contains(7);
    }

    @Test
    void theChargeStopsInFrontOfItsVictim() {
        Fight fight = fight(Breed.ENUTROF, 1);
        fight.relocate(MONSTER, PLAYER_CELL + 3 * WIDTH);
        assertThat(cast(fight, 20332, PLAYER_CELL + 3 * WIDTH)).as("the cell must be free")
                .isInstanceOf(SpellCasting.Outcome.Refused.class);
        cast(fight, 20332, PLAYER_CELL + 2 * WIDTH);
        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL + 2 * WIDTH);
        assertThat(lifeLostByTheMonster(fight)).isBetween(3, 8);
    }

    @Test
    void theIntimidationCannotBeDodged() {
        Fight fight = fight(Breed.ENUTROF, 1);
        cast(fight, 20334, MONSTER_CELL);
        assertThat(fight.fighter(MONSTER).orElseThrow().movementPoints()).isEqualTo(2);
    }

    @Test
    void theOsamodasSingsOneBonusToHisFriendsEachTurn() {
        Fight fight = fight(Breed.OSAMODAS, 1);
        SpellCasting.startTurn(fight, GRID, PLAYER, new SplittableRandom(1));
        assertThat(fight.buffs(FRIEND)).hasSize(1);
        assertThat(fight.buffs(PLAYER)).as("his passive and the bonus").hasSize(2);
        assertThat(fight.buffs(MONSTER)).isEmpty();
    }

    @Test
    void theGiggleWeakensTheEnemyAtItsCentreForGood() {
        Fight fight = fight(Breed.OSAMODAS, 1);
        cast(fight, 20361, MONSTER_CELL);
        assertThat(lifeLostByTheMonster(fight)).isBetween(13, 18);
        assertThat(List.of(Statistic.EARTH_REDUCTION, Statistic.WATER_REDUCTION, Statistic.AIR_REDUCTION,
                Statistic.FIRE_REDUCTION)).allSatisfy(reduction ->
                assertThat(fight.bonus(MONSTER, reduction)).isBetween(-3, -1));
        assertThat(fight.buffs(MONSTER)).allMatch(buff -> buff.remainingTurns() == Buff.FOREVER);
    }

    @Test
    void djetunsouHealsForSeveralTurnsAndGivesAMovementPoint() {
        Fight fight = fight(Breed.OSAMODAS, 1);
        fight.damage(FRIEND, 100);
        cast(fight, 20362, FRIEND_CELL);
        assertThat(fight.fighter(FRIEND).orElseThrow().movementPoints()).isEqualTo(4);
        SpellCasting.startTurn(fight, GRID, FRIEND, new SplittableRandom(1));
        assertThat(life(fight, FRIEND)).isBetween(LIFE - 98, LIFE - 93);
    }

    @Test
    void theIrresistibleDrawsEveryoneToItsCentre() {
        Fight fight = fight(Breed.OSAMODAS, 1);
        cast(fight, 20363, PLAYER_CELL);
        assertThat(fight.fighter(MONSTER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL + WIDTH);
        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL);
    }

    @Test
    void miouteTakesEveryEffectAway() {
        Fight fight = fight(Breed.OSAMODAS, 1);
        cast(fight, 20361, MONSTER_CELL);
        cast(fight, 20364, MONSTER_CELL);
        assertThat(fight.buffs(MONSTER)).isEmpty();
    }

    @Test
    void theFistsOfThePandawaAreMuchStronger() {
        Fight fight = fight(Breed.PANDAWA, 1, Optional.empty());
        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        SpellLevel fists = new SpellLevel(0, 1, 0, 4, new SpellLevel.CastRange(1, 1, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(new SpellEffect(100, 3, 3, 0, 0, 0, "",
                        AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(), Set.of());
        SpellCasting.closeCombat(fight, GRID, PLAYER, fists, PLAYER_CELL + WIDTH, new SplittableRandom(1));
        assertThat(lifeLostByTheMonster(fight)).as("3, at 750 %").isEqualTo(22);
    }

    @Test
    void piccoloTradesAMovementPointForDamage() {
        Fight fight = fight(Breed.PANDAWA, 3);
        cast(fight, 20371, PLAYER_CELL);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE_PERCENT)).isEqualTo(140);
        assertThat(fight.remainingMovementPoints()).isEqualTo(2);
    }

    @Test
    void boaKaiLandsAndHurtsAround() {
        Fight fight = fight(Breed.PANDAWA, 1);
        cast(fight, 20372, PLAYER_CELL + WIDTH);
        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL + WIDTH);
        assertThat(lifeLostByTheMonster(fight)).isBetween(7, 12);
        assertThat(life(fight, PLAYER)).isEqualTo(LIFE);
    }

    @Test
    void hamekamehaIsChargedOnOneselfThenReleasedInALine() {
        Fight released = fight(Breed.PANDAWA, 1);
        cast(released, 20373, PLAYER_CELL + WIDTH);
        assertThat(lifeLostByTheMonster(released)).isBetween(20, 30);

        Fight charged = fight(Breed.PANDAWA, 1);
        cast(charged, 20373, PLAYER_CELL);
        assertThat(lifeLostByTheMonster(charged)).as("only loading").isZero();
        assertThat(charged.buffs(PLAYER)).extracting(Buff::effect).contains(new Buff.Effect.SpellCharge(100));
        cast(charged, 20374, MONSTER_CELL);
        nextRound(charged);
        nextRound(charged);
        assertThat(cast(charged, 20373, PLAYER_CELL + WIDTH)).isInstanceOf(SpellCasting.Outcome.Cast.class);
        assertThat(lifeLostByTheMonster(charged)).isEqualTo(2 * lifeLostByTheMonster(released));
    }

    @Test
    void theFistsOfTchiHoldTheirVictim() {
        Fight fight = fight(Breed.PANDAWA, 1);
        fight.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(fight, 20374, PLAYER_CELL + WIDTH);
        assertThat(fight.fighter(MONSTER).orElseThrow().movementPoints()).isZero();
    }

    /** Le tour de table suivant, de nouveau au joueur. */
    private static List<SpellCasting.Event> nextRound(Fight fight) {
        do {
            fight.beginNextTurn();
        } while (!fight.isTurnOf(PLAYER));
        return SpellCasting.startTurn(fight, GRID, PLAYER, new SplittableRandom(1));
    }

    @Test
    void theFaithOfTheEniripsaDependsOnHisCity() {
        Fight neutral = fight(Breed.ENIRIPSA, 2);
        assertThat(neutral.fighter(PLAYER).orElseThrow().resistances()).isEqualTo(new Resistances(7, 7, 7, 7, 7, 0, 0));

        Fight bontarian = fight(Breed.ENIRIPSA, 2, Optional.empty(), Alignment.BONTA);
        assertThat(bontarian.fighter(PLAYER).orElseThrow().resistances()).isEqualTo(Resistances.NONE);
        cast(bontarian, 20324, FRIEND_CELL);
        assertThat(bontarian.bonus(FRIEND, Statistic.DAMAGE)).as("nothing to heal").isZero();
        bontarian.damage(FRIEND, 100);
        cast(bontarian, 20324, FRIEND_CELL);
        assertThat(life(bontarian, FRIEND)).isBetween(LIFE - 90, LIFE - 83);
        assertThat(bontarian.bonus(FRIEND, Statistic.DAMAGE)).isEqualTo(15);
        assertThat(bontarian.bonus(PLAYER, Statistic.DAMAGE)).isZero();

        Fight brakmarian = fight(Breed.ENIRIPSA, 2, Optional.empty(), Alignment.BRAKMAR);
        brakmarian.damage(FRIEND, 100);
        cast(brakmarian, 20324, FRIEND_CELL);
        assertThat(brakmarian.bonus(PLAYER, Statistic.DAMAGE)).isEqualTo(15);
        assertThat(brakmarian.bonus(FRIEND, Statistic.DAMAGE)).isZero();
    }

    @Test
    void theFlowerBlossomsAtTheEndOfTheTurn() {
        Fight fight = fight(Breed.ENIRIPSA, 1);
        fight.damage(FRIEND, 100);
        fight.relocate(FRIEND, PLAYER_CELL + 2 * WIDTH - 1);
        assertThat(cast(fight, 20321, MONSTER_CELL)).as("it needs a free cell")
                .isInstanceOf(SpellCasting.Outcome.Refused.class);
        cast(fight, 20321, PLAYER_CELL + WIDTH);
        assertThat(lifeLostByTheMonster(fight)).isZero();
        assertThat(fight.marks()).hasSize(1);

        endTurn(fight);
        assertThat(lifeLostByTheMonster(fight)).isEqualTo(20);
        assertThat(life(fight, FRIEND)).isEqualTo(LIFE - 80);
        assertThat(fight.bonus(FRIEND, Statistic.DAMAGE_PERCENT)).isEqualTo(5);
        fight.beginNextTurn();
        assertThat(fight.takeExpiredMarks()).as("the flower goes away").hasSize(1);
        assertThat(fight.marks()).isEmpty();
    }

    @Test
    void theDivineInterventionStopsOneBlowOnly() {
        Fight fight = fight(Breed.ENIRIPSA, 1);
        cast(fight, 20322, PLAYER_CELL);
        assertThat(fight.buffs(PLAYER)).extracting(Buff::effect).contains(new Buff.Effect.Shelter());
    }

    @Test
    void theInjunctionBringsItsTargetCloser() {
        Fight fight = fight(Breed.ENIRIPSA, 1);
        fight.relocate(MONSTER, PLAYER_CELL + 4 * WIDTH);
        cast(fight, 20323, PLAYER_CELL + 4 * WIDTH);
        assertThat(fight.fighter(MONSTER).orElseThrow().cellId()).isEqualTo(MONSTER_CELL);
    }

    @Test
    void theJudgementHurtsAnEnemy() {
        Fight fight = fight(Breed.ENIRIPSA, 1);
        cast(fight, 20324, MONSTER_CELL);
        assertThat(lifeLostByTheMonster(fight)).isBetween(8, 13);
    }

    @Test
    void thePendulumGivesDamageOnEvenRoundsAndStealsActionPointsOnOddOnes() {
        Fight fight = fight(Breed.XELOR, 1);
        SpellCasting.startTurn(fight, GRID, PLAYER, new SplittableRandom(1));
        assertThat(finalDamage(fight)).as("round 1").isEmpty();
        cast(fight, 20411, MONSTER_CELL);
        int hit = lifeLostByTheMonster(fight);
        assertThat(hit).isBetween(9, 14);
        assertThat(fight.fighter(MONSTER).orElseThrow().movementPoints()).isBetween(1, 2);

        nextRound(fight);
        assertThat(finalDamage(fight)).as("round 2").containsExactly(new Buff.Effect.FinalDamage(20));
        nextRound(fight);
        assertThat(finalDamage(fight)).as("round 3").isEmpty();
        nextRound(fight);
        int before = fight.remainingActionPoints();
        cast(fight, 20411, MONSTER_CELL);
        assertThat(lifeLostByTheMonster(fight) - hit).as("(9 to 14 + 5 to 7) x 1.2").isBetween(16, 26);
        assertThat(fight.remainingActionPoints()).isEqualTo(before - 4);
    }

    @Test
    void theXelorStealsUpToTwoActionPointsOnOddRounds() {
        List<Integer> stolen = IntStream.rangeClosed(1, 30).mapToObj(seed -> {
            Fight fight = fight(Breed.XELOR, 1);
            int before = fight.remainingActionPoints();
            SpellCasting.cast(fight, GRID, PLAYER, 20413, MONSTER_CELL, new SplittableRandom(seed));
            return fight.remainingActionPoints() - before + 4;
        }).distinct().sorted().toList();
        assertThat(stolen).as("his victim may dodge").containsExactly(0, 1, 2);
    }

    private static List<Buff.Effect> finalDamage(Fight fight) {
        return fight.buffs(PLAYER).stream().map(Buff::effect).filter(Buff.Effect.FinalDamage.class::isInstance)
                .toList();
    }

    @Test
    void theChronosphereHastensFriends() {
        Fight fight = fight(Breed.XELOR, 1);
        cast(fight, 20411, FRIEND_CELL);
        assertThat(fight.fighter(FRIEND).orElseThrow().movementPoints()).isBetween(4, 5);
        assertThat(life(fight, FRIEND)).isEqualTo(LIFE);
    }

    @Test
    void theLeapInTimeEndsWhereItStarted() {
        Fight fight = fight(Breed.XELOR, 1);
        cast(fight, 20412, PLAYER_CELL + 3 * (WIDTH - 1));
        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL + 3 * (WIDTH - 1));
        assertThat(endTurn(fight)).containsExactly(new SpellCasting.Event.Teleported(PLAYER, PLAYER_CELL));
    }

    @Test
    void theGearsHitAroundTheirTarget() {
        Fight fight = fight(Breed.XELOR, 1);
        fight.relocate(FRIEND, MONSTER_CELL + WIDTH - 1);
        cast(fight, 20413, MONSTER_CELL + WIDTH - 1);
        assertThat(lifeLostByTheMonster(fight)).isBetween(12, 16);
        assertThat(life(fight, FRIEND)).as("at the centre").isBetween(LIFE - 16, LIFE - 12);
    }

    @Test
    void theUchronySwapsThoseWhoFaceEachOther() {
        Fight fight = fight(Breed.XELOR, 1);
        cast(fight, 20414, PLAYER_CELL + WIDTH);
        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(MONSTER_CELL);
        assertThat(fight.fighter(MONSTER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL);
    }

    private static List<Fighter> summonsOf(Fight fight) {
        return fight.fighters().stream().filter(fighter -> fight.isSummon(fighter.id()) && fighter.alive()).toList();
    }

    private static List<Integer> hand(Fight fight) {
        return fight.buffs(PLAYER).stream().map(Buff::effect).filter(Buff.Effect.Card.class::isInstance)
                .map(card -> ((Buff.Effect.Card) card).suit()).toList();
    }

    /** Donne ces cartes à l'Ecaflip, comme s'il les avait tirées. */
    private static void deal(Fight fight, int... suits) {
        for (int suit : suits) {
            fight.addBuff(PLAYER, new Buff(PLAYER, 20310, new SpellEffect(3030 + suit, 0, 0, 0, -1, 0, "",
                    AreaOfEffect.SINGLE_CELL), Buff.FOREVER, new Buff.Effect.Card(suit)));
        }
    }

    @Test
    void theEcaflipDrawsACardWithEachSpellUntilHisHandIsFull() {
        Fight fight = fight(Breed.ECAFLIP, 1);
        cast(fight, 20313, MONSTER_CELL);
        assertThat(lifeLostByTheMonster(fight)).isBetween(10, 16);
        assertThat(hand(fight)).hasSize(1);
        cast(fight, 20313, MONSTER_CELL);
        cast(fight, 20314, MONSTER_CELL);
        cast(fight, 20314, MONSTER_CELL);
        assertThat(hand(fight)).hasSize(4);
        cast(fight, 20312, FRIEND_CELL);
        assertThat(hand(fight)).as("no fifth card").hasSize(4);
    }

    @Test
    void eachHandHasItsOwnBonusAndIsThenEmpty() {
        assertThat(played(3, 1, 1).bonus(PLAYER, Statistic.RANGE)).isEqualTo(1);
        assertThat(played(1, 1, 2, 2).bonus(PLAYER, Statistic.CRITICAL_HITS)).isEqualTo(10);
        assertThat(played(1, 1, 2, 2).bonus(PLAYER, Statistic.RANGE)).as("only the best hand counts").isZero();
        assertThat(played(4, 4, 4, 1).bonus(PLAYER, Statistic.DAMAGE)).isEqualTo(15);
        assertThat(played(2, 2, 2, 2).buffs(PLAYER)).extracting(Buff::effect)
                .contains(new Buff.Effect.FinalDamage(20));
        assertThat(played(1, 2, 3).buffs(PLAYER)).as("his passive and the action point given back")
                .hasSize(2);
    }

    private Fight played(int... suits) {
        Fight fight = fight(Breed.ECAFLIP, 1);
        deal(fight, suits);
        cast(fight, 20311, PLAYER_CELL);
        assertThat(hand(fight)).isEmpty();
        return fight;
    }

    @Test
    void theTrumpCardRaisesEveryDamage() {
        Fight fight = fight(Breed.ECAFLIP, 3);
        cast(fight, 20312, PLAYER_CELL);
        assertThat(fight.buffs(PLAYER)).extracting(Buff::effect).contains(new Buff.Effect.FinalDamage(25));
    }

    @Test
    void theTotemPoisonsNearbyEnemiesAndHelpsFriends() {
        Fight fight = fight(Breed.SADIDA, 1);
        cast(fight, 20391, PLAYER_CELL + WIDTH);
        Fighter totem = summonsOf(fight).getFirst();
        assertThat(totem.combatant().gfxId()).isBetween(1145, 1148);
        assertThat(fight.playsTurns(totem.id())).isFalse();

        SpellCasting.startTurn(fight, GRID, totem.id(), new SplittableRandom(1));
        assertThat(fight.buffs(MONSTER)).singleElement()
                .satisfies(buff -> assertThat(buff.effect()).isInstanceOf(Buff.Effect.Poison.class));
        assertThat(fight.buffs(FRIEND)).singleElement()
                .satisfies(buff -> assertThat(buff.effect()).isInstanceOf(Buff.Effect.Modifier.class));
        SpellCasting.startTurn(fight, GRID, MONSTER, new SplittableRandom(1));
        assertThat(lifeLostByTheMonster(fight)).isBetween(4, 6);
    }

    @Test
    void theMaelstromGrowsWithTotems() {
        Fight alone = fight(Breed.SADIDA, 1);
        cast(alone, 20392, PLAYER_CELL);
        alone.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(alone, 20393, PLAYER_CELL + WIDTH);

        Fight withTotem = fight(Breed.SADIDA, 1);
        cast(withTotem, 20392, PLAYER_CELL);
        cast(withTotem, 20391, PLAYER_CELL + 2 * (WIDTH - 1) + WIDTH);
        assertThat(summonsOf(withTotem)).hasSize(1);
        withTotem.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(withTotem, 20393, PLAYER_CELL + WIDTH);
        assertThat(lifeLostByTheMonster(alone)).isBetween(36, 55);
        assertThat(lifeLostByTheMonster(withTotem)).isEqualTo(lifeLostByTheMonster(alone) + 6);
    }

    @Test
    void theSadidaBitesOnlyAsAMeulou() {
        Fight fight = fight(Breed.SADIDA, 1);
        fight.relocate(MONSTER, PLAYER_CELL + 3 * WIDTH);
        assertThat(cast(fight, 20394, PLAYER_CELL + 2 * WIDTH)).isInstanceOf(SpellCasting.Outcome.Refused.class);

        cast(fight, 20392, PLAYER_CELL);
        assertThat(fight.states(PLAYER)).contains(90);
        assertThat(fight.fighter(PLAYER).orElseThrow().resistances())
                .isEqualTo(new Resistances(-15, -15, -15, -15, -15, 0, 0));
        cast(fight, 20394, PLAYER_CELL + 2 * WIDTH);
        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL + 2 * WIDTH);
        assertThat(lifeLostByTheMonster(fight)).isBetween(37, 41);

        for (int round = 0; round < 4; round++) {
            nextRound(fight);
        }
        assertThat(fight.states(PLAYER)).as("himself again").doesNotContain(90);
        assertThat(fight.fighter(PLAYER).orElseThrow().resistances().earth()).as("still weakened").isEqualTo(-15);
    }

    @Test
    void theSacrierHitsHarderAsHeSuffers() {
        Fight unhurt = fight(Breed.SACRIER, 1);
        unhurt.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(unhurt, 20381, PLAYER_CELL);
        assertThat(lifeLostByTheMonster(unhurt)).isBetween(5, 10);

        Fight dying = fight(Breed.SACRIER, 1);
        dying.damage(PLAYER, 900);
        dying.relocate(MONSTER, PLAYER_CELL + WIDTH);
        cast(dying, 20381, PLAYER_CELL);
        assertThat(lifeLostByTheMonster(dying)).as("11 to 16, 15 % more").isBetween(12, 18);
    }

    @Test
    void thePunctureStealsLifeOrGivesIt() {
        Fight fight = fight(Breed.SACRIER, 1);
        fight.damage(PLAYER, 100);
        cast(fight, 20382, MONSTER_CELL);
        assertThat(life(fight, PLAYER)).isEqualTo(LIFE - 100 + lifeLostByTheMonster(fight) / 2);

        Fight giving = fight(Breed.SACRIER, 1);
        giving.damage(FRIEND, 500);
        cast(giving, 20382, FRIEND_CELL);
        assertThat(life(giving, FRIEND)).isEqualTo(LIFE - 300);
        assertThat(life(giving, PLAYER)).isEqualTo(LIFE - 200);
    }

    @Test
    void theVampiricTouchStealsTheFourCharacteristics() {
        Fight fight = fight(Breed.SACRIER, 1);
        fight.damage(PLAYER, 300);
        cast(fight, 20384, MONSTER_CELL);
        FighterStats thief = fight.fighter(PLAYER).orElseThrow().stats();
        assertThat(List.of(thief.strength(), thief.intelligence(), thief.chance(), thief.agility())).containsOnly(9);
        assertThat(fight.fighter(MONSTER).orElseThrow().stats().strength()).isEqualTo(-9);
        assertThat(lifeLostByTheMonster(fight)).isBetween(9, 16);
    }

    @Test
    void theForbiddenPactCallsADemonThatDependsOnSuffering() {
        assertThat(demonAt(0).combatant()).isEqualTo(demonAt(200).combatant());
        assertThat(List.of(name(demonAt(0)), name(demonAt(300)), name(demonAt(600)), name(demonAt(900))))
                .containsExactly("Démon mineur", "Démon", "Démon majeur", "Démon colossal");
    }

    private static String name(Fighter demon) {
        return ((Combatant.Monster) demon.combatant()).monster().name();
    }

    private Fighter demonAt(int lifeLost) {
        return summonsOf(withDemon(lifeLost)).getFirst();
    }

    private Fight withDemon(int lifeLost) {
        Fight fight = fight(Breed.SACRIER, 1);
        if (lifeLost > 0) {
            fight.damage(PLAYER, lifeLost);
        }
        cast(fight, 20383, PLAYER_CELL + WIDTH);
        return fight;
    }

    @Test
    void aDemonDiesAtItsThirdTurn() {
        Fight fight = withDemon(300);
        long demon = summonsOf(fight).getFirst().id();
        for (int turn = 0; turn < 3; turn++) {
            assertThat(fight.fighter(demon).orElseThrow().alive()).isTrue();
            SpellCasting.startTurn(fight, GRID, demon, new SplittableRandom(1));
        }
        assertThat(fight.fighter(demon).orElseThrow().alive()).isFalse();
    }

    @Test
    void demonsFightByThemselves() {
        for (int lifeLost : List.of(0, 300, 600, 900)) {
            Fight fight = withDemon(lifeLost);
            long demon = summonsOf(fight).getFirst().id();
            fight.beginNextTurn();
            assertThat(fight.isTurnOf(demon)).isTrue();
            new MonsterAi().play(fight, GRID, demon, new SplittableRandom(1));
            assertThat(lifeLostByTheMonster(fight)).as("demon called after losing " + lifeLost).isPositive();
        }
    }

    @Test
    void theClientKnowsTheSummons() {
        assertThat(SeasonSummons.read().texts().lines()).hasSize(18)
                .contains("M[20421] = {g1: {r: [0, 0, 0, 0, 0, 0, 0], l: 1}, g2: {r: [0, 0, 0, 0, 0, 0, 0], l: 50}, "
                        + "g3: {r: [0, 0, 0, 0, 0, 0, 0], l: 100}, k: false, a: -1, b: 0, g: 1145, "
                        + "n: \"Totem de feu\"};");
    }
}
