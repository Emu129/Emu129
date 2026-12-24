package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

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
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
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
import fr.emu129.domain.world.Orientation;

class WeaponAttackTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2)));
    private static final FightPlaces PLACES = new FightPlaces(List.of(200), List.of(260));
    private static final int PLAYER_CELL = 200;
    private static final int NEXT_CELL = PLAYER_CELL + WIDTH;

    /** Épée : 4 PA, au contact, 20 dégâts neutres fixes, +5 sur un coup critique, jamais de critique. */
    private static final WeaponStats SWORD_STATS = new WeaponStats(4, 1, 1, 0, 0, 5, false, false);
    /** Coup de poing : 4 PA, au contact, 3 dégâts neutres. */
    private static final SpellLevel BARE_HANDS = new SpellLevel(Weapon.SPELL_ID, 1, 0, 4,
            new SpellLevel.CastRange(1, 1, false, false, true, false), 0, 0, true, SpellLevel.CastLimits.NONE,
            List.of(new SpellEffect(100, 3, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
            Set.of());

    private static Weapon sword(WeaponStats stats) {
        return new Weapon(40, Weapon.SWORD, stats, List.of(ItemEffect.fixed(100, 20), ItemEffect.fixed(118, 30)));
    }

    private static Fighter player(Breed breed, Optional<Weapon> weapon) {
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1),
                new CharacterName("Combattant"), breed, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL));
        return new Fighter(7, FightTeam.CHALLENGERS,
                new Combatant.Player(character, Accessories.NONE, Optional.empty(), weapon), 1, PLAYER_CELL, 40,
                55, 6, 3, 100, Resistances.NONE, FighterStats.NONE, Map.of(), false, false);
    }

    private static Fighter monster(long id, int cell) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, cell, 100, 100, 4, 2, 0,
                Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private static Fight started(Fighter... fighters) {
        Fight fight = new Fight(1, 1, GROUP, PLACES, List.of(fighters));
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    private static SpellCasting.Outcome attack(Fight fight, int cell) {
        return SpellCasting.closeCombat(fight, GRID, 7, BARE_HANDS, cell, new SplittableRandom(1));
    }

    @Test
    void aFavouriteWeaponHitsForItsFullDamageAndCostsItsActionPoints() {
        Fight fight = started(player(Breed.IOP, Optional.of(sword(SWORD_STATS))), monster(-1, NEXT_CELL));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) attack(fight, NEXT_CELL);

        assertThat(outcome.level().spellId()).isEqualTo(Weapon.SPELL_ID);
        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -20, Optional.of(Element.NEUTRAL)));
        assertThat(fight.remainingActionPoints()).isEqualTo(2);
    }

    @Test
    void anotherClassHitsForNinetyPercentWithTheSameWeapon() {
        Fight fight = started(player(Breed.CRA, Optional.of(sword(SWORD_STATS))), monster(-1, NEXT_CELL));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) attack(fight, NEXT_CELL);

        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -18, Optional.of(Element.NEUTRAL)));
    }

    @Test
    void aMasteryOfTheWeaponTypeIncreasesItsDamage() {
        Fight fight = started(player(Breed.CRA, Optional.of(sword(SWORD_STATS))), monster(-1, NEXT_CELL));
        // Maîtrise de l'Épée : +50 % pour les épées, pendant 4 tours
        fight.addBuff(7, new Buff(7, 391, new SpellEffect(165, Weapon.SWORD, 50, 0, 4, 0, "",
                AreaOfEffect.SINGLE_CELL), 4, new Buff.Effect.WeaponMastery(Weapon.SWORD, 50)));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) attack(fight, NEXT_CELL);

        // 20 × (90 + 50) %
        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -28, Optional.of(Element.NEUTRAL)));
    }

    @Test
    void aMasteryOfAnotherWeaponTypeChangesNothing() {
        Fight fight = started(player(Breed.IOP, Optional.of(sword(SWORD_STATS))), monster(-1, NEXT_CELL));
        fight.addBuff(7, new Buff(7, 390, new SpellEffect(165, Weapon.STAFF, 50, 0, 4, 0, "",
                AreaOfEffect.SINGLE_CELL), 4, new Buff.Effect.WeaponMastery(Weapon.STAFF, 50)));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) attack(fight, NEXT_CELL);

        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -20, Optional.of(Element.NEUTRAL)));
    }

    @Test
    void theWeaponRangeAndActionPointsAreChecked() {
        Fight fight = started(player(Breed.IOP, Optional.of(sword(SWORD_STATS))),
                monster(-1, PLAYER_CELL + 2 * WIDTH));

        assertThat(attack(fight, PLAYER_CELL + 2 * WIDTH))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.OUT_OF_RANGE));

        Fight poor = started(player(Breed.IOP, Optional.of(sword(new WeaponStats(7, 1, 1, 0, 0, 0, false, false)))),
                monster(-1, NEXT_CELL));
        assertThat(attack(poor, NEXT_CELL))
                .isEqualTo(new SpellCasting.Outcome.Refused(CastRefusal.NOT_ENOUGH_ACTION_POINTS));
    }

    @Test
    void aCriticalFailureDoesNothingAndEndsTheTurn() {
        Fight fight = started(player(Breed.IOP, Optional.of(sword(new WeaponStats(4, 1, 1, 0, 1, 0, false, false)))),
                monster(-1, NEXT_CELL));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) attack(fight, NEXT_CELL);

        assertThat(outcome.kind()).isEqualTo(SpellCasting.Kind.CRITICAL_FAILURE);
        assertThat(outcome.events()).isEmpty();
        assertThat(outcome.endsTurn()).isTrue();
        assertThat(fight.fighter(-1).orElseThrow().life()).isEqualTo(100);
    }

    @Test
    void withoutAWeaponTheFighterPunches() {
        Fight fight = started(player(Breed.IOP, Optional.empty()), monster(-1, NEXT_CELL));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) attack(fight, NEXT_CELL);

        assertThat(outcome.level()).isEqualTo(BARE_HANDS);
        assertThat(outcome.events()).containsExactly(new SpellCasting.Event.LifeChanged(-1, -3, Optional.of(Element.NEUTRAL)));
    }

    @Test
    void aHammerHitsTheCrossAroundItsTargetButNeverItsBearer() {
        Weapon hammer = new Weapon(50, Weapon.HAMMER, SWORD_STATS, List.of(ItemEffect.fixed(100, 10)));
        Fight fight = started(player(Breed.OSAMODAS, Optional.of(hammer)), monster(-1, NEXT_CELL),
                monster(-2, NEXT_CELL + WIDTH), monster(-3, NEXT_CELL + 2 * WIDTH));

        SpellCasting.Outcome.Cast outcome = (SpellCasting.Outcome.Cast) attack(fight, NEXT_CELL);

        assertThat(outcome.events()).contains(new SpellCasting.Event.LifeChanged(-1, -10, Optional.of(Element.NEUTRAL)))
                .doesNotContain(new SpellCasting.Event.LifeChanged(7, -10, Optional.of(Element.NEUTRAL)))
                .noneMatch(event -> event instanceof SpellCasting.Event.LifeChanged changed
                        && changed.fighterId() == -3);
    }

    @Test
    void theWeaponBecomesASpellLevelWithItsCriticalBonusAndWithoutItsCharacteristics() {
        SpellLevel level = sword(new WeaponStats(4, 1, 1, 50, 30, 5, false, false)).asSpellLevel(100);

        assertThat(level.actionPoints()).isEqualTo(4);
        assertThat(level.criticalHitRate()).isEqualTo(50);
        assertThat(level.criticalFailureRate()).isEqualTo(30);
        assertThat(level.criticalFailureEndsTurn()).isTrue();
        assertThat(level.effects()).containsExactly(new SpellEffect(100, 20, 20, 0, 0, 0, "",
                AreaOfEffect.SINGLE_CELL, new EffectTargets(EffectTargets.NOT_CASTER)));
        assertThat(level.criticalEffects()).extracting(SpellEffect::min).containsExactly(25);
    }

    @Test
    void eachClassPrefersItsOwnWeapons() {
        assertThat(Weapon.ability(Breed.IOP, Weapon.SWORD)).isEqualTo(100);
        assertThat(Weapon.ability(Breed.IOP, Weapon.HAMMER)).isEqualTo(95);
        assertThat(Weapon.ability(Breed.IOP, Weapon.BOW)).isEqualTo(90);
        assertThat(Weapon.ability(Breed.SACRIER, Weapon.SWORD)).isEqualTo(90);
    }
}
