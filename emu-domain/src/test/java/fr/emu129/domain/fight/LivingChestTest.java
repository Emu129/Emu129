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
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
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

class LivingChestTest {

    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2));
    private static final MonsterTemplate CHEST = new MonsterTemplate(LivingChest.MONSTER_ID, "Coffre Animé", 1083,
            "-1,-1,-1", List.of(1));
    private static final long OWNER = 7;
    private static final long CHEST_ID = -2;
    private static final int CHEST_CELL = 215;
    private static final int SUMMON = 60;
    private static final int PROSPECTION = 495;

    private final Fight fight = started();

    private static Combatant enutrof() {
        return new Combatant.Player(new PlayerCharacter(new CharacterId(OWNER), new AccountId(1),
                new CharacterName("Grakimos"), Breed.ENUTROF, Gender.MALE, new Level(150), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, 200)), Accessories.NONE);
    }

    private static Fighter fighter(long id, FightTeam team, Combatant combatant, int level, int cell,
                                   Map<Integer, SpellLevel> spells) {
        return new Fighter(id, team, combatant, level, cell, 50, 50, 6, 3, 0,
                Resistances.NONE, FighterStats.NONE, spells, true, false);
    }

    private static Map<Integer, SpellLevel> spell(int spellId, SpellEffect effect) {
        return Map.of(spellId, new SpellLevel(spellId, 1, 1, 1, new SpellLevel.CastRange(0, 8, false, false, false,
                false), 0, 0, false, SpellLevel.CastLimits.NONE, List.of(effect), List.of(), Set.of(), Set.of()));
    }

    private static Fight started() {
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(LARVA, 2))), new FightPlaces(List.of(200), List.of(260)), List.of(
                fighter(OWNER, FightTeam.CHALLENGERS, enutrof(), 150, 200, spell(SUMMON,
                        new SpellEffect(181, LivingChest.MONSTER_ID, 1, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL))),
                fighter(-1, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, 260, Map.of())));
        fight.useCatalog(new CombatCatalog() {
            @Override
            public Optional<SpellLevel> spellLevel(int spellId, int level) {
                return Optional.empty();
            }

            @Override
            public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
                return Optional.of(fighter(id, team, new Combatant.Monster(CHEST, grade), 1, cellId,
                        spell(PROSPECTION, new SpellEffect(176, 40, 0, 0, 5, 0, "", AreaOfEffect.SINGLE_CELL))));
            }
        });
        fight.start();
        fight.beginNextTurn();
        SpellCasting.cast(fight, GRID, OWNER, SUMMON, CHEST_CELL, new SplittableRandom(1));
        return fight;
    }

    private List<LivingChest> chests() {
        return LivingChest.of(fight, List.of(fight.fighter(OWNER).orElseThrow()));
    }

    @Test
    void itsProspectionIsAHundredPlusTheLevelOfItsOwner() {
        assertThat(chests()).containsExactly(new LivingChest(CHEST_ID, OWNER, 250));
    }

    @Test
    void theProspectionItGivesItselfCounts() {
        fight.beginNextTurn();
        SpellCasting.cast(fight, GRID, CHEST_ID, PROSPECTION, CHEST_CELL, new SplittableRandom(1));

        assertThat(chests()).containsExactly(new LivingChest(CHEST_ID, OWNER, 290));
    }

    @Test
    void aBrokenChestLootsNothing() {
        fight.damage(CHEST_ID, 50);

        assertThat(chests()).isEmpty();
    }

    @Test
    void itLootsOnlyForAnOwnerAmongTheWinners() {
        assertThat(LivingChest.of(fight, List.of(fight.fighter(-1).orElseThrow()))).isEmpty();
    }
}
