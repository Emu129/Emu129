package fr.emu129.application.service.fight;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryDungeonRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.in.fight.WatchFightUseCase;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.DescribeMapService;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.mount.RiderExperience;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightRates;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.LivingChest;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.fight.challenge.Ability;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.fight.challenge.ChallengeType;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.item.Wearer;
import fr.emu129.domain.monster.Aggression;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.DungeonRoom;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

class FightServiceTest {

    private static final Optional<Element> NEUTRAL = Optional.of(Element.NEUTRAL);

    private static final int ASTRUB = 7411;
    private static final String WALKABLE = "HhGaeaaaaa";
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2, 4));
    private static final GameMap MAP = new GameMap(ASTRUB, "v", "", 15, 17, MapCoordinates.UNKNOWN,
            WALKABLE.repeat(479));

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final MapPopulations populations = new MapPopulations(new InMemoryNpcRepository(),
            monsters, new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)), clock);
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(ASTRUB, 311));
    private final DescribeMapService describeMap = new DescribeMapService(presence, maps, populations);
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final InMemoryCombatData combatData = new InMemoryCombatData().save(31, List.of(
            new MonsterGradeStats(31, 1, 2, 12, 4, 2, 0, 10,
                    new MonsterGradeStats.MonsterCharacteristics(0, 0, 0, 0, 0), Resistances.NONE, List.of())));
    private final InMemorySpellbookRepository spellbooks = new InMemorySpellbookRepository();
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(spellbooks, new FixedBreeds()), inventories);
    private final Gifts gifts = new Gifts(new InMemoryItemTemplates().save(new ItemTemplate(500, "Gelée", 15,
            ItemSuperType.RESOURCE, 1, 1001, 1, List.of())), inventories, new SplittableRandom(3));
    private final SavePoints savePoints = new SavePoints(characters, new MapPosition(ASTRUB, 311));
    private final InMemoryDungeonRepository dungeonRooms = new InMemoryDungeonRepository();
    private final Dungeons dungeons = new Dungeons(dungeonRooms, characters, new SplittableRandom(4));
    private final Energies energies = new Energies(characters, presence);
    private final Defeats defeats = new Defeats(energies, savePoints, characters, presence, Optional.of(dungeons));
    private final Allegiances allegiances = new Allegiances(characters, presence, progressions, clock);
    private final FightService fights = new FightService(presence, maps, populations, combatData, monsters,
            inventories, spellbooks, lives, progressions, gifts, defeats, allegiances, scheduler, Optional.of(dungeons), clock,
            new SplittableRandom(2));
    private final RecordingConnection connection = new RecordingConnection();
    private final RecordingConnection witnessConnection = new RecordingConnection();
    private final PlayerCharacter player;
    private final PlayerCharacter witness;
    private final MonsterGroup group;

    FightServiceTest() {
        maps.saveAll(List.of(MAP));
        player = characters.add(character("Combattant", 100));
        witness = characters.add(character("Spectateur", 400));
        enterGame.enterGame(player, connection);
        enterGame.enterGame(witness, witnessConnection);
        describeMap.describeMapOf(player.id());
        group = populations.addMonsterGroup(MAP, 101, Orientation.SOUTH_WEST,
                List.of(new MonsterGroup.Member(LARVA, 2), new MonsterGroup.Member(LARVA, 4)), false);
        connection.received().clear();
        witnessConnection.received().clear();
    }

    private static CharacterDraft character(String name, int cell) {
        return new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE, new Level(1),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(ASTRUB, cell));
    }

    private <T extends GameNotification> List<T> received(RecordingConnection recording, Class<T> type) {
        return recording.received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    /** Un troisième joueur, resté sur la carte. */
    private RecordingConnection passerby() {
        RecordingConnection passerby = new RecordingConnection();
        enterGame.enterGame(characters.add(character("Passant", 402)), passerby);
        passerby.received().clear();
        return passerby;
    }

    private void startOnStoredPlaces() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200), List.of(10, 11)));
        assertThat(fights.engageMonsters(player.id())).isTrue();
        fights.setReady(player.id(), true);
    }

    @Test
    void walkingIntoAGroupStartsThePlacementAndHidesBothFromTheMap() {
        assertThat(fights.engageMonsters(player.id())).isTrue();

        assertThat(fights.isFighting(player.id())).isTrue();
        FightNotification.FightJoined joined = received(connection, FightNotification.FightJoined.class).getFirst();
        assertThat(joined.team()).isEqualTo(FightTeam.CHALLENGERS);
        assertThat(joined.placementMillis()).isEqualTo(45_000);
        List<Fighter> fighters = received(connection, FightNotification.FightersShown.class).getFirst().fighters();
        assertThat(fighters).extracting(Fighter::id).containsExactly(player.id().value(), -1L, -2L);
        assertThat(fighters).allMatch(fighter -> joined.places().of(fighter.team()).contains(fighter.cellId()));
        assertThat(fighters.get(1).life()).as("grade stats of the monster").isEqualTo(12);
        assertThat(fighters.get(2).life()).as("no stats for this grade: still playable").isEqualTo(40);

        assertThat(witnessConnection.received()).startsWith(
                new MapNotification.PlayerDisappeared(player.id()),
                new MapNotification.InhabitantRemoved(group.actorId()));
        assertThat(witnessConnection.received().getLast()).as("the swords of the fight")
                .isInstanceOf(FightFlagNotification.FightFlagShown.class);
        assertThat(describeMap.describeMapOf(witness.id()).players()).extracting(actor -> actor.character().id())
                .containsExactly(witness.id());
        assertThat(describeMap.describeMapOf(witness.id()).population().monsterGroups()).isEmpty();
        assertThat(fights.engageMonsters(witness.id())).as("the group is already taken").isFalse();
    }

    @Test
    void championsStayOnTheMapWhileTheirFightIsPlayed() {
        monsters.saveMonsters(List.of(LARVA));
        ArrangedFight trial = new ArrangedFight(List.of(new SummonedMonster(31, 1)));
        fights.arrangeWith((map, attacked) -> attacked.equals(group) ? Optional.of(trial) : Optional.empty());

        assertThat(fights.engageMonsters(player.id())).isTrue();

        assertThat(received(connection, FightNotification.FightersShown.class).getFirst().fighters()).hasSize(2);
        assertThat(received(witnessConnection, MapNotification.InhabitantRemoved.class)).isEmpty();
        assertThat(describeMap.describeMapOf(witness.id()).population().monsterGroups()).containsExactly(group);
        assertThat(fights.openToBots()).as("bots may help against them").hasSize(1);
    }

    @Test
    void botsOnlyEnterAFightCalledByAnNpcWhenThePlayerAsks() {
        monsters.saveMonsters(List.of(LARVA));
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201, 202), List.of(10, 11)));
        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1)))).isTrue();
        assertThat(fights.openToBots()).isEmpty();
        fights.toggleTeamOption(player.id(), TeamOption.HELP_WANTED);
        assertThat(fights.openToBots()).hasSize(1);
    }

    @Test
    void aMonsterCalledByAnNpcIsNeverPutOnTheMap() {
        monsters.saveMonsters(List.of(LARVA));

        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(999, 1)))).as("unknown monster").isFalse();
        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 3)))).as("unknown grade").isFalse();
        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1)))).isTrue();

        List<Fighter> fighters = received(connection, FightNotification.FightersShown.class).getFirst().fighters();
        assertThat(fighters).extracting(Fighter::id).containsExactly(player.id().value(), -1L);
        assertThat(fighters.getLast().level()).isEqualTo(2);
        assertThat(received(witnessConnection, MapNotification.InhabitantRemoved.class)).isEmpty();
        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1)))).as("already fighting").isFalse();

        fights.setReady(player.id(), true);
        assertThat(fights.winFight(player.id())).isTrue();
        assertThat(received(witnessConnection, MapNotification.InhabitantsAppeared.class)).isEmpty();
        assertThat(describeMap.describeMapOf(witness.id()).population().monsterGroups()).containsExactly(group);

        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1)))).isTrue();
        fights.flee(player.id());
        assertThat(received(witnessConnection, MapNotification.InhabitantsAppeared.class)).isEmpty();
    }

    @Test
    void anNpcCanCallSeveralMonsters() {
        monsters.saveMonsters(List.of(LARVA));

        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1), new SummonedMonster(999, 1))))
                .as("one of them is unknown").isFalse();
        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1), new SummonedMonster(31, 1))))
                .isTrue();
        assertThat(received(connection, FightNotification.FightersShown.class).getFirst().fighters())
                .extracting(Fighter::id).containsExactly(player.id().value(), -1L, -2L);
    }

    @Test
    void anNpcCanSendAlliesToFightForNothing() {
        monsters.saveMonsters(List.of(LARVA));
        List<SummonedMonster> larva = List.of(new SummonedMonster(31, 1));
        long before = characters.findById(player.id()).orElseThrow().progress().experience();

        assertThat(fights.fightMonsters(player.id(), new ArrangedFight(larva, List.of(new SummonedMonster(999, 1)),
                Optional.empty(), false)))
                .as("an unknown ally").isFalse();
        assertThat(fights.fightMonsters(player.id(), new ArrangedFight(larva, larva, Optional.empty(), false))).isTrue();
        assertThat(received(connection, FightNotification.FightersShown.class).getFirst().fighters())
                .extracting(Fighter::team)
                .containsExactly(FightTeam.CHALLENGERS, FightTeam.DEFENDERS, FightTeam.CHALLENGERS);

        fights.setReady(player.id(), true);
        assertThat(fights.winFight(player.id())).isTrue();
        assertThat(characters.findById(player.id()).orElseThrow().progress().experience()).isEqualTo(before);
    }

    /** EMU129-389 : le temps d'un souvenir, le joueur a l'allure, la vie et les sorts du héros, puis retrouve les siens. */
    @Test
    void whoPlaysARoleFightsWithItsSpells() {
        monsters.saveMonsters(List.of(LARVA, new MonsterTemplate(32, "Héros", 9301, "-1,-1,-1", List.of(50))));
        SpellLevel arrow = new SpellLevel(997, 1, 1, 3, new SpellLevel.CastRange(0, 60, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(100, 1, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(), Set.of());
        combatData.save(new Spell(997, "Flèche", List.of(arrow))).save(32, List.of(new MonsterGradeStats(32, 1, 50, 4500,
                14, 6, 0, 0, new MonsterGradeStats.MonsterCharacteristics(0, 0, 0, 0, 0), Resistances.NONE,
                List.of(new MonsterGradeStats.MonsterSpell(997, 1)))));
        List<CharacterId> left = new ArrayList<>();
        fights.onRoleLeft(left::add);
        MapPosition here = new MapPosition(ASTRUB, 311);
        ArrangedFight.Scene scene = new ArrangedFight.Scene(here, new SummonedMonster(32, 1), here,
                Optional.of(new FightPlaces(List.of(200), List.of(230))));

        assertThat(fights.fightMonsters(player.id(), new ArrangedFight(List.of(new SummonedMonster(31, 1)), List.of(),
                Optional.of(scene), false))).isTrue();

        Fighter hero = received(connection, FightNotification.FightersShown.class).getFirst().fighters().getFirst();
        assertThat(hero.cellId()).isEqualTo(200);
        assertThat(hero.life()).isEqualTo(4500);
        assertThat(((Combatant.Player) hero.combatant()).skin()).isEqualTo(9301);
        assertThat(hero.spells()).containsOnlyKeys(997);
        assertThat(connection.received()).contains(new CharacterNotification.SpellsChanged(
                new Spellbook(List.of(new SpellSlot(997, 1, 1)))));

        fights.toggleTeamOption(player.id(), TeamOption.HELP_WANTED);
        assertThat(fights.openToBots()).as("a memory is relived alone").isEmpty();
        fights.setReady(player.id(), true);
        assertThat(left).isEmpty();
        assertThat(fights.winFight(player.id())).isTrue();
        assertThat(left).containsExactly(player.id());
    }

    @Test
    void aGroupTooFarAwayIsNotAttacked() {
        populations.takeGroup(ASTRUB, group.actorId());
        populations.addMonsterGroup(MAP, 300, Orientation.SOUTH_WEST, List.of(new MonsterGroup.Member(LARVA, 2)),
                false);

        assertThat(fights.engageMonsters(player.id())).isFalse();
        assertThat(connection.received()).isEmpty();
    }

    @Test
    void theGroupHeJoinsIsAttackedRatherThanItsNeighbour() {
        int cell = presence.find(player.id()).orElseThrow().cellId();
        populations.takeGroup(ASTRUB, group.actorId());
        MonsterGroup neighbour = populations.addMonsterGroup(MAP, cell + 15, Orientation.SOUTH_WEST,
                List.of(new MonsterGroup.Member(LARVA, 2)), false);
        populations.addMonsterGroup(MAP, cell, Orientation.SOUTH_WEST,
                List.of(new MonsterGroup.Member(LARVA, 2)), false);

        assertThat(fights.engageMonsters(player.id())).isTrue();

        assertThat(populations.of(MAP).monsterGroups()).extracting(MonsterGroup::actorId)
                .containsExactly(neighbour.actorId());
    }

    @Test
    void storedPlacesAreUsedAndThePlayerMovesAmongHisOwn() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 230), List.of(10, 11)));
        fights.engageMonsters(player.id());
        Fighter me = received(connection, FightNotification.FightersShown.class).getFirst().fighters().getFirst();
        int other = me.cellId() == 200 ? 230 : 200;

        fights.changePlace(player.id(), 10);
        fights.changePlace(player.id(), other);

        assertThat(received(connection, FightNotification.FighterPlaced.class))
                .containsExactly(new FightNotification.FighterPlaced(player.id().value(), other));
    }

    @Test
    void beingReadyStartsTheFightAndMonstersHandBackTheirTurn() {
        startOnStoredPlaces();

        assertThat(received(connection, FightNotification.FighterReadinessChanged.class)).hasSize(1);
        FightNotification.FightStarted started = received(connection, FightNotification.FightStarted.class)
                .getFirst();
        assertThat(started.order()).containsExactly(player.id().value(), -1L, -2L);
        assertThat(received(connection, FightNotification.TurnStarted.class))
                .containsExactly(new FightNotification.TurnStarted(player.id().value(), 30_000, 1));

        fights.passTurn(player.id());
        assertThat(received(connection, FightNotification.TurnEnded.class)).extracting(
                FightNotification.TurnEnded::fighterId).containsExactly(player.id().value());
        scheduler.runLatest();
        scheduler.runLatest();

        assertThat(received(connection, FightNotification.TurnStarted.class))
                .extracting(FightNotification.TurnStarted::fighterId)
                .containsExactly(player.id().value(), -1L, -2L, player.id().value());
    }

    @Test
    void aSpellThatDownsEveryMonsterWinsTheFight() {
        SpellLevel blast = new SpellLevel(999, 1, 1, 4, new SpellLevel.CastRange(0, 60, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(100, 100, 0, 0, 0, 0, "", new AreaOfEffect('C', 2))), List.of(), Set.of(),
                Set.of());
        combatData.save(new Spell(999, "Test", List.of(blast)));
        spellbooks.save(player.id(), new Spellbook(List.of(new SpellSlot(999, 1, 1))));
        startOnStoredPlaces();

        assertThat(fights.castSpell(player.id(), 998, 10)).as("unknown spell").isFalse();
        assertThat(fights.castSpell(player.id(), 999, 10)).isTrue();

        FightNotification.SpellCast cast = received(connection, FightNotification.SpellCast.class).getFirst();
        assertThat(cast.actionPoints()).isEqualTo(4);
        assertThat(cast.events()).contains(new SpellCasting.Event.LifeChanged(-1, -12, NEUTRAL),
                new SpellCasting.Event.Died(-1), new SpellCasting.Event.LifeChanged(-2, -40, NEUTRAL),
                new SpellCasting.Event.Died(-2));
        assertThat(received(connection, FightNotification.FightEnded.class)).as("the client is still showing the blast")
                .isEmpty();
        assertThat(fights.castSpell(player.id(), 999, 10)).as("already won").isFalse();
        assertThat(scheduler.delays().getLast())
                .isEqualTo(FightTurns.MONSTER_CAST_TIME.plus(FightTurns.DEATH_TIME.multipliedBy(2)));

        scheduler.runLatest();

        assertThat(received(connection, FightNotification.FightEnded.class)).hasSize(1);
        assertThat(fights.isFighting(player.id())).isFalse();
    }

    /** EMU129-457 : partir pendant que la victoire se montre encore ne la fait pas perdre. */
    @Test
    void leavingWhileTheVictoryIsStillShownKeepsIt() {
        startKnowing(spellWith(900, new SpellEffect(100, 100, 0, 0, 0, 0, "", new AreaOfEffect('C', 1))));
        assertThat(fights.castSpell(player.id(), 900, 245)).isTrue();
        assertThat(received(connection, FightNotification.FightEnded.class)).isEmpty();

        fights.flee(player.id());

        assertThat(received(connection, FightNotification.FightEnded.class)).singleElement().satisfies(ended ->
                assertThat(ended.results().getFirst().winner()).isTrue());
        scheduler.runLatest();
        assertThat(received(connection, FightNotification.FightEnded.class)).hasSize(1);
    }

    @Test
    void passingTheTurnWaitsForTheSpellToBeShown() {
        int cell = startKnowing(spellWith(900, new SpellEffect(100, 1, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)));
        assertThat(fights.castSpell(player.id(), 900, cell)).isTrue();

        fights.passTurn(player.id());
        fights.passTurn(player.id());

        assertThat(received(connection, FightNotification.TurnEnded.class)).isEmpty();
        assertThat(fights.castSpell(player.id(), 900, cell)).as("the turn is over").isFalse();
        assertThat(scheduler.delays().getLast()).isEqualTo(FightTurns.MONSTER_CAST_TIME);

        scheduler.runLatest();

        assertThat(received(connection, FightNotification.TurnEnded.class)).singleElement()
                .extracting(FightNotification.TurnEnded::fighterId).isEqualTo(player.id().value());
    }

    @Test
    void passingTheTurnLongAfterASpellDoesNotWait() {
        int cell = startKnowing(spellWith(900, new SpellEffect(100, 1, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)));
        assertThat(fights.castSpell(player.id(), 900, cell)).isTrue();
        clock.advance(FightTurns.MONSTER_CAST_TIME);

        fights.passTurn(player.id());

        assertThat(received(connection, FightNotification.TurnEnded.class)).hasSize(1);
    }

    @Test
    void aSpellThatDownsTheLastMonstersThenItsCasterStillEndsTheFight() {
        SpellLevel frenzy = new SpellLevel(999, 1, 1, 4, new SpellLevel.CastRange(0, 60, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(100, 100, 0, 0, 0, 0, "", new AreaOfEffect('C', 2)),
                        new SpellEffect(3011, 100, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        combatData.save(new Spell(999, "Frénésie", List.of(frenzy)));
        spellbooks.save(player.id(), new Spellbook(List.of(new SpellSlot(999, 1, 1))));
        startOnStoredPlaces();

        assertThat(fights.castSpell(player.id(), 999, 10)).isTrue();
        scheduler.runLatest();

        assertThat(received(connection, FightNotification.SpellCast.class).getFirst().events())
                .contains(new SpellCasting.Event.Died(-2), new SpellCasting.Event.Died(player.id().value()));
        assertThat(received(connection, FightNotification.FightEnded.class)).singleElement()
                .satisfies(ended -> assertThat(ended.results()).filteredOn(result -> result.fighter().isPlayer())
                        .singleElement().matches(FightNotification.FightResult::winner));
        assertThat(fights.isFighting(player.id())).isFalse();
    }

    @Test
    void aPassiveSpellActsAtTheStartOfTheFightAndCannotBeCast() {
        SpellLevel quiver = new SpellLevel(998, 1, 1, 0, new SpellLevel.CastRange(0, 0, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(117, 2, 0, 0, -1, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        combatData.save(new Spell(998, "Carquois", List.of(quiver), SpellAnimation.NONE, true));
        spellbooks.save(player.id(), new Spellbook(List.of(new SpellSlot(998, 1, SpellSlot.NOT_IN_BAR))));
        startOnStoredPlaces();

        assertThat(received(connection, FightNotification.LastingEffectsTriggered.class)).singleElement()
                .satisfies(given -> {
                    assertThat(given.fighterId()).isEqualTo(player.id().value());
                    assertThat(given.events()).singleElement().isInstanceOf(SpellCasting.Event.BuffAdded.class);
                });
        assertThat(connection.received()).as("the client knows the fighters before their effects")
                .extracting(Object::getClass).containsSubsequence(FightNotification.FightStarted.class,
                        FightNotification.LastingEffectsTriggered.class, FightNotification.TurnStarted.class);
        assertThat(fights.castSpell(player.id(), 998, 200)).isFalse();
    }

    /** Le sort seul ne suffit pas : il faut une pierre en main, assez puissante pour le plus fort du groupe. */
    @Test
    void theSoulsOfTheDefeatedGroupFillTheStoneInHand() {
        InMemoryItemTemplates stones = new InMemoryItemTemplates().save(soulStone(FULL_STONE, 85));
        fights.captureSoulsWith(new SoulArena(presence, inventories, stones, monsters, maps, populations));
        captureSoulsWith(new ItemEffect(SoulStone.CAPTURE_EFFECT, 100, 103));
        assertThat(inventories.of(player.id()).items()).as("level 4 is too much for a power of 3")
                .extracting(item -> item.template().id()).containsExactly(EMPTY_STONE);
    }

    @Test
    void aStoneStrongEnoughIsReplacedByAFullOne() {
        InMemoryItemTemplates stones = new InMemoryItemTemplates().save(soulStone(FULL_STONE, 85));
        fights.captureSoulsWith(new SoulArena(presence, inventories, stones, monsters, maps, populations));
        captureSoulsWith(new ItemEffect(SoulStone.CAPTURE_EFFECT, 100, 150));

        assertThat(inventories.of(player.id()).items()).extracting(item -> item.template().id())
                .containsExactly(FULL_STONE);
        assertThat(inventories.of(player.id()).souls()).isEqualTo(Map.of(LARVA.id(), 2));
        assertThat(received(connection, FightNotification.FightEnded.class).getFirst().results().getFirst().reward()
                .items()).containsKey(FULL_STONE);
    }

    @Test
    void everyWinnerIsToldWhichSoulsHeFreed() {
        Map<CharacterId, List<SoulStone.Soul>> freed = new HashMap<>();
        fights.onSoulsFreed(freed::put);
        captureSoulsWith(new ItemEffect(SoulStone.CAPTURE_EFFECT, 0, 1));

        assertThat(freed).containsOnlyKeys(player.id());
        assertThat(freed.get(player.id())).extracting(SoulStone.Soul::monsterId).containsExactly(LARVA.id(), LARVA.id());
        assertThat(freed.get(player.id())).allSatisfy(soul -> assertThat(soul.level()).isPositive());
    }

    @Test
    void someSoulsAreNeverCaptured() {
        monsters.saveUncapturable(LARVA.id());
        InMemoryItemTemplates stones = new InMemoryItemTemplates().save(soulStone(FULL_STONE, 85));
        fights.captureSoulsWith(new SoulArena(presence, inventories, stones, monsters, maps, populations));
        captureSoulsWith(new ItemEffect(SoulStone.CAPTURE_EFFECT, 100, 150));

        assertThat(inventories.of(player.id()).items()).extracting(item -> item.template().id())
                .containsExactly(EMPTY_STONE);
    }

    private static final int EMPTY_STONE = 9686;
    private static final int FULL_STONE = 7010;

    private static ItemTemplate soulStone(int id, int type, ItemEffect... effects) {
        return new ItemTemplate(id, "Pierre d'âme", type, ItemSuperType.WEAPON, 1, 1, 1, List.of(effects));
    }

    /** Gagne un combat, le sort de capture lancé et cette pierre en main. */
    private void captureSoulsWith(ItemEffect power) {
        combatData.save(new Spell(413, "Capture d'âmes", List.of(new SpellLevel(413, 1, 1, 2,
                new SpellLevel.CastRange(0, 0, false, false, false, false), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(750, 1, 0, 0, 3, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of()))));
        spellbooks.save(player.id(), new Spellbook(List.of(new SpellSlot(413, 1, 1))));
        inventories.give(player.id(), soulStone(EMPTY_STONE, 83, power), 1, List.of(power));
        Inventory bag = inventories.of(player.id());
        assertThat(bag.move(bag.items().getFirst().id(), Optional.of(EquipmentSlot.WEAPON), Wearer.of(player)))
                .isInstanceOfSatisfying(Inventory.MoveResult.Moved.class,
                        moved -> inventories.apply(player.id(), bag, moved.changes()));
        startOnStoredPlaces();
        assertThat(fights.castSpell(player.id(), 413, 200)).isTrue();
        assertThat(fights.winFight(player.id())).isTrue();
    }

    @Test
    void scamGivesTheStolenKamasToThePlayer() {
        SpellLevel scam = new SpellLevel(70, 1, 1, 3, new SpellLevel.CastRange(0, 60, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(130, 40, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        combatData.save(new Spell(70, "Arnaque", List.of(scam)));
        spellbooks.save(player.id(), new Spellbook(List.of(new SpellSlot(70, 1, 1))));
        startOnStoredPlaces();

        assertThat(fights.castSpell(player.id(), 70, 10)).isTrue();

        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(40));
    }

    @Test
    void theDoubleOfAPlayerDoesNotStopTheFight() {
        SpellLevel twin = new SpellLevel(74, 1, 1, 3, new SpellLevel.CastRange(0, 60, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(180, 0, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        combatData.save(new Spell(74, "Double", List.of(twin)));
        spellbooks.save(player.id(), new Spellbook(List.of(new SpellSlot(74, 1, 1))));
        startOnStoredPlaces();

        assertThat(fights.castSpell(player.id(), 74, 201)).isTrue();
        fights.passTurn(player.id());
        for (int step = 0; step < 6; step++) {
            scheduler.runLatest();
        }

        assertThat(received(connection, FightNotification.TurnStarted.class)).as("his turn comes back")
                .extracting(FightNotification.TurnStarted::fighterId).contains(-2L)
                .filteredOn(id -> id == player.id().value()).hasSizeGreaterThan(1);
        assertThat(fights.winFight(player.id())).isTrue();
    }

    @Test
    void theRatesOfThisServerApplyToTheVictory() {
        combatData.save(new MonsterLoot(31, 10, 10, List.of()));
        FightService generous = new FightService(presence, maps, populations, combatData, monsters, inventories,
                spellbooks, lives, progressions, gifts, defeats, allegiances, scheduler, Optional.of(dungeons), clock,
                new SplittableRandom(2), RiderExperience.NONE, new FightRates(100, 3, 1));
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200), List.of(10, 11)));
        generous.engageMonsters(player.id());
        generous.setReady(player.id(), true);

        assertThat(generous.winFight(player.id())).isTrue();

        FightRewards.Reward reward = received(connection, FightNotification.FightEnded.class).getFirst().results()
                .getFirst().reward();
        assertThat(reward.experience()).isGreaterThanOrEqualTo(1000);
        assertThat(reward.kamas()).isEqualTo(60);
    }

    @Test
    void someLearnSlowerForTheSameLoot() {
        combatData.save(new MonsterLoot(31, 10, 10, List.of()));
        startOnStoredPlaces();
        fights.paceExperienceWith(id -> id.equals(player.id()) ? 40 : 100);
        assertThat(fights.winFight(player.id())).isTrue();

        FightRewards.Reward reward = received(connection, FightNotification.FightEnded.class).getFirst().results()
                .getFirst().reward();
        assertThat(reward.experience()).isBetween(4L, 9L);
        assertThat(reward.kamas()).isEqualTo(20);
        assertThat(characters.findById(player.id()).orElseThrow().progress().experience())
                .isEqualTo(reward.experience());
    }

    @Test
    void winnersEarnExperienceKamasAndItemsAndTheMonstersComeBack() {
        combatData.save(new MonsterLoot(31, 10, 10, List.of(new MonsterLoot.Drop(500, 100, 0, 1))));
        startOnStoredPlaces();
        int challengeBonus = received(connection, FightNotification.ChallengeShown.class).getFirst().challenge()
                .bonus();
        connection.received().clear();
        witnessConnection.received().clear();

        assertThat(fights.winFight(player.id())).isTrue();

        FightNotification.FightResult mine = received(connection, FightNotification.FightEnded.class).getFirst()
                .results().getFirst();
        // Le challenge du combat n'a pas pu échouer : il est réussi et son bonus compte.
        assertThat(received(connection, FightNotification.ChallengeResolved.class))
                .extracting(FightNotification.ChallengeResolved::succeeded).containsExactly(true);
        // Seul le premier grade a des statistiques : 10 XP × challenge, arrondi au supérieur (niveau 1 seul, combat équilibré).
        long experience = (long) Math.ceil(10 * (100 + challengeBonus) / 100.0);
        assertThat(mine.reward().experience()).isEqualTo(experience);
        assertThat(mine.reward().kamas()).isEqualTo(20);
        assertThat(mine.reward().items()).containsEntry(500, 2);
        assertThat(mine.experience()).isEqualTo(experience);
        assertThat(characters.findById(player.id()).orElseThrow().kamas().amount()).isEqualTo(20);
        assertThat(inventories.of(player.id()).items()).extracting(item -> item.template().id(), Item::quantity)
                .containsExactly(Tuple.tuple(500, 2));

        assertThat(scheduler.delays()).contains(FightService.RESPAWN_TIME);
        scheduler.runLatest();
        assertThat(received(witnessConnection, MapNotification.InhabitantsAppeared.class)).hasSize(1);
        assertThat(describeMap.describeMapOf(witness.id()).population().monsterGroups()).hasSize(1);
    }

    /** Entre en combat et invoque un Coffre animé de 10 points de vie. */
    private void summonLivingChest() {
        monsters.saveMonsters(List.of(new MonsterTemplate(LivingChest.MONSTER_ID, "Coffre Animé", 1083, "-1,-1,-1",
                List.of(1))));
        combatData.save(LivingChest.MONSTER_ID, List.of(new MonsterGradeStats(LivingChest.MONSTER_ID, 1, 1, 10, 5, 0,
                0, 0, new MonsterGradeStats.MonsterCharacteristics(0, 0, 0, 0, 0), Resistances.NONE, List.of())));
        combatData.save(new Spell(60, "Coffre Animé", List.of(new SpellLevel(60, 1, 1, 1,
                new SpellLevel.CastRange(0, 60, false, false, false, false), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(181, LivingChest.MONSTER_ID, 1, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)),
                List.of(), Set.of(), Set.of()))));
        spellbooks.save(player.id(), new Spellbook(List.of(new SpellSlot(60, 1, 1))));
        startOnStoredPlaces();
        assertThat(fights.castSpell(player.id(), 60, 230)).isTrue();
    }

    @Test
    void aLivingChestStillStandingLootsForItsOwner() {
        combatData.save(new MonsterLoot(31, 1000, 1000, List.of(new MonsterLoot.Drop(500, 100, 0, 0))));
        summonLivingChest();

        assertThat(fights.winFight(player.id())).isTrue();

        List<FightNotification.FightResult> results = received(connection, FightNotification.FightEnded.class)
                .getFirst().results();
        assertThat(results).extracting(result -> result.fighter().id())
                .as("the chest is listed right under its owner").containsExactly(player.id().value(), -3L, -1L, -2L);
        FightRewards.Reward mine = results.getFirst().reward();
        FightRewards.Reward chest = results.get(1).reward();
        assertThat(results.get(1).winner()).isTrue();
        assertThat(chest.experience()).isZero();
        assertThat(chest.kamas()).as("101 of prospection against the 100 of its owner").isEqualTo(1005);
        assertThat(mine.kamas()).isEqualTo(995);
        assertThat(mine.items().getOrDefault(500, 0) + chest.items().getOrDefault(500, 0)).isEqualTo(2);
        assertThat(inventories.kamasOf(player.id())).as("everything goes to the owner").contains(new Kamas(2000));
        assertThat(inventories.of(player.id()).items()).extracting(item -> item.template().id(), Item::quantity)
                .containsExactly(Tuple.tuple(500, 2));
    }

    @Test
    void aWoundedWinnerKeepsHisWoundsUnlessHeGainsALevel() {
        lives.setLifeLost(player.id(), 20);
        startOnStoredPlaces();
        assertThat(fights.winFight(player.id())).isTrue();

        assertThat(characters.findById(player.id()).orElseThrow().level().value()).isEqualTo(1);
        assertThat(characters.findById(player.id()).orElseThrow().lifeLost()).isEqualTo(20);

        progressions.gainExperience(player.id(), FixedExperience.floorOf(2) - 1
                - characters.findById(player.id()).orElseThrow().progress().experience());
        monsters.saveMonsters(List.of(LARVA));
        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1)))).isTrue();
        fights.setReady(player.id(), true);
        assertThat(fights.winFight(player.id())).isTrue();

        assertThat(characters.findById(player.id()).orElseThrow().level().value()).isEqualTo(2);
        assertThat(characters.findById(player.id()).orElseThrow().lifeLost()).isZero();
        assertThat(lives.current(presence.find(player.id()).orElseThrow().character()).lifeLost()).isZero();
    }

    @Test
    void winningInADungeonRoomLeadsToTheNextRoom() {
        GameMap nextRoom = new GameMap(ASTRUB + 1, "v", "", 15, 17, MapCoordinates.UNKNOWN, WALKABLE.repeat(479));
        maps.saveAll(List.of(nextRoom));
        dungeonRooms.save(new DungeonRoom(ASTRUB, List.of(new MapPosition(nextRoom.id(), 222))));
        startOnStoredPlaces();

        assertThat(fights.winFight(player.id())).isTrue();

        assertThat(presence.find(player.id()).orElseThrow().character().position())
                .isEqualTo(new MapPosition(nextRoom.id(), 222));
        assertThat(characters.findById(player.id()).orElseThrow().position())
                .as("saved, to come back there after a reconnection").isEqualTo(new MapPosition(nextRoom.id(), 222));
        assertThat(presence.playersOn(ASTRUB)).extracting(other -> other.character().id())
                .containsExactly(witness.id());
        scheduler.runLatest();
        assertThat(describeMap.describeMapOf(witness.id()).population().monsterGroups())
                .as("the room's group comes back for the next adventurers").hasSize(1);
    }

    @Test
    void losingInADungeonRoomStillSendsBackToTheSavePoint() {
        dungeonRooms.save(new DungeonRoom(ASTRUB, List.of(new MapPosition(ASTRUB + 1, 222))));
        savePoints.save(player.id(), new MapPosition(ASTRUB, 250));
        startOnStoredPlaces();

        fights.flee(player.id());

        assertThat(presence.find(player.id()).orElseThrow().character().position())
                .isEqualTo(new MapPosition(ASTRUB, 250));
    }

    @Test
    void aMonsterFightStartsWithAChallengeThatFitsTheTeams() {
        startOnStoredPlaces();

        List<FightNotification.ChallengeShown> shown = received(connection, FightNotification.ChallengeShown.class);
        assertThat(shown).hasSize(1);
        Challenge challenge = shown.getFirst().challenge();
        assertThat(challenge.bonus()).isEqualTo(challenge.type().bonus(2));
        assertThat(challenge.type().fits(new ChallengeType.Teams(List.of(1), List.of(1, 2), false, false, Set.of(),
                EnumSet.allOf(Ability.class)))).isTrue();
        assertThat(received(witnessConnection, FightNotification.ChallengeShown.class))
                .as("only the fighters see it").isEmpty();
    }

    @Test
    void aDungeonFightStartsWithTwoChallengesWhoseBonusesAddUp() {
        combatData.save(new MonsterLoot(31, 10, 10, List.of()));
        dungeonRooms.save(new DungeonRoom(ASTRUB, List.of(new MapPosition(ASTRUB, 222))));
        startOnStoredPlaces();

        List<Challenge> shown = received(connection, FightNotification.ChallengeShown.class).stream()
                .map(FightNotification.ChallengeShown::challenge).toList();
        assertThat(shown).hasSize(2);
        assertThat(shown.getFirst().type()).isNotEqualTo(shown.getLast().type());
        assertThat(shown.getFirst().type().compatibleWith(shown.getLast().type())).isTrue();
        connection.received().clear();

        fights.winFight(player.id());

        assertThat(received(connection, FightNotification.ChallengeResolved.class))
                .extracting(FightNotification.ChallengeResolved::challengeId,
                        FightNotification.ChallengeResolved::succeeded)
                .containsExactlyInAnyOrder(Tuple.tuple(shown.getFirst().type().id(), true),
                        Tuple.tuple(shown.getLast().type().id(), true));
        int bonus = shown.getFirst().bonus() + shown.getLast().bonus();
        assertThat(received(connection, FightNotification.FightEnded.class).getFirst().results().getFirst().reward()
                .experience()).isEqualTo((long) Math.ceil(10 * (100 + bonus) / 100.0));
    }

    @Test
    void aGroupThatWaitedOnTheMapShowsStarsThatBoostTheRewards() {
        assertThat(populations.starBonus(group)).isZero();
        clock.advance(Duration.ofMinutes(130));
        assertThat(populations.starBonus(group)).as("two full hours: two stars").isEqualTo(40);
        startOnStoredPlaces();
        int challengeBonus = received(connection, FightNotification.ChallengeShown.class).getFirst().challenge()
                .bonus();
        connection.received().clear();

        fights.winFight(player.id());

        FightNotification.FightEnded ended = received(connection, FightNotification.FightEnded.class).getFirst();
        assertThat(ended.starBonus()).isEqualTo(40);
        long experience = (long) Math.ceil(10 * (140 + challengeBonus) / 100.0);
        assertThat(ended.results().getFirst().reward().experience()).isEqualTo(experience);
    }

    @Test
    void aGroupThatComesBackStartsOverWithoutStars() {
        clock.advance(Duration.ofHours(3));
        startOnStoredPlaces();
        fights.winFight(player.id());

        scheduler.runLatest();

        MonsterGroup respawned = describeMap.describeMapOf(witness.id()).population().monsterGroups().getFirst();
        assertThat(populations.starBonus(respawned)).isZero();
    }

    private void teachTheLarvaToBite() {
        SpellLevel bite = new SpellLevel(777, 1, 0, 3, new SpellLevel.CastRange(1, 1, false, false, true, false),
                0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(new SpellEffect(100, 5, 0, 0, 0, 0, "", AreaOfEffect.SINGLE_CELL)), List.of(), Set.of(),
                Set.of());
        combatData.save(new Spell(777, "Morsure", List.of(bite)));
        combatData.save(31, List.of(new MonsterGradeStats(31, 1, 2, 12, 4, 4, 0, 10,
                new MonsterGradeStats.MonsterCharacteristics(0, 0, 0, 0, 0), Resistances.NONE,
                List.of(new MonsterGradeStats.MonsterSpell(777, 1)))));
    }

    @Test
    void aMonsterWalksUpToThePlayerAndHitsHim() {
        teachTheLarvaToBite();
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200), List.of(230, 245)));
        fights.engageMonsters(player.id());
        fights.setReady(player.id(), true);
        connection.received().clear();

        fights.passTurn(player.id());

        List<FightNotification.FighterMoving> moves = received(connection, FightNotification.FighterMoving.class);
        assertThat(moves).extracting(FightNotification.FighterMoving::fighterId).contains(-1L);
        FightNotification.SpellCast cast = received(connection, FightNotification.SpellCast.class).getFirst();
        assertThat(cast.casterId()).isEqualTo(-1L);
        assertThat(cast.events()).containsExactly(
                new SpellCasting.Event.LifeChanged(player.id().value(), -5, NEUTRAL));
    }

    private static SpellLevel spellWith(int id, SpellEffect effect) {
        return new SpellLevel(id, 1, 1, 3, new SpellLevel.CastRange(0, 60, false, false, false, false), 0, 0, false,
                SpellLevel.CastLimits.NONE, List.of(effect), List.of(), Set.of(), Set.of());
    }

    /**
     * Le joueur, en 200, connaît le sort 900.
     *
     * @return la cellule du premier monstre, à 12 points de vie ; l'autre en a 40
     */
    private int startKnowing(SpellLevel spell) {
        combatData.save(new Spell(900, "Test", List.of(spell)));
        spellbooks.save(player.id(), new Spellbook(List.of(new SpellSlot(900, 1, 1))));
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200), List.of(230, 245)));
        fights.engageMonsters(player.id());
        fights.setReady(player.id(), true);
        return received(connection, FightNotification.FightersShown.class).getLast().fighters().stream()
                .filter(fighter -> fighter.id() == -1).findFirst().orElseThrow().cellId();
    }

    private void assertFirstMonsterFallsBeforeItsTurnEnds(Duration shown) {
        assertThat(received(connection, FightNotification.TurnEnded.class)).as("the client is still showing its death")
                .extracting(FightNotification.TurnEnded::fighterId).doesNotContain(-1L);
        assertThat(scheduler.delays().getLast()).isEqualTo(shown);

        scheduler.runLatest();

        assertThat(received(connection, FightNotification.TurnEnded.class)).last().satisfies(ended -> {
            assertThat(ended.fighterId()).isEqualTo(-1L);
            assertThat(ended.fighters()).filteredOn(Fighter::dead).extracting(Fighter::id).containsExactly(-1L);
        });
        assertThat(received(connection, FightNotification.TurnStarted.class)).last()
                .extracting(FightNotification.TurnStarted::fighterId).isEqualTo(-2L);
    }

    /** EMU129-457 : envoyée aussitôt, la fin du tour effaçait le monstre avant que le client montre le piège. */
    @Test
    void aMonsterKilledByATrapIsShownFallingBeforeItsTurnEnds() {
        teachTheLarvaToBite();
        combatData.save(new Spell(901, "Flammes", List.of(spellWith(901,
                new SpellEffect(100, 12, 0, 0, 0, 0, "", new AreaOfEffect('C', 3))))));
        startKnowing(spellWith(900, new SpellEffect(400, 901, 1, 0, 0, 0, "", new AreaOfEffect('C', 2))));
        assertThat(fights.castSpell(player.id(), 900, 215)).isTrue();

        fights.passTurn(player.id());
        scheduler.runLatest();

        assertThat(received(connection, FightNotification.TrapTriggered.class)).singleElement().satisfies(triggered ->
                assertThat(triggered.trap().events()).contains(new SpellCasting.Event.Died(-1)));
        int steps = received(connection, FightNotification.FighterMoved.class).getLast().movementPointsUsed();
        assertFirstMonsterFallsBeforeItsTurnEnds(FightService.MONSTER_TURN_TIME
                .plus(FightTurns.MONSTER_STEP_TIME.multipliedBy(steps))
                .plus(FightTurns.FALL_TIME));
    }

    @Test
    void aMonsterKilledByAPoisonIsShownFallingAndDoesNotPlay() {
        int cell = startKnowing(spellWith(900, new SpellEffect(97, 12, 0, 0, 3, 0, "", AreaOfEffect.SINGLE_CELL)));
        assertThat(fights.castSpell(player.id(), 900, cell)).isTrue();

        fights.passTurn(player.id());
        scheduler.runLatest();

        assertThat(received(connection, FightNotification.LastingEffectsTriggered.class)).last().satisfies(triggered ->
                assertThat(triggered.events()).contains(new SpellCasting.Event.Died(-1)));
        assertThat(received(connection, FightNotification.FighterMoving.class)).isEmpty();
        assertFirstMonsterFallsBeforeItsTurnEnds(FightTurns.FALL_TIME);
    }

    @Test
    void anErrorDuringATurnDoesNotFreezeTheFight() {
        startOnStoredPlaces();
        connection.failOnceOn(sent -> sent instanceof FightNotification.TurnStarted turn && turn.fighterId() == -1);

        fights.passTurn(player.id());
        scheduler.runLatest();

        assertThat(received(connection, FightNotification.TurnStarted.class)).as("the next monster plays")
                .last().extracting(FightNotification.TurnStarted::fighterId).isEqualTo(-2L);
    }

    @Test
    void anErrorAtTheEndOfATurnStillHandsItOver() {
        startOnStoredPlaces();
        connection.failOnceOn(FightNotification.TurnEnded.class::isInstance);

        scheduler.runLatest();

        assertThat(received(connection, FightNotification.TurnStarted.class))
                .last().extracting(FightNotification.TurnStarted::fighterId).isEqualTo(-1L);
    }

    @Test
    void anErrorInTheResultsStillGivesTheMapBackToThePlayers() {
        startOnStoredPlaces();
        connection.failOnceOn(FightNotification.FightEnded.class::isInstance);

        fights.winFight(player.id());

        assertThat(fights.isFighting(player.id())).isFalse();
        assertThat(describeMap.describeMapOf(witness.id()).players()).hasSize(2);
    }

    @Test
    void aStaleTurnTimerDoesNothing() {
        startOnStoredPlaces();
        List<Runnable> stale = List.of(scheduler::runNext, scheduler::runNext);
        fights.passTurn(player.id());
        connection.received().clear();

        stale.forEach(Runnable::run);

        assertThat(connection.received()).as("placement and first turn timers are outdated").isEmpty();
    }

    @Test
    void thePlacementTimerStartsTheFightOnItsOwn() {
        fights.engageMonsters(player.id());

        scheduler.runNext();

        assertThat(received(connection, FightNotification.FightStarted.class)).hasSize(1);
    }

    @Test
    void movingSpendsMovementPointsUntilThereAreNoneLeft() {
        startOnStoredPlaces();

        assertThat(fights.move(player.id(), List.of(new PathStep(Orientation.EAST, 202)))).isTrue();
        fights.finishMove(player.id());
        assertThat(fights.move(player.id(), List.of(new PathStep(Orientation.EAST, 204)))).isFalse();

        assertThat(received(connection, FightNotification.FighterMoving.class)).hasSize(1);
        assertThat(received(connection, FightNotification.FighterMoved.class))
                .containsExactly(new FightNotification.FighterMoved(player.id().value(), 2));
    }

    /** EMU129-275 : le client refuse les sorts du tour suivant tant que son déplacement n'est pas terminé. */
    @Test
    void passingTheTurnWhileWalkingFinishesTheMoveFirst() {
        startOnStoredPlaces();
        fights.move(player.id(), List.of(new PathStep(Orientation.EAST, 202)));
        connection.received().clear();

        fights.passTurn(player.id());
        fights.finishMove(player.id());

        assertThat(connection.received())
                .filteredOn(sent -> sent instanceof FightNotification.FighterMoved
                        || sent instanceof FightNotification.TurnEnded)
                .first().isEqualTo(new FightNotification.FighterMoved(player.id().value(), 2));
        assertThat(received(connection, FightNotification.FighterMoved.class))
                .filteredOn(moved -> moved.fighterId() == player.id().value())
                .as("the late answer of the client changes nothing").hasSize(1);
    }

    @Test
    void whoeverGivesUpAgainstMonstersHasLostToThem() {
        monsters.saveMonsters(List.of(LARVA));
        List<Set<Integer>> lost = new ArrayList<>();
        fights.onDefeat((loser, against) -> lost.add(against));
        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1)))).isTrue();
        fights.flee(player.id());
        assertThat(lost).as("the fight had not begun").isEmpty();

        assertThat(fights.fightMonsters(player.id(), List.of(new SummonedMonster(31, 1)))).isTrue();
        fights.setReady(player.id(), true);
        fights.flee(player.id());

        assertThat(lost).containsExactly(Set.of(31));
    }

    @Test
    void fleeingGivesTheGroupBackAndShowsThePlayerAgain() {
        startOnStoredPlaces();
        witnessConnection.received().clear();

        fights.flee(player.id());

        assertThat(fights.isFighting(player.id())).isFalse();
        assertThat(received(connection, FightNotification.FightLeft.class)).hasSize(1);
        assertThat(received(witnessConnection, MapNotification.PlayerAppeared.class)).hasSize(1);
        assertThat(received(witnessConnection, MapNotification.InhabitantsAppeared.class).getFirst()
                .monsterGroups()).containsExactly(group);
        assertThat(describeMap.describeMapOf(witness.id()).population().monsterGroups()).containsExactly(group);
        assertThat(enterGame.resume(player.id()).orElseThrow().map().id()).isEqualTo(ASTRUB);
    }

    @Test
    void aDefeatSendsThePlayerBackToHisSavePoint() {
        savePoints.save(player.id(), new MapPosition(ASTRUB, 250));
        startOnStoredPlaces();

        fights.flee(player.id());

        assertThat(presence.find(player.id()).orElseThrow().character().position())
                .isEqualTo(new MapPosition(ASTRUB, 250));
        assertThat(characters.findById(player.id()).orElseThrow().position()).isEqualTo(new MapPosition(ASTRUB, 250));
    }

    @Test
    void givingUpAloneAgainstMonstersLeavesOneLifePoint() {
        startOnStoredPlaces();

        fights.flee(player.id());

        assertThat(lifeOf(player.id())).isEqualTo(1);
    }

    @Test
    void givingUpAloneDuringThePlacementLeavesOneLifePoint() {
        assertThat(fights.engageMonsters(player.id())).isTrue();

        fights.flee(player.id());

        assertThat(lifeOf(player.id())).isEqualTo(1);
    }

    @Test
    void givingUpBesideTeammatesLeavesOneLifePointToWhoeverLeaves() {
        int fightId = startWithTwoPlaces();
        fights.joinFight(witness.id(), fightId, player.id().value());
        fights.setReady(player.id(), true);
        fights.setReady(witness.id(), true);

        fights.flee(witness.id());

        assertThat(lifeOf(witness.id())).isEqualTo(1);
        assertThat(lifeOf(player.id())).isGreaterThan(1);
    }

    private int lifeOf(CharacterId id) {
        PlayerCharacter character = lives.current(presence.find(id).orElseThrow().character());
        assertThat(characters.findById(id).orElseThrow().lifeLost()).as("saved").isEqualTo(character.lifeLost());
        return inventories.sheetOf(character, inventories.of(id)).characteristics().maxLife() - character.lifeLost();
    }

    @Test
    void aDefeatCostsEnergy() {
        savePoints.save(player.id(), new MapPosition(ASTRUB, 250));
        int cost = 10 * player.level().value();
        energies.change(player.id(), Energy.of(cost + 1));
        connection.received().clear();
        startOnStoredPlaces();
        fights.flee(player.id());
        assertThat(connection.received()).contains(new CharacterNotification.EnergyLost(cost),
                new CharacterNotification.EnergyLow(1));
        assertThat(characters.findById(player.id()).orElseThrow().energy()).isEqualTo(Energy.of(1));
    }

    @Test
    void theLastPointOfEnergyKillsWhereHeFell() {
        savePoints.save(player.id(), new MapPosition(ASTRUB, 250));
        MapPosition fallen = presence.find(player.id()).orElseThrow().character().position();
        energies.change(player.id(), Energy.of(1));
        startOnStoredPlaces();
        fights.flee(player.id());
        PlayerCharacter dead = presence.find(player.id()).orElseThrow().character();
        assertThat(dead.energy().state()).isEqualTo(LifeState.TOMB);
        assertThat(dead.position()).as("the tomb stays where he fell").isEqualTo(fallen);
        assertThat(fights.engageMonsters(player.id())).isFalse();
    }

    @Test
    void aTombIsForbiddenInADungeon() {
        dungeonRooms.save(new DungeonRoom(ASTRUB, List.of(new MapPosition(ASTRUB + 1, 222))));
        savePoints.save(player.id(), new MapPosition(ASTRUB, 250));
        energies.change(player.id(), Energy.of(1));
        startOnStoredPlaces();
        fights.flee(player.id());
        assertThat(connection.received()).contains(new CharacterNotification.TombForbidden());
        PlayerCharacter dead = presence.find(player.id()).orElseThrow().character();
        assertThat(dead.energy().state()).isEqualTo(LifeState.TOMB);
        assertThat(dead.position()).isEqualTo(new MapPosition(ASTRUB, 250));
    }

    @Test
    void aPlayerWhoLeavesInTheMiddleOfAFightCanComeBackToIt() {
        startOnStoredPlaces();
        fights.disconnect(player.id());
        presence.remove(player.id());
        assertThat(fights.isFighting(player.id())).as("his turns pass while he is away").isTrue();
        scheduler.runLatest();
        scheduler.runLatest();

        RecordingConnection back = new RecordingConnection();
        enterGame.enterGame(characters.findById(player.id()).orElseThrow(), back);
        assertThat(fights.rejoin(player.id())).isTrue();
        assertThat(presence.find(player.id()).orElseThrow().fighting()).isTrue();
        assertThat(received(back, FightNotification.FightJoined.class)).hasSize(1);
        assertThat(received(back, FightNotification.FighterBack.class)).hasSize(1);

        fights.showFighters(player.id());
        assertThat(received(back, FightNotification.FightStarted.class)).hasSize(1);
        assertThat(received(back, FightNotification.TurnStarted.class)).isNotEmpty();
        assertThat(fights.rejoin(player.id())).as("only once").isFalse();
    }

    @Test
    void aSpectatorSeesTheFightAndComesBackToTheMapAtItsEnd() {
        assertThat(fights.engageMonsters(player.id())).isTrue();
        FightSpectators spectators = fights.spectators();
        int fightId = received(witnessConnection, FightFlagNotification.FightFlagShown.class).getFirst().fightId();
        assertThat(spectators.watch(witness.id(), fightId)).as("still placing")
                .isEqualTo(WatchFightUseCase.WatchResult.REFUSED);
        assertThat(spectators.fightsAround(witness.id()).getFirst().startedAt()).isEmpty();
        fights.setReady(player.id(), true);
        RecordingConnection passerby = passerby();
        witnessConnection.received().clear();

        assertThat(spectators.watchPlayer(witness.id(), player.id())).isEqualTo(
                WatchFightUseCase.WatchResult.WATCHING);

        assertThat(witnessConnection.received()).startsWith(new FightNotification.FightWatched(FightType.PVM));
        assertThat(received(witnessConnection, FightNotification.FightStarted.class)).hasSize(1);
        assertThat(received(witnessConnection, FightNotification.TurnStarted.class)).hasSize(1);
        assertThat(received(connection, FightNotification.SpectatorArrived.class))
                .containsExactly(new FightNotification.SpectatorArrived("Spectateur"));
        assertThat(passerby.received()).containsExactly(new MapNotification.PlayerDisappeared(witness.id()));
        assertThat(fights.isFighting(witness.id())).isTrue();
        assertThat(fights.teammatesOf(witness.id())).containsExactly(witness.id());
        assertThat(fights.teammatesOf(player.id())).containsExactly(player.id());
        assertThat(spectators.watch(witness.id(), fightId)).as("already watching")
                .isEqualTo(WatchFightUseCase.WatchResult.REFUSED);

        int life = lives.current(witness).lifeLost();
        fights.winFight(player.id());

        assertThat(received(witnessConnection, FightNotification.FightEnded.class)).hasSize(1);
        assertThat(received(witnessConnection, FightNotification.FightLeft.class))
                .as("the end screen already leaves the fight").isEmpty();
        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(presence.find(witness.id()).orElseThrow().fighting()).isFalse();
        assertThat(presence.find(witness.id()).orElseThrow().character().position()).isEqualTo(witness.position());
        assertThat(lives.current(witness).lifeLost()).isEqualTo(life);
    }

    @Test
    void aSpectatorLeavesWhenHeWantsAndTheFightGoesOn() {
        startOnStoredPlaces();
        RecordingConnection passerby = passerby();
        assertThat(fights.spectators().watchPlayer(witness.id(), player.id())).isEqualTo(
                WatchFightUseCase.WatchResult.WATCHING);
        witnessConnection.received().clear();

        fights.flee(witness.id());

        assertThat(witnessConnection.received()).containsExactly(new FightNotification.FightLeft());
        assertThat(received(passerby, MapNotification.PlayerAppeared.class)).hasSize(1);
        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(fights.isFighting(player.id())).isTrue();
        fights.passTurn(player.id());
        assertThat(received(witnessConnection, FightNotification.TurnStarted.class)).isEmpty();

        fights.spectators().watchPlayer(witness.id(), player.id());
        fights.disconnect(witness.id());
        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(fights.isFighting(player.id())).isTrue();
    }

    @Test
    void aFighterClosesTheFightToSpectators() {
        startOnStoredPlaces();
        FightSpectators spectators = fights.spectators();
        spectators.watchPlayer(witness.id(), player.id());
        spectators.toggleSpectators(witness.id());
        assertThat(fights.isFighting(witness.id())).as("only a fighter decides").isTrue();

        spectators.toggleSpectators(player.id());

        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(received(witnessConnection, FightNotification.FightLeft.class)).hasSize(1);
        assertThat(received(connection, FightNotification.SpectatorsAllowed.class))
                .containsExactly(new FightNotification.SpectatorsAllowed(false));
        assertThat(spectators.watchPlayer(witness.id(), player.id())).isEqualTo(
                WatchFightUseCase.WatchResult.REFUSED);

        spectators.toggleSpectators(player.id());
        assertThat(spectators.watchPlayer(witness.id(), player.id())).isEqualTo(
                WatchFightUseCase.WatchResult.WATCHING);
    }

    @Test
    void fightsOfTheMapAreListedWithTheirFighters() {
        startOnStoredPlaces();
        FightSpectators spectators = fights.spectators();
        assertThat(received(witnessConnection, FightFlagNotification.FightCountChanged.class))
                .containsExactly(new FightFlagNotification.FightCountChanged(1));

        WatchFightUseCase.FightSummary fight = spectators.fightsAround(witness.id()).getFirst();
        assertThat(fight.startedAt()).isPresent();
        assertThat(fight.challengers()).isEqualTo(new WatchFightUseCase.TeamSummary(false, 1));
        assertThat(fight.defenders()).isEqualTo(new WatchFightUseCase.TeamSummary(true, 2));
        WatchFightUseCase.FightMembers members = spectators.membersOf(witness.id(), fight.fightId()).orElseThrow();
        assertThat(members.challengers()).extracting(WatchFightUseCase.Member::name).containsExactly("Combattant");
        assertThat(members.defenders()).extracting(WatchFightUseCase.Member::level).containsExactly(2, 4);
        assertThat(spectators.membersOf(witness.id(), 999)).isEmpty();
        assertThat(spectators.watch(witness.id(), 999)).isEqualTo(WatchFightUseCase.WatchResult.REFUSED);

        fights.winFight(player.id());
        assertThat(received(witnessConnection, FightFlagNotification.FightCountChanged.class).getLast())
                .isEqualTo(new FightFlagNotification.FightCountChanged(0));
        assertThat(spectators.fightsAround(witness.id())).isEmpty();
    }

    @Test
    void aPlayerWhoDoesNotComeBackLosesTheFight() {
        startOnStoredPlaces();
        fights.disconnect(player.id());
        presence.remove(player.id());

        for (int i = 0; i < 200 && fights.isFighting(player.id()); i++) {
            scheduler.runLatest();
        }

        assertThat(fights.isFighting(player.id())).isFalse();
        assertThat(characters.findById(player.id()).orElseThrow().position()).isEqualTo(new MapPosition(ASTRUB, 311));
    }

    @Test
    void leavingDuringThePlacementLeavesTheFight() {
        assertThat(fights.engageMonsters(player.id())).isTrue();

        fights.disconnect(player.id());

        assertThat(fights.isFighting(player.id())).isFalse();
    }

    @Test
    void theWinCommandEndsTheFightWithAVictory() {
        startOnStoredPlaces();
        assertThat(enterGame.resume(player.id())).as("no roleplay context during a fight").isEmpty();

        assertThat(fights.winFight(player.id())).isTrue();

        FightNotification.FightEnded ended = received(connection, FightNotification.FightEnded.class).getFirst();
        assertThat(ended.initiatorId()).isEqualTo(player.id().value());
        assertThat(ended.results()).extracting(result -> result.fighter().id(), FightNotification.FightResult::winner)
                .containsExactly(Tuple.tuple(player.id().value(), true),
                        Tuple.tuple(-1L, false),
                        Tuple.tuple(-2L, false));
        assertThat(fights.isFighting(player.id())).isFalse();
        assertThat(describeMap.describeMapOf(witness.id()).population().monsterGroups()).isEmpty();
        assertThat(describeMap.describeMapOf(witness.id()).players()).hasSize(2);
        assertThat(fights.winFight(player.id())).as("no fight any more").isFalse();
    }

    @Test
    void anAcceptedChallengePutsBothPlayersInAChallengeFight() {
        assertThat(fights.challenge(player.id(), witness.id())).isTrue();
        assertThat(received(witnessConnection, FightFlagNotification.ChallengeProposed.class)).hasSize(1);
        assertThat(fights.challenge(player.id(), witness.id())).as("one challenge at a time").isFalse();

        fights.answerChallenge(witness.id(), player.id(), true);

        assertThat(received(connection, FightFlagNotification.ChallengeAnswered.class).getFirst().accepted()).isTrue();
        assertThat(fights.isFighting(player.id())).isTrue();
        assertThat(fights.isFighting(witness.id())).isTrue();
        FightNotification.FightJoined joined = received(witnessConnection, FightNotification.FightJoined.class)
                .getFirst();
        assertThat(joined.type()).isEqualTo(FightType.CHALLENGE);
        assertThat(joined.team()).isEqualTo(FightTeam.DEFENDERS);
        assertThat(received(connection, FightNotification.FightJoined.class).getFirst().team())
                .isEqualTo(FightTeam.CHALLENGERS);
    }

    @Test
    void aRefusedOrCancelledChallengeStartsNothing() {
        fights.challenge(player.id(), witness.id());
        fights.answerChallenge(witness.id(), player.id(), false);
        assertThat(received(connection, FightFlagNotification.ChallengeAnswered.class).getFirst().accepted()).isFalse();

        fights.challenge(player.id(), witness.id());
        fights.answerChallenge(player.id(), witness.id(), true);

        assertThat(received(witnessConnection, FightFlagNotification.ChallengeAnswered.class)).hasSize(2)
                .allMatch(answer -> !answer.accepted());
        assertThat(fights.isFighting(player.id())).isFalse();
        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(fights.challenge(player.id(), player.id())).as("not oneself").isFalse();
    }

    @Test
    void aPlayerWhoDisconnectsDropsHisPendingChallenge() {
        fights.challenge(player.id(), witness.id());

        fights.disconnect(player.id());

        assertThat(received(witnessConnection, FightFlagNotification.ChallengeAnswered.class)).hasSize(1)
                .allMatch(answer -> !answer.accepted());
        assertThat(fights.challenge(player.id(), witness.id())).as("free again").isTrue();

        fights.disconnect(witness.id());

        assertThat(received(connection, FightFlagNotification.ChallengeAnswered.class)).hasSize(2)
                .allMatch(answer -> !answer.accepted());
        assertThat(fights.challenge(player.id(), witness.id())).as("free again").isTrue();
    }

    @Test
    void theOthersLearnHowLongTheyWaitForTheAbsent() {
        fights.challenge(player.id(), witness.id());
        fights.answerChallenge(witness.id(), player.id(), true);
        fights.setReady(player.id(), true);
        fights.setReady(witness.id(), true);

        fights.disconnect(player.id());
        presence.remove(player.id());
        for (int i = 0; i < 200 && fights.isFighting(witness.id()); i++) {
            scheduler.runLatest();
        }

        int first = received(witnessConnection, FightNotification.FighterDisconnected.class).getFirst()
                .turnsToComeBack();
        List<Integer> left = received(witnessConnection, FightNotification.FighterStillAway.class).stream()
                .map(FightNotification.FighterStillAway::turnsToComeBack).toList();
        assertThat(left.getFirst()).isEqualTo(first - 1);
        assertThat(left.getLast()).isEqualTo(1);
        assertThat(left).isSortedAccordingTo(Comparator.reverseOrder()).doesNotHaveDuplicates();
    }

    @Test
    void fleeingAChallengeHandsTheVictoryToTheOtherAndKeepsLifeAndPlace() {
        List<CharacterId> fought = new ArrayList<>();
        fights.onFightFought(fought::add);
        List<CharacterId> duelists = new ArrayList<>();
        fights.onDuelWon(duelists::add);
        fights.challenge(player.id(), witness.id());
        fights.answerChallenge(witness.id(), player.id(), true);
        fights.setReady(player.id(), true);
        fights.setReady(witness.id(), true);

        fights.flee(player.id());

        FightNotification.FightEnded ended = received(witnessConnection, FightNotification.FightEnded.class)
                .getFirst();
        assertThat(ended.results()).extracting(result -> result.fighter().id(), FightNotification.FightResult::winner)
                .containsExactlyInAnyOrder(Tuple.tuple(player.id().value(), false),
                        Tuple.tuple(witness.id().value(), true));
        assertThat(fights.isFighting(player.id())).isFalse();
        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(fought).as("a challenge does not count").isEmpty();
        assertThat(duelists).containsExactly(witness.id());
        assertThat(characters.findById(player.id()).orElseThrow().position())
                .isEqualTo(new MapPosition(ASTRUB, 100));
        assertThat(characters.findById(player.id()).orElseThrow().lifeLost()).isZero();
    }

    @Test
    void anAggressionStartsAtOnceAndTheLoserGoesBackToHisSavePoint() {
        allegiances.join(witness.id(), Alignment.BONTA);
        allegiances.join(player.id(), Alignment.BRAKMAR);
        assertThat(fights.aggress(witness.id(), player.id())).isTrue();

        assertThat(received(connection, FightFlagNotification.PlayerAggressed.class)).hasSize(1);
        assertThat(received(connection, FightNotification.FightJoined.class).getFirst().type())
                .isEqualTo(FightType.AGGRESSION);
        assertThat(fights.aggress(witness.id(), player.id())).as("already fighting").isFalse();

        fights.flee(player.id());

        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(characters.findById(player.id()).orElseThrow().position()).isEqualTo(new MapPosition(ASTRUB, 311));
        assertThat(presence.find(witness.id()).orElseThrow().character().position())
                .isEqualTo(new MapPosition(ASTRUB, 400));
    }

    @Test
    void onlyEnemiesAndNeutralsCanBeAggressedWhereTheMapAllowsIt() {
        assertThat(fights.aggress(witness.id(), player.id())).as("a neutral attacks nobody").isFalse();
        allegiances.join(witness.id(), Alignment.BONTA);
        allegiances.join(player.id(), Alignment.BONTA);
        assertThat(fights.aggress(witness.id(), player.id())).as("fellow citizens").isFalse();

        assertThat(fights.isFighting(player.id())).isFalse();
    }

    @Test
    void beatingAnEnemyWithHisWingsShownWinsHonourAndRedeemsDisgrace() {
        allegiances.join(witness.id(), Alignment.BONTA);
        allegiances.join(player.id(), Alignment.BRAKMAR);
        allegiances.fought(witness.id(), 0, 2);
        allegiances.fought(player.id(), 700, 0);

        assertThat(fights.aggress(witness.id(), player.id())).isTrue();
        fights.flee(player.id());

        FightNotification.FightEnded ended = received(witnessConnection, FightNotification.FightEnded.class).getFirst();
        assertThat(ended.type()).isEqualTo(FightType.AGGRESSION);
        assertThat(ended.results()).extracting(FightNotification.FightResult::winner,
                        result -> result.honour().orElseThrow().honourWon(),
                        result -> result.honour().orElseThrow().disgraceWon())
                .containsExactlyInAnyOrder(Tuple.tuple(true, 118, -1), Tuple.tuple(false, -50, 0));
        assertThat(allegiances.of(witness.id()).disgrace()).isEqualTo(1);
        assertThat(allegiances.of(player.id()).honour()).isEqualTo(650);
    }

    @Test
    void attackingANeutralCostsDisgraceAndUnfoldsTheWings() {
        allegiances.join(witness.id(), Alignment.BONTA);
        allegiances.showWings(witness.id(), false);

        assertThat(fights.aggress(witness.id(), player.id())).isTrue();
        fights.flee(player.id());

        Allegiance attacker = allegiances.of(witness.id());
        assertThat(attacker.wingsShown()).isTrue();
        assertThat(attacker.disgrace()).isEqualTo(1);
        assertThat(attacker.honour()).as("nothing to win").isZero();
    }

    @Test
    void aKnightOfTheAttackersStrengthDefendsANeutral() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201), List.of(10, 11)));
        monsters.saveMonsters(List.of(new MonsterTemplate(394, "Chevalier", 1, "-1,-1,-1",
                List.of(50, 80, 110))));
        allegiances.join(witness.id(), Alignment.BONTA);

        assertThat(fights.aggress(witness.id(), player.id())).isTrue();

        List<Fighter> shown = received(connection, FightNotification.FightersShown.class).getFirst().fighters();
        assertThat(shown).filteredOn(fighter -> fighter.team() == FightTeam.DEFENDERS)
                .extracting(Fighter::id, Fighter::level)
                .containsExactlyInAnyOrder(Tuple.tuple(player.id().value(), 1), Tuple.tuple(-1L, 50));

        fights.winFight(witness.id());
        assertThat(received(witnessConnection, FightNotification.FightEnded.class).getFirst().results()).hasSize(3);
        assertThat(fights.isFighting(player.id())).isFalse();
    }

    @Test
    void noKnightDefendsACitizenNorANeutralInACity() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201), List.of(10, 11)));
        monsters.saveMonsters(List.of(new MonsterTemplate(394, "Chevalier", 1, "-1,-1,-1",
                List.of(50, 80, 110))));
        allegiances.join(witness.id(), Alignment.BONTA);
        allegiances.join(player.id(), Alignment.BRAKMAR);
        fights.aggress(witness.id(), player.id());
        assertThat(received(connection, FightNotification.FightersShown.class).getFirst().fighters()).hasSize(2);
        fights.winFight(witness.id());

        connection.received().clear();
        maps.moveToArea(ASTRUB, 7);
        allegiances.change(player.id(), allegiance -> Allegiance.NEUTRAL);
        assertThat(fights.aggress(witness.id(), player.id())).isTrue();
        assertThat(received(connection, FightNotification.FightersShown.class).getFirst().fighters()).hasSize(2);
    }

    @Test
    void alliesJoinAnAggressionOnTheirSideOnly() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201), List.of(10, 11)));
        allegiances.join(witness.id(), Alignment.BONTA);
        allegiances.join(player.id(), Alignment.BRAKMAR);
        RecordingConnection passerby = passerby();
        CharacterId helper = characters.findByName("Passant").orElseThrow().id();
        allegiances.join(helper, Alignment.BRAKMAR);
        allegiances.showWings(helper, false);

        assertThat(fights.aggress(witness.id(), player.id())).isTrue();
        FightFlagNotification.FightFlagShown flags = received(passerby, FightFlagNotification.FightFlagShown.class).getFirst();
        assertThat(flags.flags()).extracting(FightFlagNotification.FightFlag::alignment)
                .containsExactly(Optional.of(Alignment.BONTA), Optional.of(Alignment.BRAKMAR));

        assertThat(fights.joinFight(helper, flags.fightId(), witness.id().value())).as("an enemy")
                .isEqualTo(FightUseCase.Joining.REFUSED);
        assertThat(allegiances.of(helper).wingsShown()).isFalse();
        assertThat(fights.joinFight(helper, flags.fightId(), player.id().value()))
                .isEqualTo(FightUseCase.Joining.JOINED);
        assertThat(allegiances.of(helper).wingsShown()).isTrue();
        assertThat(received(passerby, FightNotification.FightJoined.class).getFirst().team())
                .isEqualTo(FightTeam.DEFENDERS);

        // Le premier s'en va pendant le placement : son allié continue sans lui.
        fights.flee(player.id());
        assertThat(fights.isFighting(helper)).isTrue();
        assertThat(fights.isFighting(player.id())).isFalse();
        fights.flee(helper);
        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(allegiances.of(witness.id()).honour()).isPositive();
    }

    private int startWithTwoPlaces() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201), List.of(10, 11)));
        assertThat(fights.engageMonsters(player.id())).isTrue();
        FightFlagNotification.FightFlagShown flags = received(witnessConnection, FightFlagNotification.FightFlagShown.class)
                .getFirst();
        assertThat(flags.flags()).extracting(FightFlagNotification.FightFlag::leaderId, FightFlagNotification.FightFlag::monsters)
                .containsExactly(Tuple.tuple(player.id().value(), false), Tuple.tuple((long) group.actorId(), true));
        return flags.fightId();
    }

    @Test
    void aSecondPlayerJoinsDuringThePlacementAndBothShareTheVictory() {
        int fightId = startWithTwoPlaces();
        assertThat(fights.showFightsOnMap(witness.id())).isEqualTo(1);

        assertThat(fights.joinFight(witness.id(), fightId, player.id().value()))
                .isEqualTo(FightUseCase.Joining.JOINED);

        assertThat(fights.isFighting(witness.id())).isTrue();
        assertThat(received(witnessConnection, FightNotification.FightJoined.class)).hasSize(1);
        assertThat(received(connection, FightNotification.FightersShown.class).getLast().fighters())
                .extracting(Fighter::id).containsExactly(witness.id().value());
        fights.setReady(player.id(), true);
        assertThat(received(connection, FightNotification.FightStarted.class)).as("waits for the newcomer").isEmpty();
        fights.setReady(witness.id(), true);
        assertThat(received(connection, FightNotification.FightStarted.class)).hasSize(1);

        assertThat(fights.winFight(player.id())).isTrue();

        FightNotification.FightEnded ended = received(witnessConnection, FightNotification.FightEnded.class)
                .getFirst();
        assertThat(ended.results()).filteredOn(result -> result.fighter().isPlayer())
                .extracting(result -> result.fighter().id(), FightNotification.FightResult::winner)
                .containsExactlyInAnyOrder(Tuple.tuple(player.id().value(), true),
                        Tuple.tuple(witness.id().value(), true));
        assertThat(ended.results()).filteredOn(result -> result.fighter().isPlayer())
                .allMatch(result -> result.reward().experience() > 0);
        assertThat(fights.isFighting(witness.id())).isFalse();
    }

    private CharacterId bot(String name) {
        PlayerCharacter bot = characters.addBot(character(name, 402));
        enterGame.enterGame(bot, new RecordingConnection());
        return bot.id();
    }

    @Test
    void theLeaderExpelsAPlayerDuringThePlacementAndStaysInTheFight() {
        int fightId = startWithTwoPlaces();
        fights.joinFight(witness.id(), fightId, player.id().value());

        fights.expel(witness.id(), player.id().value());
        assertThat(fights.isFighting(player.id())).as("only the leader expels").isTrue();
        fights.expel(player.id(), player.id().value());
        fights.expel(player.id(), group.actorId());
        fights.expel(player.id(), 999);
        assertThat(fights.isFighting(player.id())).isTrue();
        assertThat(fights.isFighting(witness.id())).isTrue();

        fights.expel(player.id(), witness.id().value());

        assertThat(fights.isFighting(player.id())).isTrue();
        assertThat(received(connection, FightNotification.FightLeft.class)).isEmpty();
        assertThat(received(connection, MapNotification.PlayerDisappeared.class))
                .contains(new MapNotification.PlayerDisappeared(witness.id()));
        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(received(witnessConnection, FightNotification.FightLeft.class)).hasSize(1);
        assertThat(presence.find(witness.id()).orElseThrow().fighting()).isFalse();
        assertThat(characters.findById(witness.id()).orElseThrow().lifeLost()).isZero();
        assertThat(fights.joinFight(witness.id(), fightId, player.id().value())).as("a player may come back")
                .isEqualTo(FightUseCase.Joining.JOINED);
    }

    @Test
    void nobodyIsExpelledOnceTheFightHasBegun() {
        int fightId = startWithTwoPlaces();
        fights.joinFight(witness.id(), fightId, player.id().value());
        fights.setReady(player.id(), true);
        fights.setReady(witness.id(), true);

        fights.expel(player.id(), witness.id().value());

        assertThat(fights.isFighting(player.id())).isTrue();
        assertThat(fights.isFighting(witness.id())).isTrue();
    }

    @Test
    void theOpponentOfAChallengeIsNotExpelled() {
        fights.challenge(player.id(), witness.id());
        fights.answerChallenge(witness.id(), player.id(), true);

        fights.expel(player.id(), witness.id().value());

        assertThat(fights.isFighting(player.id())).isTrue();
        assertThat(fights.isFighting(witness.id())).isTrue();
    }

    @Test
    void anExpelledBotDoesNotComeBackToTheSameFight() {
        int fightId = startWithTwoPlaces();
        CharacterId bot = bot("Aide");
        assertThat(fights.joinFight(bot, fightId, player.id().value())).isEqualTo(FightUseCase.Joining.JOINED);

        fights.expel(player.id(), bot.value());

        assertThat(fights.isFighting(player.id())).isTrue();
        assertThat(fights.isFighting(bot)).isFalse();
        assertThat(fights.joinFight(bot, fightId, player.id().value())).isEqualTo(FightUseCase.Joining.REFUSED);
        assertThat(fights.joinFight(bot("Autre"), fightId, player.id().value()))
                .isEqualTo(FightUseCase.Joining.JOINED);
    }

    @Test
    void aBotHelpsAPlayerAndItsTurnsArePlayedForIt() {
        CharacterId bot = bot("Aide");
        assertThat(fights.openToBots()).isEmpty();
        int fightId = startWithTwoPlaces();
        assertThat(fights.openToBots())
                .containsExactly(new FightService.OpenFight(fightId, ASTRUB, player.id().value(), 1, false, 1));

        assertThat(fights.joinFight(bot, fightId, player.id().value())).isEqualTo(FightUseCase.Joining.JOINED);
        fights.setReady(player.id(), true);
        fights.setReady(bot, true);
        assertThat(fights.openToBots()).as("already started").isEmpty();
        fights.passTurn(player.id());
        for (int turn = 0; turn < 20 && fights.isFighting(player.id())
                && received(connection, FightNotification.TurnStarted.class).size() < 6; turn++) {
            scheduler.runLatest();
        }
        assertThat(received(connection, FightNotification.TurnStarted.class))
                .extracting(FightNotification.TurnStarted::fighterId).contains(bot.value());
        assertThat(received(connection, FightNotification.TurnEnded.class))
                .extracting(FightNotification.TurnEnded::fighterId).contains(bot.value());

        long before = characters.findById(bot).orElseThrow().progress().experience();
        assertThat(fights.winFight(player.id())).isTrue();
        assertThat(characters.findById(bot).orElseThrow().progress().experience()).as("it earns its share")
                .isGreaterThan(before);
    }

    @Test
    void botsStayOutOfAFightClosedOrFull() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201, 202, 203), List.of(10, 11)));
        assertThat(fights.engageMonsters(player.id())).isTrue();
        FightService.OpenFight open = fights.openToBots().getFirst();
        fights.toggleTeamOption(player.id(), TeamOption.CLOSED);
        assertThat(fights.openToBots()).isEmpty();
        fights.toggleTeamOption(player.id(), TeamOption.CLOSED);
        fights.joinFight(bot("Un"), open.id(), open.leaderId());
        assertThat(fights.openToBots()).hasSize(1);
        fights.joinFight(bot("Deux"), open.id(), open.leaderId());
        assertThat(fights.openToBots()).as("no more than two of them").isEmpty();
    }

    @Test
    void thoseWhoFollowAPlayerFindHisFightEvenAmongOtherBots() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201, 202, 203, 204), List.of(10, 11)));
        assertThat(fights.placementOf(player.id())).isEmpty();
        assertThat(fights.engageMonsters(player.id())).isTrue();
        FightService.OpenFight open = fights.placementOf(player.id()).orElseThrow();
        fights.joinFight(bot("Un"), open.id(), open.leaderId());
        fights.joinFight(bot("Deux"), open.id(), open.leaderId());
        assertThat(fights.placementOf(player.id())).map(FightService.OpenFight::id).contains(open.id());
        assertThat(fights.joinFight(bot("Trois"), open.id(), open.leaderId())).isEqualTo(FightUseCase.Joining.JOINED);
        fights.toggleTeamOption(player.id(), TeamOption.CLOSED);
        assertThat(fights.placementOf(player.id())).as("he wants nobody").isEmpty();
        fights.toggleTeamOption(player.id(), TeamOption.CLOSED);
        fights.toggleTeamOption(player.id(), TeamOption.PARTY_ONLY);
        assertThat(fights.placementOf(player.id())).as("his party may come").isPresent();
        assertThat(fights.openToBots()).isEmpty();
    }

    @Test
    void moreBotsMayComeWhenAPlayerAsksForHelp() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201, 202, 203, 204, 205, 206), List.of(10, 11)));
        assertThat(fights.engageMonsters(player.id())).isTrue();
        assertThat(fights.openToBots().getFirst().room()).isEqualTo(2);
        fights.toggleTeamOption(player.id(), TeamOption.HELP_WANTED);
        assertThat(fights.openToBots().getFirst()).extracting(FightService.OpenFight::helpWanted,
                FightService.OpenFight::room).containsExactly(true, 4);
        fights.limitTeamsWith(() -> 4);
        assertThat(fights.openToBots().getFirst().room()).as("four players in all").isEqualTo(3);
    }

    @Test
    void botsFightTogetherButNeverFillTheTeam() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201, 202, 203, 204), List.of(10, 11)));
        CharacterId leader = characters.addBot(character("Meneur", 100)).id();
        enterGame.enterGame(characters.findById(leader).orElseThrow(), new RecordingConnection());
        fights.limitTeamsWith(() -> 4);
        assertThat(fights.engageMonsters(leader)).isTrue();
        FightService.OpenFight open = fights.openToBots().getFirst();
        assertThat(open.room()).isEqualTo(2);
        assertThat(fights.joinFight(bot("Un"), open.id(), open.leaderId())).isEqualTo(FightUseCase.Joining.JOINED);
        assertThat(fights.joinFight(bot("Deux"), open.id(), open.leaderId())).isEqualTo(FightUseCase.Joining.JOINED);
        assertThat(fights.openToBots()).isEmpty();
        assertThat(fights.joinFight(witness.id(), open.id(), open.leaderId())).isEqualTo(FightUseCase.Joining.JOINED);
    }

    @Test
    void aPlayerJoinsTheFightOfABotWhichOtherBotsLeaveHimRoomIn() {
        maps.placeFights(ASTRUB, new FightPlaces(List.of(200, 201), List.of(10, 11)));
        CharacterId bot = characters.addBot(character("Chasseur", 100)).id();
        enterGame.enterGame(characters.findById(bot).orElseThrow(), new RecordingConnection());
        List<CharacterId> told = new ArrayList<>();
        fights.onMonstersDefeated((winner, defeated) -> told.add(winner));
        List<CharacterId> winners = new ArrayList<>();
        fights.onMonstersDefeatedByAnyone((winner, defeated) -> winners.add(winner));
        fights.limitTeamsWith(() -> 2);
        assertThat(fights.engageMonsters(bot)).isTrue();
        assertThat(fights.openToBots()).as("the last place is for a player").isEmpty();
        int fightId = received(witnessConnection, FightFlagNotification.FightFlagShown.class).getFirst().fightId();

        assertThat(fights.joinFight(witness.id(), fightId, bot.value())).isEqualTo(FightUseCase.Joining.JOINED);
        fights.setReady(bot, true);
        fights.setReady(witness.id(), true);
        assertThat(fights.winFight(witness.id())).isTrue();
        assertThat(told).as("no pet to feed nor territory to win for a bot").containsOnly(witness.id());
        assertThat(winners).as("but it finishes its floors of the tower").containsExactlyInAnyOrder(bot, witness.id());
        FightNotification.FightEnded ended = received(witnessConnection, FightNotification.FightEnded.class).getFirst();
        assertThat(ended.results()).filteredOn(result -> result.fighter().isPlayer()).hasSize(2)
                .allMatch(result -> result.reward().experience() > 0);
    }

    @Test
    void aDefeatedBotWakesUpAtItsZaapWithoutLosingEnergy() {
        PlayerCharacter bot = characters.addBot(character("Chasseur", 100));
        savePoints.save(bot.id(), new MapPosition(ASTRUB, 250));
        enterGame.enterGame(bot, new RecordingConnection());
        assertThat(fights.engageMonsters(bot.id())).isTrue();
        fights.setReady(bot.id(), true);
        fights.flee(bot.id());
        PlayerCharacter after = presence.find(bot.id()).orElseThrow().character();
        assertThat(after.position()).isEqualTo(new MapPosition(ASTRUB, 250));
        assertThat(after.energy()).isEqualTo(bot.energy());
    }

    @Test
    void joiningIsRefusedOutsideThePlacementOrOnTheWrongTeam() {
        int fightId = startWithTwoPlaces();

        assertThat(fights.joinFight(witness.id(), fightId, (long) group.actorId())).as("monsters' team")
                .isEqualTo(FightUseCase.Joining.REFUSED);
        assertThat(fights.joinFight(witness.id(), fightId + 1, player.id().value())).as("no such fight")
                .isEqualTo(FightUseCase.Joining.REFUSED);
        fights.setReady(player.id(), true);
        assertThat(received(witnessConnection, FightFlagNotification.FightFlagRemoved.class)).hasSize(1);
        assertThat(fights.joinFight(witness.id(), fightId, player.id().value())).as("already started")
                .isEqualTo(FightUseCase.Joining.REFUSED);
        assertThat(fights.showFightsOnMap(witness.id())).isEqualTo(1);
    }

    /** Le spectateur est cellule 400 ; un pas vers le sud-est ajoute 15. */
    @Test
    void anAggressiveGroupAttacksWhoStopsInItsZone() {
        populations.addMonsterGroup(MAP, 445, Orientation.SOUTH_WEST,
                List.of(new MonsterGroup.Member(LARVA, 2)), false);
        assertThat(fights.engageMonsters(witness.id())).as("a peaceful group").isFalse();

        monsters.saveAggression(LARVA.id(), new Aggression(2, Alignment.NEUTRAL));
        FightService wary = newFights();
        assertThat(wary.engageMonsters(witness.id())).as("three cells away").isFalse();
        presence.place(presence.find(witness.id()).orElseThrow().standingAt(new MapPosition(ASTRUB, 415),
                Orientation.SOUTH_EAST));
        assertThat(wary.engageMonsters(witness.id())).as("two cells away").isTrue();
    }

    @Test
    void aGroupOfACampOnlyAttacksItsEnemies() {
        populations.addMonsterGroup(MAP, 430, Orientation.SOUTH_WEST,
                List.of(new MonsterGroup.Member(LARVA, 2)), false);
        monsters.saveAggression(LARVA.id(), new Aggression(2, Alignment.BONTA));
        FightService wary = newFights();

        assertThat(wary.engageMonsters(witness.id())).as("a neutral player").isFalse();
        allegiances.join(witness.id(), Alignment.BRAKMAR);
        assertThat(wary.engageMonsters(witness.id())).isTrue();
    }

    @Test
    void aWalkStopsWhereAnAggressiveGroupReaches() {
        populations.addMonsterGroup(MAP, 445, Orientation.SOUTH_WEST,
                List.of(new MonsterGroup.Member(LARVA, 2)), false);
        monsters.saveAggression(LARVA.id(), new Aggression(2, Alignment.NEUTRAL));
        MapLayout layout = MapLayout.of(MAP);
        MovementPath path = MovementPath.validate(layout, 400,
                List.of(new PathStep(Orientation.SOUTH_EAST, 430))).orElseThrow();

        assertThat(newFights().aggressions().stopNearMonsters(presence.find(witness.id()).orElseThrow(), layout, path)
                .destination()).isEqualTo(415);
        PathStep away = new PathStep(Orientation.NORTH_WEST, 370);
        MovementPath leaving = MovementPath.validate(layout, 400, List.of(away)).orElseThrow();
        assertThat(newFights().aggressions().stopNearMonsters(presence.find(witness.id()).orElseThrow(), layout,
                leaving)).isEqualTo(leaving);
    }

    @Test
    void aPlayerOnGuardStopsAndAttacksTheEnemyWhoComesTooClose() {
        allegiances.join(player.id(), Alignment.BONTA);
        MapLayout layout = MapLayout.of(MAP);
        OnlinePlayer walker = presence.find(witness.id()).orElseThrow();
        FightGrid grid = new FightGrid(layout);
        int distance = grid.distance(walker.cellId(), presence.find(player.id()).orElseThrow().cellId());
        fights.sentries().post(player.id(), distance);
        assertThat(fights.engageMonsters(witness.id())).as("a neutral player may pass").isFalse();

        allegiances.join(witness.id(), Alignment.BRAKMAR);
        assertThat(fights.engageMonsters(witness.id())).isTrue();

        assertThat(received(witnessConnection, FightFlagNotification.PlayerAggressed.class).getFirst().attackerId())
                .isEqualTo(player.id().value());
        assertThat(fights.sentries().distanceOf(player.id())).as("his rage ends with the fight").isZero();
    }

    @Test
    void aWalkStopsWhereAPlayerOnGuardReaches() {
        allegiances.join(player.id(), Alignment.BONTA);
        allegiances.join(witness.id(), Alignment.BRAKMAR);
        presence.place(presence.find(player.id()).orElseThrow().standingAt(new MapPosition(ASTRUB, 445),
                Orientation.SOUTH_WEST));
        MapLayout layout = MapLayout.of(MAP);
        MovementPath path = MovementPath.validate(layout, 400,
                List.of(new PathStep(Orientation.SOUTH_EAST, 430))).orElseThrow();
        OnlinePlayer walker = presence.find(witness.id()).orElseThrow();
        assertThat(fights.sentries().stopNearSentries(walker, layout, path)).as("nobody on guard").isEqualTo(path);

        fights.sentries().post(player.id(), 2);

        assertThat(fights.sentries().stopNearSentries(walker, layout, path).destination()).isEqualTo(415);
        fights.disconnect(player.id());
        assertThat(fights.sentries().stopNearSentries(walker, layout, path)).isEqualTo(path);
    }

    /** Les monstres agressifs d'une carte ne sont lus qu'une fois. */
    private FightService newFights() {
        return new FightService(presence, maps, populations, combatData, monsters, inventories, spellbooks, lives,
                progressions, gifts, defeats, allegiances, scheduler, Optional.of(dungeons), clock,
                new SplittableRandom(2));
    }

    @Test
    void theLeaderClosesHisTeamAndOpensItAgain() {
        int fightId = startWithTwoPlaces();

        fights.toggleTeamOption(player.id(), TeamOption.CLOSED);

        assertThat(fights.joinFight(witness.id(), fightId, player.id().value()))
                .isEqualTo(FightUseCase.Joining.TEAM_CLOSED);
        assertThat(received(connection, FightNotification.TeamOptionChanged.class))
                .containsExactly(new FightNotification.TeamOptionChanged(TeamOption.CLOSED, true));
        FightFlagNotification.FlagOptionChanged closed = new FightFlagNotification.FlagOptionChanged(player.id().value(),
                TeamOption.CLOSED, true);
        assertThat(received(witnessConnection, FightFlagNotification.FlagOptionChanged.class)).containsExactly(closed);
        fights.showFightsOnMap(witness.id());
        assertThat(received(witnessConnection, FightFlagNotification.FlagOptionChanged.class)).as("shown to who arrives")
                .containsExactly(closed, closed);

        fights.toggleTeamOption(player.id(), TeamOption.CLOSED);
        assertThat(fights.joinFight(witness.id(), fightId, player.id().value()))
                .isEqualTo(FightUseCase.Joining.JOINED);
        fights.toggleTeamOption(witness.id(), TeamOption.HELP_WANTED);
        assertThat(received(connection, FightNotification.TeamOptionChanged.class)).as("only the leader decides")
                .hasSize(2);
    }

    @Test
    void aServerMayLimitThePlayersOfAMonsterFight() {
        int fightId = startWithTwoPlaces();
        fights.limitTeamsWith(() -> 1);

        assertThat(fights.joinFight(witness.id(), fightId, player.id().value())).isEqualTo(FightUseCase.Joining.TEAM_FULL);
        fights.limitTeamsWith(() -> 2);
        assertThat(fights.joinFight(witness.id(), fightId, player.id().value())).isEqualTo(FightUseCase.Joining.JOINED);
    }

    @Test
    void aTeamKeptForAPartyOnlyTakesItsMembers() {
        int fightId = startWithTwoPlaces();
        fights.toggleTeamOption(player.id(), TeamOption.PARTY_ONLY);

        assertThat(fights.joinFight(witness.id(), fightId, player.id().value()))
                .isEqualTo(FightUseCase.Joining.TEAM_CLOSED);
        fights.recognizePartiesWith((leader, newcomer) -> leader.equals(player.id())
                && newcomer.equals(witness.id()));
        assertThat(fights.joinFight(witness.id(), fightId, player.id().value()))
                .isEqualTo(FightUseCase.Joining.JOINED);
    }

    @Test
    void aFighterPointsACellToHisTeam() {
        int fightId = startWithTwoPlaces();
        fights.joinFight(witness.id(), fightId, player.id().value());

        fights.showCell(player.id(), 250);
        fights.showCell(player.id(), 100_000);

        FightNotification.CellPointed pointed = new FightNotification.CellPointed(player.id().value(), 250);
        assertThat(received(connection, FightNotification.CellPointed.class)).containsExactly(pointed);
        assertThat(received(witnessConnection, FightNotification.CellPointed.class)).containsExactly(pointed);
    }

    @Test
    void leavingThePlacementLeavesTheOthersFighting() {
        int fightId = startWithTwoPlaces();
        fights.joinFight(witness.id(), fightId, player.id().value());

        fights.flee(witness.id());

        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(fights.isFighting(player.id())).isTrue();
        assertThat(received(witnessConnection, FightNotification.FightLeft.class)).hasSize(1);
        assertThat(presence.find(witness.id()).orElseThrow().character().position())
                .isEqualTo(new MapPosition(ASTRUB, 400));
        assertThat(received(connection, MapNotification.PlayerDisappeared.class))
                .extracting(MapNotification.PlayerDisappeared::characterId).contains(witness.id());
    }

    @Test
    void abandoningAStartedFightSendsOnlyThatPlayerBackAndCostsHimTheRewards() {
        List<CharacterId> fought = new ArrayList<>();
        fights.onFightFought(fought::add);
        int fightId = startWithTwoPlaces();
        fights.joinFight(witness.id(), fightId, player.id().value());
        fights.setReady(player.id(), true);
        fights.setReady(witness.id(), true);

        fights.flee(witness.id());

        assertThat(fights.isFighting(witness.id())).isFalse();
        assertThat(fights.isFighting(player.id())).isTrue();
        assertThat(received(connection, FightNotification.FighterFled.class)).hasSize(1);
        assertThat(characters.findById(witness.id()).orElseThrow().position()).isEqualTo(new MapPosition(ASTRUB, 311));

        witnessConnection.received().clear();
        fights.winFight(player.id());
        assertThat(fought).as("once each").containsExactly(witness.id(), player.id());
        assertThat(received(witnessConnection, FightNotification.FightEnded.class)).isEmpty();
        FightNotification.FightEnded ended = received(connection, FightNotification.FightEnded.class).getFirst();
        assertThat(ended.results()).filteredOn(result -> result.fighter().id() == witness.id().value())
                .allMatch(result -> result.reward().experience() == 0);
    }

    @Test
    void aGuardianBringsTheTrialsOfTheAchievementsAndTheVictoryTellsThem() {
        List<Deed> deeds = new ArrayList<>();
        fights.onDeed((id, deed) -> deeds.add(deed));
        fights.onGuardianFought((monsterId, players) -> players.equals(Set.of(player.id())) && monsterId == 31
                ? Map.of(113, 7, 91, 8) : Map.of());
        startOnStoredPlaces();

        assertThat(received(connection, FightNotification.TrialShown.class))
                .extracting(FightNotification.TrialShown::challengeId, FightNotification.TrialShown::achievementId)
                .containsExactlyInAnyOrder(tuple(113, 7), tuple(91, 8));

        fights.winFight(player.id());

        assertThat(received(connection, FightNotification.ChallengeResolved.class))
                .extracting(FightNotification.ChallengeResolved::challengeId).contains(113, 91);
        assertThat(deeds).singleElement().isInstanceOfSatisfying(Deed.MonstersDefeated.class, victory -> {
            assertThat(victory.defeated()).containsExactly(Map.entry(31, 2));
            assertThat(victory.trials()).containsExactlyInAnyOrder(91, 113);
        });
    }

}
