package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.temporis.common.SeasonTable;

/** Les portails de l'étage 42, dans sa vraie salle. */
class BehefTest {

    private static final long BEHEF = -1;
    private static final long PLAYER = 7;
    private static final int START = 309;
    private static final int CENTER = 225;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(new GameMap(20542, "v", "", 15, 17,
            MapCoordinates.UNKNOWN, SeasonTable.read(TowerMaps.class, "tower_maps.csv").stream()
            .filter(map -> map.get("id").equals("20542")).findFirst().orElseThrow().get("cells"))));

    private static MonsterTemplate template(int id) {
        return new MonsterTemplate(id, "Behef", 9325, "-1,-1,-1", List.of(1000));
    }

    private static Fighter monster(long id, FightTeam team, int monsterId, int cell, int initiative) {
        return new Fighter(id, team, new Combatant.Monster(template(monsterId), 1), 100, cell, 100, 100, 6, 0, initiative,
                Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private static Fighter player() {
        return new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(new PlayerCharacter(new CharacterId(7),
                new AccountId(1), new CharacterName("Humility"), Breed.IOP, Gender.MALE, new Level(1),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(20542, START)), Accessories.NONE), 50,
                START, 50, 50, 6, 3, 100, Resistances.NONE, FighterStats.NONE, Map.of(), false, false);
    }

    @Test
    void threePortalsOpenOnTheFirstRoundOnlyThenHeFights() {
        Fight fight = new Fight(1, 20542, new MonsterGroup(-1, CENTER, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(template(Behef.MONSTER), 1))),
                new FightPlaces(List.of(START), List.of(CENTER)),
                List.of(player(), monster(BEHEF, FightTeam.DEFENDERS, Behef.MONSTER, CENTER, 9999)));
        fight.useCatalog(new CombatCatalog() {
            @Override
            public Optional<SpellLevel> spellLevel(int spellId, int level) {
                return Optional.empty();
            }

            @Override
            public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
                return Optional.of(monster(id, team, monsterId, cellId, 0));
            }
        });
        fight.start();
        Behef behef = new Behef();

        assertThat(fight.beginNextTurn()).map(Fighter::id).contains(BEHEF);
        assertThat(behef.play(fight, GRID, BEHEF, new SplittableRandom(1))).hasSize(3)
                .allMatch(Event.Summoned.class::isInstance);
        assertThat(fight.fighters()).filteredOn(fighter -> fighter.combatant() instanceof Combatant.Monster shown
                && shown.monster().id() == Behef.PORTAL).extracting(Fighter::cellId).containsExactly(110, 155, 200);
        assertThat(behef.thenFights()).isTrue();

        while (fight.beginNextTurn().map(Fighter::id).orElseThrow() != BEHEF) {
            assertThat(fight.round()).isEqualTo(1);
        }
        assertThat(behef.play(fight, GRID, BEHEF, new SplittableRandom(1))).isEmpty();
    }
}
