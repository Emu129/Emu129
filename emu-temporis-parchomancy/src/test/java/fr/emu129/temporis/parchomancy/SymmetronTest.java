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

/** L'épreuve de l'étage 7, tour par tour, dans sa vraie salle. */
class SymmetronTest {

    private static final long PLAYER = 7;
    private static final long SYMMETRON = -1;
    private static final int CENTER = 239;
    private static final int START = 313;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(new GameMap(20507, "v", "", 15, 17,
            MapCoordinates.UNKNOWN, SeasonTable.read(TowerMaps.class, "tower_maps.csv").stream()
            .filter(map -> map.get("id").equals("20507")).findFirst().orElseThrow().get("cells"))));
    private static final CombatCatalog CATALOG = new CombatCatalog() {
        @Override
        public Optional<SpellLevel> spellLevel(int spellId, int level) {
            return Optional.empty();
        }

        @Override
        public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
            return Optional.of(monster(id, monsterId, cellId, 0));
        }
    };

    private final Symmetron symmetron = new Symmetron();
    private final Fight fight = new Fight(1, 20507, new MonsterGroup(-1, CENTER, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(template(Symmetron.MONSTER), 1))),
            new FightPlaces(List.of(START), List.of(CENTER)), List.of(player(),
            monster(SYMMETRON, Symmetron.MONSTER, CENTER, 9999)));

    private static MonsterTemplate template(int id) {
        return new MonsterTemplate(id, "Symmetron", 9338, "-1,-1,-1", List.of(100));
    }

    private static Fighter monster(long id, int monsterId, int cell, int initiative) {
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(template(monsterId), 1), 100, cell, 99999, 99999, 10,
                0, initiative, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
    }

    private static Fighter player() {
        return new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(new PlayerCharacter(new CharacterId(7),
                new AccountId(1), new CharacterName("Humility"), Breed.IOP, Gender.MALE, new Level(1),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(20507, START)), Accessories.NONE), 50,
                START, 50, 50, 6, 3, 100, Resistances.NONE, FighterStats.NONE, Map.of(), false, false);
    }

    /** Joue le tour de Symmetron, puis rend la main au joueur ; ses barrières passent leur tour. */
    private List<Event> play(int seed) {
        while (fight.beginNextTurn().map(Fighter::id).orElseThrow() != SYMMETRON) {
            assertThat(fight.current()).isPresent();
        }
        return symmetron.play(fight, GRID, SYMMETRON, new SplittableRandom(seed));
    }

    private int cell() {
        return fight.fighter(PLAYER).orElseThrow().cellId();
    }

    private List<Integer> greens() {
        return fight.marks().stream().map(mark -> mark.cellId()).toList();
    }

    private void begin() {
        fight.useCatalog(CATALOG);
        fight.start();
    }

    @Test
    void theFirstGreenTileIsOppositeToThePlayerWhoWalksButNeverFights() {
        begin();

        List<Event> events = play(1);

        assertThat(greens()).containsExactly(2 * CENTER - START);
        assertThat(fight.fighter(PLAYER).orElseThrow().movementPoints()).isEqualTo(10);
        assertThat(fight.fighter(PLAYER).orElseThrow().actionPoints()).isZero();
        assertThat(events).filteredOn(Event.Summoned.class::isInstance).as("a cross of barriers").hasSizeGreaterThan(12);
        assertThat(fight.tacklers(PLAYER, GRID)).isEmpty();
    }

    @Test
    void whoAlwaysEndsOppositeToAGreenTileWinsAfterTenRounds() {
        for (int seed = 1; seed <= 20; seed++) {
            SymmetronTest run = new SymmetronTest();
            run.begin();
            run.play(seed);
            for (int round = 1; round <= 10; round++) {
                assertThat(run.fight.winner()).isEmpty();
                run.walkToTheOppositeOfTheLastGreen(round);
                run.play(seed + round);
            }
            assertThat(run.fight.winner()).as("seed " + seed).contains(FightTeam.CHALLENGERS);
        }
    }

    private void walkToTheOppositeOfTheLastGreen(int round) {
        assertThat(greens()).hasSize(round);
        int goal = 2 * CENTER - greens().getLast();
        if (goal != cell()) {
            assertThat(Symmetron.within(GRID, cell(), cell -> GRID.walkable(cell) && fight.fighterAt(cell).isEmpty()))
                    .as("round " + round).contains(goal);
            fight.relocate(PLAYER, goal);
        }
    }

    @Test
    void theFirstMistakeIsForgivenTheSecondKills() {
        begin();
        play(1);
        fight.relocate(PLAYER, 298);
        play(2);
        assertThat(cell()).isEqualTo(2 * CENTER - 298);
        assertThat(fight.fighter(PLAYER).orElseThrow().alive()).isTrue();

        List<Event> events = play(3);

        assertThat(events).contains(new Event.Died(PLAYER));
        assertThat(fight.winner()).contains(FightTeam.DEFENDERS);
    }
}
