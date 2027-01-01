package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.temporis.common.SeasonProgress;

/** Les sorts des parchemins : leurs rangs, leurs textes, et ce qu'ils font dans un vrai combat. */
class SpellScrollsTest {

    private static final int WIDTH = 15;
    private static final FightGrid GRID = new FightGrid(MapLayout.of(
            new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve", 1563, "-1,-1,-1", List.of(2));
    private static final int PLAYER_CELL = 200;
    private static final long PLAYER = 7;
    private static final long MONSTER = -1;
    private static final int LIFE = 1000;

    private static final int WRATH = 20226;
    private static final int TSUNAMI = 20227;
    private static final int CONTAGION = 20228;
    private static final int FEAST = 20230;
    private static final int TUMULT = 20232;
    private static final int JUMBLE = 20233;
    private static final int GLYPH = 20220;
    /** Le glyphe et les pièges : rien n'arrive tant que personne n'y marche. */
    private static final Set<Integer> PLACED = Set.of(GLYPH, 20234, 20248, 20263);
    /** Personne n'est blessé ni envoûté dans ce combat : ils n'ont rien à y faire. */
    private static final Set<Integer> IDLE = Set.of(20265, 20268);
    private static final int SUMMON = 181;
    private static final int ACTION_POINT_BACK = 120;

    private final List<Spell> spells = SpellScrolls.read().spells();

    private SpellLevel highest(int spellId) {
        return spells.stream().filter(spell -> spell.id() == spellId).findFirst().orElseThrow().levels().getLast();
    }

    /** Un combat au tour du personnage, qui a tous ces sorts au plus haut ; le monstre est à cette distance, en ligne. */
    private Fight fight(int distance) {
        return fight(distance, spells.stream().collect(Collectors.toMap(Spell::id, spell -> spell.levels().getLast())));
    }

    /** Le même combat avec ces sorts-là, et ces alliés aux côtés du personnage. */
    private static Fight fight(int distance, Map<Integer, SpellLevel> known, Fighter... allies) {
        int monsterCell = PLAYER_CELL + distance * WIDTH;
        PlayerCharacter character = new PlayerCharacter(new CharacterId(PLAYER), new AccountId(1),
                new CharacterName("Saison"), Breed.ENIRIPSA, Gender.MALE, new Level(100), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, PLAYER_CELL));
        Fighter player = new Fighter(PLAYER, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE),
                100, PLAYER_CELL, LIFE, LIFE, 20, 3, 100, Resistances.NONE, FighterStats.NONE, known, false, false);
        Fighter monster = new Fighter(MONSTER, FightTeam.DEFENDERS, new Combatant.Monster(LARVA, 1), 2, monsterCell,
                LIFE, LIFE, 4, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
        Fight fight = new Fight(1, 1, new MonsterGroup(-1, monsterCell, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(LARVA, 2))), new FightPlaces(List.of(PLAYER_CELL),
                List.of(monsterCell)), Stream.concat(Stream.of(player, monster), Stream.of(allies)).toList());
        fight.start();
        fight.beginNextTurn();
        return fight;
    }

    /** Lance le sort, dans un combat neuf, jusqu'à ce qu'il parte sans échec ni coup critique. */
    private SpellCasting.Outcome.Cast cast(int spellId, int seed) {
        SpellLevel.CastRange range = highest(spellId).range();
        int distance = range.max() == 0 ? 1 : Math.max(1, range.min());
        int target = range.max() == 0 ? PLAYER_CELL : PLAYER_CELL + distance * WIDTH;
        int monster = range.freeCell() ? distance + 1 : distance;
        for (int attempt = seed; ; attempt++) {
            SpellCasting.Outcome outcome = SpellCasting.cast(fight(monster), GRID, PLAYER, spellId, target,
                    new SplittableRandom(attempt));
            assertThat(outcome).as("spell " + spellId).isInstanceOf(SpellCasting.Outcome.Cast.class);
            SpellCasting.Outcome.Cast cast = (SpellCasting.Outcome.Cast) outcome;
            if (cast.kind() == SpellCasting.Kind.NORMAL) {
                return cast;
            }
        }
    }

    private Optional<SpellCasting.Event.LifeChanged> hit(int spellId, int seed) {
        return cast(spellId, seed).events().stream().filter(SpellCasting.Event.LifeChanged.class::isInstance)
                .map(SpellCasting.Event.LifeChanged.class::cast).filter(event -> event.fighterId() == MONSTER)
                .findFirst();
    }

    @Test
    void aSpellHasThreeRanksAndALegendaryOneASingleRank() {
        assertThat(spells).hasSize(84).allSatisfy(spell -> {
            assertThat(spell.levels()).hasSize(
                    spell.id() >= WRATH && spell.id() <= FEAST || spell.id() == SpellScrolls.HIDDEN_SPELL ? 1 : 3);
            assertThat(spell.passive()).isFalse();
        });
        assertThat(highest(20200).requiredLevel()).isEqualTo(6);
    }

    @Test
    void theFightKnowsEveryEffect() {
        assertThat(spells).flatExtracting(Spell::levels).allSatisfy(level -> assertThat(level.effects())
                .isNotEmpty().allSatisfy(effect -> assertThat(EffectKind.of(effect.effectId()))
                        .as(level.spellId() + " " + effect.effectId()).isPresent()));
    }

    @Test
    void everySpellDoesSomethingWhateverTheClass() {
        assertThat(spells).allSatisfy(spell -> {
            boolean summons = spell.levels().getFirst().effects().stream()
                    .anyMatch(effect -> effect.effectId() == SUMMON);
            if (!PLACED.contains(spell.id()) && !IDLE.contains(spell.id()) && !summons) {
                assertThat(cast(spell.id(), 1).events()).as(spell.name()).isNotEmpty();
            }
        });
    }

    @Test
    void everySummoningSpellCallsAKnownCreature() {
        List<Integer> ours = SeasonSummons.read().monsters().keySet().stream().map(MonsterTemplate::id).toList();

        assertThat(spells).flatExtracting(Spell::levels).flatExtracting(SpellLevel::effects)
                .filteredOn(effect -> effect.effectId() == SUMMON).extracting(SpellEffect::param1)
                .allSatisfy(monster -> assertThat(monster < 20000 || ours.contains(monster)).as("" + monster).isTrue())
                .contains(43, 37, 42, 20507, 20512);
    }

    @Test
    void theLastStandMultipliesTheDamageButOpensEveryWeakness() {
        assertThat(highest(20239).effects()).extracting(SpellEffect::effectId)
                .containsExactly(114, 215, 216, 217, 218, 219);
        assertThat(highest(20239).actionPoints()).isEqualTo(4);
    }

    @Test
    void theGlyphHoldsItsOwnSpell() {
        assertThat(highest(20220).effects()).singleElement().satisfies(effect -> {
            assertThat(ClassSpells.read().triggered()).extracting(Spell::id).contains(effect.param1());
            assertThat(effect.param2()).isEqualTo(3);
        });
    }

    @Test
    void theTrapsHoldTheirOwnSpells() {
        for (int trap : List.of(20234, 20248)) {
            assertThat(highest(trap).effects()).singleElement().satisfies(effect ->
                    assertThat(ClassSpells.read().triggered()).extracting(Spell::id).contains(effect.param1()));
            assertThat(highest(trap).range().freeCell()).isTrue();
        }
    }

    @Test
    void someEffectsOnlyComeWithACriticalHit() {
        int ghostlyShovel = 20247;
        int dispel = 132;
        assertThat(highest(ghostlyShovel).effects()).extracting(SpellEffect::effectId).doesNotContain(dispel);
        assertThat(highest(ghostlyShovel).criticalEffects()).extracting(SpellEffect::effectId).contains(dispel);
    }

    @Test
    void legendaryDamageFollowsTheOfficialValues() {
        for (int seed = 1; seed < 30; seed++) {
            assertThat(hit(TSUNAMI, seed).orElseThrow()).satisfies(event -> {
                assertThat(event.delta()).isBetween(-50, -32);
                assertThat(event.element()).contains(Element.WATER);
            });
        }
        assertThat(cast(CONTAGION, 1).events()).as("a poison waits for the turn of its target")
                .noneMatch(SpellCasting.Event.LifeChanged.class::isInstance)
                .anyMatch(SpellCasting.Event.BuffAdded.class::isInstance);
        assertThat(cast(FEAST, 1).events()).filteredOn(SpellCasting.Event.BuffAdded.class::isInstance).hasSize(4);
    }

    @Test
    void theStimulatingWordGivesNoActionPointToTheMonsters() {
        for (int seed = 1; seed < 10; seed++) {
            assertThat(boosted(20212, seed)).as("the monster stands next to the caster").containsOnly(PLAYER);
        }
    }

    @Test
    void theStimulatingWordGivesEveryoneTheSameActionPoints() {
        SpellLevel first = spells.stream().filter(spell -> spell.id() == 20212).findFirst().orElseThrow().levels()
                .getFirst();
        Fighter ally = new Fighter(-2, FightTeam.CHALLENGERS, new Combatant.Monster(LARVA, 1), 2, PLAYER_CELL - WIDTH,
                LIFE, LIFE, 4, 3, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
        Set<Buff.Effect> given = new HashSet<>();
        for (int seed = 1; seed < 40; seed++) {
            SpellCasting.Outcome outcome = SpellCasting.cast(fight(1, Map.of(20212, first), ally), GRID, PLAYER, 20212,
                    PLAYER_CELL, new SplittableRandom(seed));
            List<SpellCasting.Event.BuffAdded> bonuses = ((SpellCasting.Outcome.Cast) outcome).events().stream()
                    .filter(SpellCasting.Event.BuffAdded.class::isInstance)
                    .map(SpellCasting.Event.BuffAdded.class::cast).toList();
            if (((SpellCasting.Outcome.Cast) outcome).kind() == SpellCasting.Kind.NORMAL) {
                assertThat(bonuses).extracting(SpellCasting.Event.BuffAdded::fighterId)
                        .containsExactlyInAnyOrder(PLAYER, -2L);
                assertThat(bonuses).extracting(bonus -> bonus.buff().effect()).as("seed " + seed)
                        .containsOnly(bonuses.getFirst().buff().effect());
                given.add(bonuses.getFirst().buff().effect());
            }
        }
        assertThat(given).as("one or two action points, from one cast to the next").hasSize(2);
    }

    @Test
    void thePreventionWordReducesWhatTheStimulatingWordCosts() {
        Map<Integer, SpellLevel> known = Map.of(20207, highest(20207), 20212, highest(20212));
        int prevented = highest(20207).effects().getFirst().param1();
        Fight fight = fight(1, known);
        // assez de vie pour que le prix dépasse l'armure
        assertThat(LIFE / 10).isGreaterThan(prevented);

        assertThat(castNormally(fight, 20207)).isTrue();
        assertThat(castNormally(fight, 20212)).isTrue();

        assertThat(fight.fighter(PLAYER).orElseThrow().life()).isEqualTo(LIFE - LIFE / 10 + prevented);
    }

    /** Le lance sur soi, avec un hasard sans échec ni coup critique. */
    private static boolean castNormally(Fight fight, int spellId) {
        return SpellCasting.cast(fight, GRID, PLAYER, spellId, PLAYER_CELL, new SplittableRandom(1))
                instanceof SpellCasting.Outcome.Cast cast && cast.kind() == SpellCasting.Kind.NORMAL;
    }

    @Test
    void theXelorSpellsGiveTheirActionPointBackToTheCaster() {
        for (int spell : List.of(20205, 20208, 20224)) {
            assertThat(highest(spell).effects()).filteredOn(effect -> effect.effectId() == ACTION_POINT_BACK)
                    .as("spell " + spell).singleElement()
                    .satisfies(effect -> assertThat(effect.targets().onlyCaster()).isTrue());
        }
    }

    /** Ceux qui reçoivent un bonus de ce sort, le monstre étant au contact du lanceur. */
    private List<Long> boosted(int spellId, int seed) {
        return cast(spellId, seed).events().stream().filter(SpellCasting.Event.BuffAdded.class::isInstance)
                .map(event -> ((SpellCasting.Event.BuffAdded) event).fighterId()).toList();
    }

    @Test
    void theTumultHitsOnceInARandomElement() {
        assertThat(IntStream.range(1, 60).mapToObj(seed -> hit(TUMULT, seed).orElseThrow().element().orElseThrow())
                .collect(Collectors.toSet()))
                .containsExactlyInAnyOrder(Element.WATER, Element.EARTH, Element.AIR, Element.FIRE);
    }

    @Test
    void theJumbleSwapsTwoNeighbours() {
        assertThat(cast(JUMBLE, 1).events()).containsExactlyInAnyOrder(
                new SpellCasting.Event.Teleported(PLAYER, PLAYER_CELL + WIDTH),
                new SpellCasting.Event.Teleported(MONSTER, PLAYER_CELL));
    }

    @Test
    void theProgressCountsTheScrollSpellsOnly() {
        Spellbook spellbook = new Spellbook(List.of(new SpellSlot(20200, 2, 5), new SpellSlot(20233, 1, 0),
                new SpellSlot(20301, 1, 1)));
        assertThat(SpellScrolls.read().progress(spellbook))
                .isEqualTo(new SeasonProgress.Gauge("TR2_PROGRESS_SPELLS", 2, 84));
    }

    @Test
    void theTextsTellHowToReadEachScroll() {
        assertThat(SpellScrolls.read().texts("spells")).contains("S[20200] = ", "n: \"Tsunami\"")
                .contains("n: \"Lancer de Pièces\", c: 11, o: 1, t: 3}",
                        "n: \"Tumulte de Shariva\", c: 13, o: 3, t: 6}");
        assertThat(ClassSpells.read().texts()).contains("n: \"Carquois magique\", b: 9, c: 10, p: true}",
                "n: \"Ennemi juré\", b: 9, c: 10, p: false}");
        assertThat(SpellScrolls.read().texts("items").lines()).hasSize(84)
                .anyMatch(line -> line.startsWith("I.u[20600] = {n: \"Page de Parchomancie : Lancer de Pièces\"")
                        && line.contains("jusqu'au rang 3") && line.contains("g: 20600, l: 6,")
                        && line.contains("c: \"PL>5\""))
                .anyMatch(line -> line.startsWith("I.u[20627] = ") && line.contains("Un seul exemplaire suffit"));
        assertThat(SpellScrolls.read().texts("maps")).isEmpty();
    }
}
