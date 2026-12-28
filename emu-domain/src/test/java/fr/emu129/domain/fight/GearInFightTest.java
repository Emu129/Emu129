package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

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
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.SpellModifierEffect;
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

/** EMU129-4 : ce que l'équipement apporte en combat. */
class GearInFightTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2)));
    private static final FightPlaces PLACES = new FightPlaces(List.of(200), List.of(260));
    private static final int ATTACKER_CELL = 200;
    private static final int TARGET_CELL = ATTACKER_CELL + 2 * WIDTH;
    private static final long ATTACKER = 7;
    private static final long TARGET = 8;
    private static final Gear.Elemental NO_ELEMENT = Gear.Elemental.NONE;

    private final Map<Integer, SpellLevel> spells = new HashMap<>();

    private static SpellLevel level(int spellId, SpellEffect... effects) {
        return new SpellLevel(spellId, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(effects), List.of(), Set.of(), Set.of());
    }

    private static SpellEffect damage(int element, int value) {
        return new SpellEffect(element, value, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL);
    }

    private static Fighter player(long id, int cell, FightTeam team, Gear gear, Map<Integer, SpellLevel> spells) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(id), new AccountId(1),
                new CharacterName("Joueur" + id), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, cell));
        return new Fighter(id, team, new Combatant.Player(character, Accessories.NONE, Optional.empty(),
                Optional.empty(), gear), 1, cell, 100, 100, 6, 3, 100 - (int) id, Resistances.NONE,
                FighterStats.NONE, spells, false, false);
    }

    private Fight fight(FightType type, Gear attackerGear, Gear targetGear) {
        Fighter attacker = player(ATTACKER, ATTACKER_CELL, FightTeam.CHALLENGERS, attackerGear, spells);
        Fighter target = player(TARGET, TARGET_CELL, FightTeam.DEFENDERS, targetGear, Map.of());
        Fight fight = new Fight(1, 1, type, Optional.of(GROUP), PLACES, List.of(attacker, target));
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    private static SpellCasting.Outcome.Cast cast(Fight fight, int spellId, int cell) {
        return (SpellCasting.Outcome.Cast) SpellCasting.cast(fight, GRID, ATTACKER, spellId, cell,
                new SplittableRandom(1));
    }

    private static Gear reductions(int physical, int magic) {
        return new Gear(0, physical, magic, 0, 0, 0, 0, 0, NO_ELEMENT, NO_ELEMENT);
    }

    private int lifeAfter(Fight fight, int spellId) {
        cast(fight, spellId, TARGET_CELL);
        return fight.fighter(TARGET).orElseThrow().life();
    }

    @Test
    void physicalAndMagicReductionsOfTheGearSoftenHits() {
        spells.put(1, level(1, damage(97, 20)));
        spells.put(2, level(2, damage(99, 20)));

        assertThat(lifeAfter(fight(FightType.PVM, Gear.NONE, reductions(5, 0)), 1)).isEqualTo(85);
        assertThat(lifeAfter(fight(FightType.PVM, Gear.NONE, reductions(5, 0)), 2)).isEqualTo(80);
        assertThat(lifeAfter(fight(FightType.PVM, Gear.NONE, reductions(0, 7)), 2)).isEqualTo(87);
    }

    @Test
    void finalDamageRaisesEveryHit() {
        spells.put(1, level(1, damage(97, 20)));
        Gear ochre = new Gear(0, 0, 0, 0, 0, 0, 0, 0, 10, NO_ELEMENT, NO_ELEMENT);

        assertThat(lifeAfter(fight(FightType.PVM, ochre, Gear.NONE), 1)).isEqualTo(78);
        assertThat(lifeAfter(fight(FightType.PVM, ochre, reductions(5, 0)), 1)).isEqualTo(83);
    }

    @Test
    void damageReflectionOfTheGearHurtsTheAttacker() {
        spells.put(1, level(1, damage(97, 20)));
        Fight fight = fight(FightType.PVM, Gear.NONE, new Gear(0, 0, 0, 0, 0, 4, 0, 0, NO_ELEMENT, NO_ELEMENT));

        cast(fight, 1, TARGET_CELL);

        assertThat(fight.fighter(ATTACKER).orElseThrow().life()).isEqualTo(96);
    }

    @Test
    void pvpResistancesOnlyCountBetweenPlayers() {
        spells.put(1, level(1, damage(98, 40)));
        Gear pvp = new Gear(0, 0, 0, 0, 0, 0, 0, 0, new Gear.Elemental(0, 0, 0, 0, 50),
                new Gear.Elemental(0, 0, 0, 0, 5));

        assertThat(lifeAfter(fight(FightType.CHALLENGE, Gear.NONE, pvp), 1)).isEqualTo(85);
        assertThat(lifeAfter(fight(FightType.PVM, Gear.NONE, pvp), 1)).isEqualTo(60);
    }

    @Test
    void summonsAndCriticalFailuresOfTheGearAreCounted() {
        Fight fight = fight(FightType.PVM, new Gear(0, 0, 0, 3, 2, 0, 0, 0, NO_ELEMENT, NO_ELEMENT), Gear.NONE);

        assertThat(fight.bonus(ATTACKER, Statistic.SUMMONS)).isEqualTo(2);
        assertThat(fight.bonus(ATTACKER, Statistic.CRITICAL_FAILURES)).isEqualTo(3);
        assertThat(fight.bonus(TARGET, Statistic.SUMMONS)).isZero();
    }

    @Test
    void trapDamageOfTheGearBoostsTraps() {
        SpellLevel trapSpell = level(50, damage(97, 10));
        spells.put(1, level(1, new SpellEffect(400, 50, 1, 2, 0, 0, "", AreaOfEffect.SINGLE_CELL)));
        Fight fight = fight(FightType.PVM, new Gear(0, 0, 0, 0, 0, 0, 5, 100, NO_ELEMENT, NO_ELEMENT), Gear.NONE);
        fight.useCatalog(new CombatCatalog() {
            @Override
            public Optional<SpellLevel> spellLevel(int spellId, int grade) {
                return spellId == 50 ? Optional.of(trapSpell) : Optional.empty();
            }

            @Override
            public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
                return Optional.empty();
            }
        });
        cast(fight, 1, TARGET_CELL - WIDTH);
        fight.relocate(TARGET, TARGET_CELL - WIDTH);

        SpellCasting.enterCell(fight, GRID, TARGET, new SplittableRandom(1));

        // 10 × (100 % + 100 %) + 5 = 25
        assertThat(fight.fighter(TARGET).orElseThrow().life()).isEqualTo(75);
    }

    @Test
    void classItemsModifyTheirSpell() {
        SpellLevel base = new SpellLevel(141, 6, 1, 4, new SpellLevel.CastRange(1, 4, false, true, true, false), 40,
                100, false, new SpellLevel.CastLimits(2, 1, 3), List.of(damage(97, 10)), List.of(damage(97, 15)),
                Set.of(), Set.of());

        SpellLevel boosted = GearSpellModifiers.apply(base, List.of(SpellModifierEffect.of(281, 141, 2),
                SpellModifierEffect.of(282, 141, 0), SpellModifierEffect.of(283, 141, 10),
                SpellModifierEffect.of(285, 141, 1), SpellModifierEffect.of(286, 141, 1),
                SpellModifierEffect.of(287, 141, 25), SpellModifierEffect.of(288, 141, 0),
                SpellModifierEffect.of(289, 141, 0), SpellModifierEffect.of(290, 141, 1),
                SpellModifierEffect.of(281, 999, 5)));

        assertThat(boosted.range()).isEqualTo(new SpellLevel.CastRange(1, 6, true, false, false, false));
        assertThat(boosted.actionPoints()).isEqualTo(3);
        assertThat(boosted.criticalHitRate()).isEqualTo(15);
        assertThat(boosted.limits()).isEqualTo(new SpellLevel.CastLimits(3, 1, 2));
        assertThat(boosted.effects().getFirst().min()).isEqualTo(20);
        assertThat(boosted.criticalEffects().getFirst().min()).isEqualTo(25);
        assertThat(GearSpellModifiers.apply(base, List.of(SpellModifierEffect.of(292, 141, 1))).limits().cooldown())
                .isEqualTo(1);
    }
}
