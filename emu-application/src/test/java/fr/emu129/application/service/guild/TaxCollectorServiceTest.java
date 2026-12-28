package fr.emu129.application.service.guild;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryGuildRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTaxCollectorRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.in.guild.TaxCollectorGoods;
import fr.emu129.application.port.in.guild.TaxCollectorSheet;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Attack;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Defence;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Hiring;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase.Removal;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Defeats;
import fr.emu129.application.service.character.Energies;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.TaxCollectorChests;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.fight.TaxCollectorSieges;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildBoosts;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildLevels;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildRight;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Orientation;

/** Les percepteurs avec les vrais combats : pose, récolte, attaque et défense. */
class TaxCollectorServiceTest {

    /** Deux cartes de la même zone, une d'une autre, et une où l'on ne se bat pas. */
    private static final int FIELD = 7411;
    private static final int NEXT_FIELD = 7412;
    private static final int FOREST = 7413;
    private static final int TEMPLE = 7414;
    private static final int SAVE_POINT = 7415;
    private static final long PURSE = 100_000;
    private static final int LEVEL = 11;
    private static final long GUILD_EXPERIENCE = new GuildLevels(new FixedExperience().load()).floorOf(LEVEL);
    private static final ItemTemplate JELLY = new ItemTemplate(500, "Gelée", 15, ItemSuperType.RESOURCE, 1, 10, 1,
            List.of());
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2));

    private static final int LEADER = 0;
    private static final int MEMBER = 1;
    private static final int GUARD = 2;
    private static final int STRANGER = 3;
    private static final int RIVAL = 4;

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, clock);
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final MapPopulations populations = new MapPopulations(new InMemoryNpcRepository(), monsters,
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)), clock);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(JELLY);
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final InMemoryGuildRepository guilds = new InMemoryGuildRepository();
    private final GuildService guildService = new GuildService(presence, guilds, characters, inventories, maps,
            new FixedExperience(), id -> 20, Runnable::run, clock);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(SAVE_POINT, 311), character -> Optional.empty(),
            guildService::identityOf);
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final InMemoryCombatData combatData = new InMemoryCombatData()
            .save(31, List.of(new MonsterGradeStats(31, 1, 2, 12, 4, 2, 0, 1000,
                    new MonsterGradeStats.MonsterCharacteristics(0, 0, 0, 0, 0), Resistances.NONE, List.of())))
            .save(new MonsterLoot(31, 10, 10, List.of(new MonsterLoot.Drop(500, 100, 0, 1))));
    private final InMemorySpellbookRepository spellbooks = new InMemorySpellbookRepository();
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(spellbooks, new FixedBreeds()), inventories);
    private final FightService fights = new FightService(presence, maps, populations, combatData, monsters, inventories,
            spellbooks, lives, progressions,
            new Gifts(templates, inventories, new SplittableRandom(3)),
            new Defeats(new Energies(characters, presence), new SavePoints(characters, new MapPosition(SAVE_POINT, 311)),
                    characters, presence, Optional.empty()),
            new Allegiances(characters, presence, progressions, clock), scheduler, Optional.empty(), clock,
            new SplittableRandom(2));
    private final ExchangeService exchange = new ExchangeService(presence, maps, populations, templates, inventories,
            new InMemoryBankRepository(), new SplittableRandom(7));
    private final InMemoryTaxCollectorRepository repository = new InMemoryTaxCollectorRepository();
    private final TaxCollectorService collectors = new TaxCollectorService(presence, guilds, repository, maps,
            new GuildDirectory(guilds, characters, new FixedExperience(), Guild.DEFAULT_MIN_MEMBERS),
            new TaxCollectorChests(exchange, presence, repository, templates, inventories,
                    new SplittableRandom(8)), fights.sieges(), guildService, clock, new SplittableRandom(9));
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();
    private final GuildId guildId;

    TaxCollectorServiceTest() {
        maps.saveAll(List.of(map(FIELD, 101), map(NEXT_FIELD, 101), map(FOREST, 102), map(TEMPLE, 103),
                map(SAVE_POINT, 104)));
        for (int mapId : List.of(FIELD, NEXT_FIELD, FOREST)) {
            maps.placeFights(mapId, new FightPlaces(List.of(200, 201, 202), List.of(250, 251, 252)));
        }
        Guild guild = guilds.add(new GuildName("Les Bouftous"), new GuildEmblem(9, 255, 36, 0));
        guildId = guild.id();
        guilds.update(guild.withExperience(GUILD_EXPERIENCE).withSizeWaived(true)
                .withBoosts(GuildBoosts.NONE.improve(GuildCharacteristic.TAX_COLLECTORS, 20).orElseThrow()
                        .improve(GuildCharacteristic.TAX_COLLECTORS, 10).orElseThrow()));
        for (String name : List.of("Meneur", "Membre", "Garde", "Etranger", "Rival")) {
            players.add(characters.add(new CharacterDraft(new AccountId(players.size() + 1), new CharacterName(name),
                    Breed.IOP, Gender.MALE, new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(PURSE),
                    new MapPosition(FIELD, 100 + players.size()))));
            connections.add(new RecordingConnection());
        }
        guilds.addMember(guildId, GuildMember.leader(id(LEADER)));
        guilds.addMember(guildId, GuildMember.newcomer(id(MEMBER)));
        guilds.addMember(guildId, new GuildMember(id(GUARD), 5,
                GuildRights.granted(GuildRight.DEFENCE_PRIORITY.bit()), 0, 0));
        Guild rivals = guilds.add(new GuildName("Les Rivaux"), new GuildEmblem(1, 1, 1, 1));
        guilds.addMember(rivals.id(), GuildMember.leader(id(RIVAL)));
        for (int i = 0; i < players.size(); i++) {
            enterGame.enterGame(players.get(i), connections.get(i));
        }
        fights.sieges().reportTo(collectors);
        guildService.onDisbanded(collectors::dismissAll);
        forgetMessages();
    }

    private static GameMap map(int id, int subArea) {
        return new GameMap(id, "v", "", 15, 17, new MapCoordinates(id - FIELD, 2, subArea), "HhGaeaaaaa".repeat(479));
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private void goTo(int index, int mapId) {
        presence.place(presence.find(id(index)).orElseThrow().standingAt(new MapPosition(mapId, 300 + index),
                Orientation.SOUTH_EAST));
    }

    private MapPosition placeOf(int index) {
        return presence.find(id(index)).orElseThrow().character().position();
    }

    private void forgetMessages() {
        connections.forEach(connection -> connection.received().clear());
    }

    private <T extends GameNotification> List<T> received(int index, Class<T> type) {
        return connections.get(index).received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private <T extends GuildEvent> List<T> events(int index, Class<T> type) {
        return received(index, AllegianceNotification.GuildChanged.class).stream()
                .map(AllegianceNotification.GuildChanged::event).filter(type::isInstance).map(type::cast).toList();
    }

    private TaxCollector hire() {
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.HIRED);
        forgetMessages();
        return repository.onMap(FIELD).orElseThrow();
    }

    /** Un percepteur qui garde déjà de l'expérience, des kamas et trois gelées. */
    private TaxCollector hireWithGoods() {
        TaxCollector hired = hire();
        repository.updateGains(hired.id(), 50, 101);
        repository.itemsOf(hired.id()).add(JELLY, 3, List.of()).forEach(change -> repository.addItem(hired.id(),
                ((InventoryChange.Created) change).draft()));
        return repository.find(hired.id()).orElseThrow();
    }

    private long guildExperience() {
        return guilds.find(guildId).orElseThrow().experience() - GUILD_EXPERIENCE;
    }

    private long kamas(int index) {
        return inventories.kamasOf(id(index)).orElseThrow().amount();
    }

    private int jellies(int index) {
        return inventories.of(id(index)).items().stream().mapToInt(Item::quantity).sum();
    }

    // ------------------------------------------------------------------ poser

    @Test
    void aCollectorIsPaidForAndShownToTheMapAndTheGuild() {
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.HIRED);

        TaxCollector hired = repository.onMap(FIELD).orElseThrow();
        assertThat(kamas(LEADER)).isEqualTo(PURSE - Guild.hireCostAt(LEVEL));
        assertThat(hired.position()).isEqualTo(new MapPosition(FIELD, 100));
        assertThat(received(STRANGER, AllegianceNotification.TaxCollectorAppeared.class)).singleElement()
                .satisfies(shown -> assertThat(shown.level()).isEqualTo(LEVEL));
        assertThat(events(MEMBER, GuildEvent.TaxCollectorMoved.class)).singleElement()
                .satisfies(moved -> assertThat(moved.memberName()).isEqualTo("Meneur"));
        assertThat(events(STRANGER, GuildEvent.class)).isEmpty();
        assertThat(collectors.collectorsAround(id(STRANGER))).hasSize(1);
        assertThat(collectors.talkTo(id(STRANGER), hired.id().actorId())).hasValueSatisfying(told -> {
            assertThat(told.guildName()).isEqualTo("Les Bouftous");
            assertThat(told.taxCollectors()).isEqualTo(1);
        });
    }

    @Test
    void hiringIsRefusedWhereAndWhenItShouldBe() {
        assertThat(collectors.hire(id(STRANGER)).outcome()).as("no guild").isEqualTo(Hiring.Outcome.NOT_ALLOWED);
        assertThat(collectors.hire(id(MEMBER)).outcome()).as("no right").isEqualTo(Hiring.Outcome.NOT_ALLOWED);
        assertThat(collectors.hire(id(RIVAL)).outcome()).isEqualTo(Hiring.Outcome.GUILD_TOO_SMALL);
        goTo(LEADER, TEMPLE);
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.FORBIDDEN_MAP);
        goTo(LEADER, FIELD);
        hire();
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.MAP_TAKEN);
        goTo(LEADER, NEXT_FIELD);
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.AREA_TAKEN);
        goTo(LEADER, FOREST);
        inventories.setKamas(id(LEADER), new Kamas(5));
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.TOO_EXPENSIVE);
        guilds.update(guilds.find(guildId).orElseThrow().withBoosts(GuildBoosts.NONE));
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.MAXIMUM_REACHED);
    }

    @Test
    void theMapRestsAfterACollectorLeaves() {
        TaxCollector hired = hire();
        assertThat(collectors.remove(id(LEADER), hired.id().actorId())).isEqualTo(Removal.REMOVED);

        assertThat(received(STRANGER, MapNotification.InhabitantRemoved.class))
                .containsExactly(new MapNotification.InhabitantRemoved(hired.id().actorId()));
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.RESTING);
        clock.advance(Duration.ofMinutes(10L * LEVEL).plusSeconds(1));
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.HIRED);
    }

    @Test
    void onlyThoseAllowedRemoveACollector() {
        long actor = hireWithGoods().id().actorId();

        assertThat(collectors.remove(id(RIVAL), actor)).isEqualTo(Removal.NOT_YOURS);
        assertThat(collectors.remove(id(MEMBER), actor)).isEqualTo(Removal.NOT_ALLOWED);
        assertThat(collectors.remove(id(LEADER), actor - 1)).isEqualTo(Removal.BUSY);
        long before = kamas(LEADER);
        assertThat(collectors.remove(id(LEADER), actor)).isEqualTo(Removal.REMOVED);
        assertThat(kamas(LEADER) - before).isEqualTo(101);
        assertThat(jellies(LEADER)).isEqualTo(3);
        assertThat(guildExperience()).isEqualTo(50);
    }

    @Test
    void aDisbandedGuildLosesItsCollectors() {
        hire();
        guilds.removeMember(id(MEMBER));
        guilds.removeMember(id(GUARD));
        guildService.dismiss(id(LEADER), "Meneur");

        assertThat(repository.onMap(FIELD)).isEmpty();
        assertThat(received(STRANGER, MapNotification.InhabitantRemoved.class)).hasSize(1);
    }

    // ------------------------------------------------------------------ récolter

    private void winAgainstALarva(int index) {
        GameMap field = maps.findById(FIELD).orElseThrow();
        populations.addMonsterGroup(field, placeOf(index).cellId(), Orientation.SOUTH_WEST,
                List.of(new MonsterGroup.Member(LARVA, 2)), false);
        assertThat(fights.engageMonsters(id(index))).isTrue();
        fights.setReady(id(index), true);
        assertThat(fights.winFight(id(index))).isTrue();
    }

    @Test
    void hisShareOfAFightComesOnTopOfThePlayers() {
        TaxCollector hired = hire();
        winAgainstALarva(STRANGER);

        FightNotification.FightEnded ended = received(STRANGER, FightNotification.FightEnded.class).getFirst();
        FightNotification.FightResult harvest = ended.harvest().orElseThrow();
        assertThat(harvest.fighter().id()).isEqualTo(hired.id().actorId());
        assertThat(harvest.reward().kamas()).isEqualTo(10);
        assertThat(harvest.reward().items()).isEqualTo(Map.of(500, 1));
        assertThat(jellies(STRANGER)).as("the player keeps his own").isEqualTo(1);
        TaxCollector richer = repository.find(hired.id()).orElseThrow();
        assertThat(richer.kamas()).isEqualTo(10);
        assertThat(richer.experience()).isPositive().isEqualTo(harvest.reward().experience());
        assertThat(repository.itemsOf(hired.id()).items()).extracting(Item::quantity).containsExactly(1);
    }

    @Test
    void aFullCollectorTakesNoMoreItems() {
        TaxCollector hired = hire();
        int capacity = GuildCharacteristic.PODS.initial() / JELLY.weight();
        winAgainstALarva(STRANGER);
        repository.updateItemQuantity(repository.itemsOf(hired.id()).items().getFirst().id(), capacity);
        forgetMessages();
        winAgainstALarva(STRANGER);

        assertThat(received(STRANGER, FightNotification.FightEnded.class).getFirst().harvest().orElseThrow().reward()
                .items()).isEmpty();
        assertThat(repository.itemsOf(hired.id()).items()).extracting(Item::quantity).containsExactly(capacity);
    }

    @Test
    void emptyingACollectorSendsHimAwayAndFeedsTheGuild() {
        TaxCollector hired = hireWithGoods();
        assertThat(collectors.collect(id(MEMBER), hired.id().actorId())).as("no right").isEmpty();
        TaxCollectorGoods goods = collectors.collect(id(LEADER), hired.id().actorId()).orElseThrow();
        assertThat(goods.kamas()).isEqualTo(101);
        assertThat(collectors.attack(id(STRANGER), hired.id().actorId())).isEqualTo(Attack.BEING_COLLECTED);

        long before = kamas(LEADER);
        assertThat(collectors.withdrawItem(id(LEADER), goods.items().getFirst().id().value(), 2)).isTrue();
        assertThat(collectors.withdrawKamas(id(LEADER), 1_000)).isTrue();
        assertThat(jellies(LEADER)).isEqualTo(2);
        assertThat(kamas(LEADER) - before).isEqualTo(101);
        assertThat(repository.find(hired.id())).as("until the window closes").isPresent();

        assertThat(collectors.closeCollection(id(LEADER))).isTrue();
        assertThat(repository.find(hired.id())).isEmpty();
        assertThat(guildExperience()).isEqualTo(50);
        assertThat(events(MEMBER, GuildEvent.TaxCollectorCollected.class)).singleElement().satisfies(told -> {
            assertThat(told.items()).isEqualTo(Map.of(500, 2));
            assertThat(told.kamas()).isEqualTo(101);
        });
        assertThat(collectors.closeCollection(id(LEADER))).isFalse();
        assertThat(collectors.withdrawKamas(id(LEADER), 1)).isFalse();
    }

    @Test
    void aLookAtTheGoodsChangesNothing() {
        TaxCollector hired = hireWithGoods();
        assertThat(collectors.collect(id(LEADER), hired.id().actorId())).isPresent();
        collectors.leaveGame(id(LEADER));

        assertThat(repository.find(hired.id())).contains(hired);
        assertThat(collectors.attack(id(STRANGER), hired.id().actorId())).isEqualTo(Attack.STARTED);
    }

    // ------------------------------------------------------------------ attaquer et défendre

    private TaxCollector attacked() {
        TaxCollector hired = hireWithGoods();
        assertThat(collectors.watch(id(MEMBER))).isPresent();
        assertThat(collectors.attack(id(STRANGER), hired.id().actorId())).isEqualTo(Attack.STARTED);
        return hired;
    }

    @Test
    void anAttackLeavesTheGuildTimeToCome() {
        TaxCollector hired = attacked();

        assertThat(fights.isFighting(id(STRANGER))).isTrue();
        assertThat(events(LEADER, GuildEvent.TaxCollectorAlert.class)).extracting(GuildEvent.TaxCollectorAlert::fate)
                .containsExactly(GuildEvent.TaxCollectorAlert.Fate.ATTACKED);
        assertThat(events(LEADER, GuildEvent.TaxCollectorListed.class)).as("his tab is closed").isEmpty();
        assertThat(events(MEMBER, GuildEvent.TaxCollectorListed.class)).singleElement().satisfies(listed -> {
            assertThat(listed.sheet().state()).isEqualTo(TaxCollectorSheet.State.ATTACKED);
            assertThat(listed.sheet().attackers()).extracting(PlayerCharacter::id).containsExactly(id(STRANGER));
        });
        assertThat(collectors.collectorsAround(id(MEMBER))).isEmpty();
        fights.setReady(id(STRANGER), true);
        assertThat(received(STRANGER, FightNotification.FightStarted.class)).as("defenders may come").isEmpty();

        assertThat(collectors.attack(id(RIVAL), hired.id().actorId())).isEqualTo(Attack.REFUSED);
        assertThat(collectors.collect(id(LEADER), hired.id().actorId())).isEmpty();
        assertThat(collectors.remove(id(LEADER), hired.id().actorId())).isEqualTo(Removal.BUSY);

        scheduler.runNext();
        assertThat(received(STRANGER, FightNotification.FightStarted.class)).as("nobody came").hasSize(1);
        assertThat(collectors.watch(id(MEMBER)).orElseThrow().collectors()).singleElement().satisfies(sheet ->
                assertThat(sheet.state()).isEqualTo(TaxCollectorSheet.State.FIGHTING));
        assertThat(collectors.defend(id(MEMBER), hired.id().value(), Optional.empty())).isEqualTo(Defence.REFUSED);
    }

    @Test
    void aGuildDoesNotAttackItsOwnCollector() {
        TaxCollector hired = hire();

        assertThat(collectors.attack(id(MEMBER), hired.id().actorId())).isEqualTo(Attack.REFUSED);
        goTo(STRANGER, FOREST);
        assertThat(collectors.attack(id(STRANGER), hired.id().actorId())).isEqualTo(Attack.REFUSED);
    }

    @Test
    void strangersJoinTheAttackButNotTheGuild() {
        attacked();
        long team = received(MEMBER, FightFlagNotification.FightFlagShown.class).getFirst().flags().getFirst().leaderId();
        int fight = received(MEMBER, FightFlagNotification.FightFlagShown.class).getFirst().fightId();

        assertThat(fights.joinFight(id(MEMBER), fight, team))
                .isEqualTo(FightUseCase.Joining.REFUSED);
        assertThat(fights.joinFight(id(RIVAL), fight, team))
                .isEqualTo(FightUseCase.Joining.JOINED);
        assertThat(events(MEMBER, GuildEvent.AttackerJoined.class)).hasSize(1);
        fights.flee(id(RIVAL));
        assertThat(events(MEMBER, GuildEvent.AttackerGone.class)).hasSize(1);
        assertThat(fights.isFighting(id(STRANGER))).isTrue();
    }

    @Test
    void defendersAreBroughtToTheFightAndSentHome() {
        TaxCollector hired = attacked();
        goTo(LEADER, FOREST);
        MapPosition home = placeOf(LEADER);
        assertThat(collectors.defend(id(STRANGER), hired.id().value(), Optional.empty())).isEqualTo(Defence.REFUSED);
        assertThat(collectors.defend(id(LEADER), hired.id().value(), Optional.empty())).isEqualTo(Defence.ENROLLED);
        assertThat(collectors.defend(id(LEADER), hired.id().value(), Optional.empty())).isEqualTo(Defence.BUSY);
        assertThat(events(MEMBER, GuildEvent.DefenderEnrolled.class)).hasSize(1);
        assertThat(fights.isFighting(id(LEADER))).as("still at home").isFalse();

        scheduler.runNext();
        assertThat(fights.isFighting(id(LEADER))).isTrue();
        assertThat(placeOf(LEADER).mapId()).isEqualTo(FIELD);
        assertThat(received(LEADER, MapNotification.TeleportedAway.class)).hasSize(1);
        assertThat(received(LEADER, FightNotification.FightJoined.class).getFirst()).satisfies(joined -> {
            assertThat(joined.team()).isEqualTo(FightTeam.DEFENDERS);
            assertThat(joined.placementMillis())
                    .isEqualTo((int) TaxCollectorSieges.DEFENCE_PLACEMENT_TIME.toMillis());
        });
        assertThat(received(STRANGER, FightNotification.FightStarted.class)).isEmpty();
        scheduler.runLatest();
        assertThat(received(STRANGER, FightNotification.FightStarted.class)).hasSize(1);

        assertThat(fights.winFight(id(LEADER))).isTrue();
        assertThat(placeOf(LEADER)).isEqualTo(home);
        assertThat(placeOf(STRANGER).mapId()).as("a lost fight").isEqualTo(SAVE_POINT);
        assertThat(repository.find(hired.id())).contains(hired);
        assertThat(events(LEADER, GuildEvent.TaxCollectorAlert.class).getLast().fate())
                .isEqualTo(GuildEvent.TaxCollectorAlert.Fate.SURVIVED);
        assertThat(collectors.collectorsAround(id(MEMBER))).hasSize(1);
        assertThat(collectors.collect(id(LEADER), hired.id().actorId())).as("he is back in the forest").isEmpty();
    }

    @Test
    void aPriorityDefenderTakesTheSeatOfAnother() {
        TaxCollector hired = attacked();
        long target = hired.id().value();
        assertThat(collectors.defend(id(LEADER), target, Optional.empty())).isEqualTo(Defence.ENROLLED);
        assertThat(collectors.defend(id(MEMBER), target, Optional.empty())).isEqualTo(Defence.ENROLLED);
        assertThat(collectors.defend(id(GUARD), target, Optional.empty())).as("full").isEqualTo(Defence.REFUSED);
        assertThat(collectors.defend(id(GUARD), target, Optional.of(id(MEMBER)))).isEqualTo(Defence.ENROLLED);
        assertThat(events(MEMBER, GuildEvent.DefenderGone.class)).containsExactly(
                new GuildEvent.DefenderGone(hired.id(), id(MEMBER)));
        collectors.stopDefending(id(GUARD));
        assertThat(collectors.defend(id(MEMBER), target, Optional.empty())).isEqualTo(Defence.ENROLLED);
        collectors.leaveGame(id(MEMBER));

        scheduler.runNext();
        assertThat(fights.isFighting(id(LEADER))).isTrue();
        assertThat(fights.isFighting(id(MEMBER))).isFalse();
        assertThat(fights.isFighting(id(GUARD))).isFalse();
    }

    @Test
    void theAttackersShareWhatADeadCollectorKept() {
        TaxCollector hired = attacked();
        FightFlagNotification.FightFlagShown flags = received(MEMBER, FightFlagNotification.FightFlagShown.class).getFirst();
        assertThat(fights.joinFight(id(RIVAL), flags.fightId(), flags.flags().getFirst().leaderId()))
                .isEqualTo(FightUseCase.Joining.JOINED);
        scheduler.runNext();
        forgetMessages();
        assertThat(fights.winFight(id(STRANGER))).isTrue();

        assertThat(repository.find(hired.id())).isEmpty();
        assertThat(kamas(STRANGER) + kamas(RIVAL)).isEqualTo(2 * PURSE + 101);
        assertThat(jellies(STRANGER) + jellies(RIVAL)).isEqualTo(3);
        assertThat(guildExperience()).isZero();
        assertThat(guilds.find(guilds.guildOf(id(RIVAL)).orElseThrow()).orElseThrow().experience())
                .as("his half for his guild").isEqualTo(25);
        assertThat(events(LEADER, GuildEvent.TaxCollectorAlert.class)).extracting(GuildEvent.TaxCollectorAlert::fate)
                .containsExactly(GuildEvent.TaxCollectorAlert.Fate.DIED);
        assertThat(events(MEMBER, GuildEvent.TaxCollectorUnlisted.class)).hasSize(1);
        assertThat(collectors.hire(id(LEADER)).outcome()).isEqualTo(Hiring.Outcome.RESTING);
    }

    @Test
    void anAttackerWhoLeavesGivesUpTheFight() {
        TaxCollector hired = attacked();
        fights.disconnect(id(STRANGER));

        assertThat(fights.isFighting(id(STRANGER))).isFalse();
        assertThat(repository.find(hired.id())).contains(hired);
        assertThat(collectors.collectorsAround(id(MEMBER))).hasSize(1);
        assertThat(collectors.attack(id(RIVAL), hired.id().actorId())).isEqualTo(Attack.STARTED);
    }
}
