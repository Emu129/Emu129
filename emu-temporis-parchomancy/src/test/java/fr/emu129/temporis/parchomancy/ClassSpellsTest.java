package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.Function;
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
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.Spell;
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

    private final ClassSpells classSpells = ClassSpells.read();

    /** Un combat au tour d'un personnage de cette classe, dont tous les sorts sont à ce rang. */
    private Fight fight(Breed breed, int rank) {
        Map<Integer, SpellLevel> known = classSpells.byBreed().get(breed).stream().filter(spell -> !spell.passive())
                .map(spell -> spell.level(rank).orElseThrow())
                .collect(Collectors.toMap(SpellLevel::spellId, Function.identity()));
        PlayerCharacter character = new PlayerCharacter(new CharacterId(PLAYER), new AccountId(1),
                new CharacterName("Saison"), breed, Gender.MALE, new Level(100), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL));
        Fighter player = new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE),
                100, PLAYER_CELL, LIFE, LIFE, 20, 3, 100, Resistances.NONE, FighterStats.NONE, known, false, false);
        Fighter monster = new Fighter(MONSTER, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, MONSTER_CELL,
                LIFE, LIFE, 4, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, MONSTER_CELL, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(LARVA, 2))), new FightPlaces(List.of(PLAYER_CELL),
                List.of(MONSTER_CELL)), List.of(player, monster));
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
        assertThat(classSpells.byBreed()).containsOnlyKeys(Breed.CRA).allSatisfy((breed, spells) -> {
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
        assertThat(classSpells.texts().lines()).hasSize(5)
                .allSatisfy(line -> assertThat(line).matches("S\\[203\\d\\d] = \\{l1: .+, l2: .+, l3: .+, "
                        + "d: \".{20,}\", n: \".{4,}\"};"));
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
        Fight onTheRing = fight(Breed.CRA, 1);
        cast(onTheRing, CORDON, MONSTER_CELL - WIDTH);
        assertThat(lifeLostByTheMonster(onTheRing)).as("one cell from the centre").isZero();

        Fight aimedBeyond = fight(Breed.CRA, 3);
        cast(aimedBeyond, CORDON, MONSTER_CELL + WIDTH + WIDTH - 1);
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
        assertThat(fight.bonus(PLAYER, Statistic.RANGE)).as("with the quiver").isEqualTo(3);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE_PERCENT)).isEqualTo(30);

        fight.beginNextTurn();
        assertThat(fight.bonus(PLAYER, Statistic.RANGE)).as("the quiver stays").isEqualTo(1);
        assertThat(fight.bonus(PLAYER, Statistic.DAMAGE_PERCENT)).isZero();
    }

    @Test
    void theRetreatShotHurtsAndTakesTheCasterOneCellBack() {
        Fight fight = fight(Breed.CRA, 1);
        cast(fight, RETREAT, MONSTER_CELL);

        assertThat(lifeLostByTheMonster(fight)).isBetween(7, 12);
        assertThat(fight.fighter(PLAYER).orElseThrow().cellId()).isEqualTo(PLAYER_CELL - WIDTH);
    }
}
