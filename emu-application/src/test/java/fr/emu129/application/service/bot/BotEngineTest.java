package fr.emu129.application.service.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBotAnomalies;
import fr.emu129.application.fake.InMemoryBotSettings;
import fr.emu129.application.fake.InMemoryBots;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryDungeonRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.InMemoryZaapRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.bot.BotStatus;
import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.out.BotLog;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotActivity;
import fr.emu129.domain.bot.BotAnomaly;
import fr.emu129.domain.bot.BotGrowth;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotPace;
import fr.emu129.domain.bot.BotPopulation;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotStallMode;
import fr.emu129.domain.bot.BotTalk;
import fr.emu129.domain.bot.BotTopic;
import fr.emu129.domain.bot.BotTower;
import fr.emu129.domain.bot.BotWatch;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LevelGains;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.DungeonRoom;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.Zaap;

class BotEngineTest {

    private static final int ASTRUB_ZAAP = 1;
    private static final int NEXT_DOOR = 2;
    private static final int HOUSE = 3;
    private static final int OTHER_AREA = 4;
    private static final int EAST_EDGE = 246;
    private static final int WEST_EDGE = 232;
    private static final String WALKABLE = "HhGaeaaaaa";
    private static final String WALL = "Hhaaeaaaaa";
    private static final BotGrowth GEARED = new BotGrowth(true, 100, true);
    private static final BotWatch WATCHED = new BotWatch(true, 200, false, 5);

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryTeleporters teleporters = new InMemoryTeleporters();
    private final InMemoryZaapRepository zaaps = new InMemoryZaapRepository();
    private final InMemoryDungeonRepository dungeons = new InMemoryDungeonRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository players = new InMemoryCharacterRepository();
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates();
    private final InMemoryBotSettings saved = new InMemoryBotSettings();
    private final InMemoryBots population = new InMemoryBots();
    private final BotRoster roster = new BotRoster(population);
    private final BotAwareCharacterRepository characters = new BotAwareCharacterRepository(players, roster);
    private final BotSettingsStore store = new BotSettingsStore(saved);
    private final Set<CharacterId> party = new HashSet<>();
    private final List<String> refused = new ArrayList<>();
    private final List<String> logged = new ArrayList<>();
    private final List<BotBusiness.Offer> offers = new ArrayList<>();
    private final List<SpeakCommand> said = new ArrayList<>();
    private final List<BotHabits> marketHabits = new ArrayList<>();
    private final List<CharacterId> marketVisits = new ArrayList<>();
    private final List<CharacterId> unpacked = new ArrayList<>();
    private final BotBusiness business = new BotBusiness() {
        @Override
        public void unpack(CharacterId bot) {
            assertThat(presence.find(bot)).isPresent();
            unpacked.add(bot);
        }

        @Override
        public void visitMarket(CharacterId bot, BotHabits habits, Instant now) {
            marketVisits.add(bot);
            marketHabits.add(habits);
        }

        @Override
        public List<Offer> offersOf(CharacterId bot) {
            return offers;
        }

        @Override
        public int purchasesToday(Instant now) {
            return 12;
        }
    };
    private final List<BotLabour.Spot> work = new ArrayList<>();
    private final List<BotLabour.Spot> harvested = new ArrayList<>();
    private final BotLabour labour = new BotLabour() {
        @Override
        public void learnTrade(CharacterId bot, Collection<Integer> reachable) {
            assertThat(reachable).containsExactlyInAnyOrder(ASTRUB_ZAAP, NEXT_DOOR);
        }

        @Override
        public List<Spot> workAround(OnlinePlayer bot) {
            return bot.mapId() == NEXT_DOOR ? work : List.of();
        }

        @Override
        public Duration harvest(CharacterId bot, Spot spot) {
            OnlinePlayer worker = presence.find(bot).orElseThrow();
            assertThat(MapLayout.of(maps.findById(NEXT_DOOR).orElseThrow()).areNeighbours(worker.cellId(), spot.cellId()))
                    .as("it stands next to it").isTrue();
            harvested.add(spot);
            return Duration.ofMinutes(4);
        }
    };
    private final Map<CharacterId, MapPosition> stands = new HashMap<>();
    private final List<CharacterId> shown = new ArrayList<>();
    private boolean loaded;
    private final BotStalls stalls = new BotStalls() {
        @Override
        public boolean hasGoods(CharacterId bot) {
            return loaded;
        }

        @Override
        public boolean hasRoomOn(int mapId) {
            return stands.size() < 2;
        }

        @Override
        public boolean open(CharacterId bot, Instant now) {
            stands.put(bot, presence.find(bot).orElseThrow().character().position());
            return true;
        }

        @Override
        public void show(CharacterId bot) {
            assertThat(presence.find(bot)).as("he left the map first").isEmpty();
            shown.add(bot);
        }

        @Override
        public boolean isOpen(CharacterId bot) {
            return stands.containsKey(bot);
        }

        @Override
        public void close(CharacterId bot) {
            stands.remove(bot);
        }
    };
    private final ScriptedCombats combats = new ScriptedCombats();
    private final RecordingConnection witness = new RecordingConnection();
    private final BotAnomalies anomalies = new BotAnomalies(new InMemoryBotAnomalies());
    private final List<BotInspector.Finding> findings = new ArrayList<>();
    private final BotWatchman watchman = new BotWatchman(presence, bot -> findings, anomalies, new InMemoryCombatData(),
            clock);
    private BotTower tower;
    private MapPopulations populations;
    private BotEngine engine;
    private ManageBotsService bots;

    @BeforeEach
    void prepareWorld() {
        place(ASTRUB_ZAAP, 0, BotZone.ASTRUB.areaId());
        place(NEXT_DOOR, 1, BotZone.ASTRUB.areaId());
        place(HOUSE, 0, BotZone.ASTRUB.areaId());
        place(OTHER_AREA, 2, BotZone.AMAKNA.areaId());
        link(ASTRUB_ZAAP, EAST_EDGE, NEXT_DOOR, WEST_EDGE + 1);
        link(NEXT_DOOR, WEST_EDGE, ASTRUB_ZAAP, EAST_EDGE - 1);
        link(ASTRUB_ZAAP, 100, HOUSE, 100);
        link(NEXT_DOOR, EAST_EDGE, OTHER_AREA, WEST_EDGE + 1);
        zaaps.saveAll(List.of(new Zaap(new MapPosition(ASTRUB_ZAAP, 200))));
        templates.save(piece(10, ItemSuperType.HAT, 5), piece(11, ItemSuperType.CAPE, 5), piece(12, ItemSuperType.BELT, 5),
                piece(20, ItemSuperType.HAT, 150), piece(21, ItemSuperType.CAPE, 150),
                piece(22, ItemSuperType.BELT, 150));
        templates.saveSet(new ItemSet(1, "Bouftou", List.of(10, 11, 12)));
        templates.saveSet(new ItemSet(2, "Minotot", List.of(20, 21, 22)));
        populations = new MapPopulations(new InMemoryNpcRepository(), new InMemoryMonsterRepository(),
                teleporters, new MapPopulator(new SplittableRandom(1)), clock);
        BotRelations relations = new BotRelations() {
            @Override
            public void refuseInvitations(CharacterId bot) {
                refused.add("invitation");
            }

            @Override
            public void refuseChallenge(CharacterId bot, CharacterId challenger) {
                refused.add("challenge of " + challenger.value());
            }

            @Override
            public void joinParty(CharacterId bot) {
                party.add(bot);
            }

            @Override
            public void leaveParty(CharacterId bot) {
                party.remove(bot);
            }

            @Override
            public boolean areTogether(CharacterId bot, CharacterId player) {
                return player.equals(CALLER) && party.contains(bot);
            }
        };
        BotLog log = new BotLog() {
            @Override
            public void started(int target) {
                logged.add("started " + target);
            }

            @Override
            public void stopped(int removed) {
                logged.add("stopped " + removed);
            }

            @Override
            public void failed(String botName, RuntimeException failure) {
                throw failure;
            }

            @Override
            public void reportFailed(RuntimeException failure) {
                throw failure;
            }
        };
        engine = new BotEngine(store, new BotWorld(presence, maps, teleporters, zaaps, dungeons, populations, characters,
                () -> Optional.ofNullable(tower)), roster,
                new BotFactory(roster, characters, new FixedBreeds(), new FixedExperience(), templates,
                        new SplittableRandom(5)), relations, combats, labour, business, stalls,
                new BotChatter(command -> {
                    said.add(command);
                    return new SpeakResult.Sent(1);
                }, presence, business, new SplittableRandom(3)), watchman, log, clock, new SplittableRandom(7));
        bots = new ManageBotsService(store, engine);
    }

    private void place(int mapId, int x, int areaId) {
        maps.saveAll(List.of(new GameMap(mapId, "v", "", 15, 17, new MapCoordinates(x, 0, 0), WALKABLE.repeat(479))));
        maps.moveToArea(mapId, areaId);
    }

    private void link(int from, int cell, int to, int arrival) {
        teleporters.save(new Teleporter(new MapPosition(from, cell), new MapPosition(to, arrival), List.of()));
    }

    private static ItemTemplate piece(int id, ItemSuperType type, int level) {
        return new ItemTemplate(id, "Pièce " + id, type.id(), type, level, 1, 1, List.of());
    }

    private static BotSettings asking(int count) {
        return new BotSettings(true, new BotPopulation(BotPopulation.Mode.FIXED, count, 0, 300, BotPopulation.allDay()),
                Map.of(BotZone.ASTRUB, 100), Map.of(BotActivity.STROLL, 100), 10, 40, EnumSet.of(Breed.CRA, Breed.IOP),
                false, BotHabits.DEFAULT);
    }

    private OnlinePlayer enter(long id, String name, int mapId) {
        PlayerCharacter character = new CharacterDraft(new AccountId(id), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(mapId, 311))
                .withId(new CharacterId(id));
        OnlinePlayer player = new OnlinePlayer(character, Orientation.DEFAULT, witness, false);
        presence.place(player);
        return player;
    }

    private void live(Duration duration) {
        for (long tick = 0; tick < duration.toMillis() / 500; tick++) {
            clock.advance(Duration.ofMillis(500));
            engine.tick();
        }
    }

    private List<OnlinePlayer> online() {
        return presence.all().stream().filter(player -> player.character().id().isBot()).toList();
    }

    @Test
    void nobodyComesUntilTheAdministratorAsks() {
        live(Duration.ofMinutes(5));
        assertThat(online()).isEmpty();
        assertThat(logged).isEmpty();
    }

    private void talking(int messagesPerHour, Map<BotTopic, List<String>> phrases) {
        BotSettings some = asking(20);
        assertThat(bots.change(new BotSettings(true, some.population(), some.zones(), Map.of(BotActivity.CHAT, 1),
                10, 40, some.breeds(), false, BotHabits.DEFAULT.talking(new BotTalk(messagesPerHour, phrases))))).isEmpty();
    }

    @Test
    void theyTalkToThoseWhoCanReadAndNeverTooMuch() {
        talking(30, BotTalk.DEFAULT.phrases());
        live(Duration.ofMinutes(30));
        assertThat(said).as("nobody to read them").isEmpty();

        enter(1, "Temoin", ASTRUB_ZAAP);
        live(Duration.ofHours(3));
        assertThat(said).hasSizeBetween(30, 90).allMatch(command -> command.speaker().isBot())
                .noneMatch(command -> command.text().contains("{"));
        assertThat(said).extracting(SpeakCommand::channel).as("nothing on sale, nothing to advertise")
                .containsOnly(ChatChannel.MAP, ChatChannel.RECRUITMENT);

        said.clear();
        offers.add(new BotBusiness.Offer("10 Bois de Frêne", 120));
        live(Duration.ofHours(3));
        assertThat(said).filteredOn(command -> command.channel() == ChatChannel.TRADE).isNotEmpty()
                .allMatch(command -> command.text().contains("10 Bois de Frêne"));

        talking(0, BotTalk.DEFAULT.phrases());
        live(Duration.ofMinutes(1));
        said.clear();
        live(Duration.ofHours(2));
        assertThat(said).isEmpty();
    }

    @Test
    void aBotAnswersAPrivateMessageOnceAndNeverWritesFirst() {
        OnlinePlayer player = enter(1, "Temoin", ASTRUB_ZAAP);
        talking(1, Map.of(BotTopic.REPLY, List.of("Occupé, niveau {level}")));
        live(Duration.ofMinutes(5));
        assertThat(said).isEmpty();

        OnlinePlayer bot = online().getFirst();
        ChatNotification whisper = new ChatNotification.ChatMessageReceived(ChatChannel.PRIVATE, player.character(),
                new ChatText("salut"), "");
        bot.connection().notify(whisper);
        live(Duration.ofSeconds(2));
        assertThat(said).as("it takes time to type").isEmpty();
        live(Duration.ofSeconds(10));
        bot.connection().notify(whisper);
        live(Duration.ofSeconds(20));
        assertThat(said).containsExactly(SpeakCommand.whisper(bot.character().id(), "Temoin",
                "Occupé, niveau " + bot.character().level().value(), ""));

        online().getLast().connection().notify(new ChatNotification.ChatMessageReceived(ChatChannel.PRIVATE,
                bot.character(), new ChatText("salut"), ""));
        live(Duration.ofSeconds(20));
        assertThat(said).as("bots do not chat together").hasSize(1);
    }

    @Test
    void merchantsKeepTheirLootAndStandInTown() {
        BotSettings some = asking(4);
        BotSettings merchants = new BotSettings(true, some.population(), some.zones(), Map.of(BotActivity.MERCHANT, 1),
                10, 40, some.breeds(), false, BotHabits.DEFAULT);
        assertThat(bots.change(merchants)).isEmpty();
        live(Duration.ofMinutes(15));
        assertThat(shown).as("nothing to sell yet").isEmpty();

        loaded = true;
        live(Duration.ofMinutes(6));
        assertThat(stands).hasSize(2);
        assertThat(shown).containsAll(stands.keySet());
        assertThat(online()).as("they are no longer among the players").extracting(bot -> bot.character().id())
                .doesNotContainAnyElementsOf(stands.keySet());
        assertThat(bots.status().bots()).hasSize(4);
        assertThat(marketHabits).isNotEmpty().noneMatch(BotHabits::selling);

        CharacterId evicted = stands.keySet().iterator().next();
        stands.remove(evicted);
        live(Duration.ofSeconds(1));
        assertThat(bots.status().bots()).extracting(bot -> bot.character().id()).doesNotContain(evicted);

        bots.change(new BotSettings(true, merchants.population(), merchants.zones(), merchants.activities(), 10, 40,
                merchants.breeds(), false, BotHabits.DEFAULT.keeping(BotStallMode.OFF)));
        live(Duration.ofSeconds(1));
        assertThat(stands).isEmpty();
    }

    @Test
    void theyArriveLittleByLittleThenAllLeaveAtOnce() {
        enter(1, "Temoin", ASTRUB_ZAAP);
        assertThat(bots.change(asking(20))).isEmpty();
        live(Duration.ofSeconds(20));
        assertThat(online()).hasSizeBetween(1, 10);
        live(Duration.ofMinutes(10));
        assertThat(online()).hasSizeBetween(18, 20);
        assertThat(players.countByAccounts()).as("nothing reaches the players' save").isEmpty();

        BotStatus status = bots.status();
        assertThat(status.target()).isEqualTo(20);
        assertThat(status.realPlayers()).isEqualTo(1);
        assertThat(status.byZone()).containsOnlyKeys(BotZone.ASTRUB);

        assertThat(bots.switchTo(false)).isEmpty();
        assertThat(online()).isEmpty();
        assertThat(logged.getFirst()).isEqualTo("started 20");
        assertThat(logged.getLast()).startsWith("stopped ");
        Set<CharacterId> visible = new HashSet<>();
        witness.received().forEach(message -> {
            if (message instanceof MapNotification.PlayerAppeared appeared) {
                assertThat(visible.add(appeared.actor().character().id())).as("appears only once").isTrue();
            } else if (message instanceof MapNotification.PlayerDisappeared gone) {
                assertThat(visible.remove(gone.characterId())).as("was there").isTrue();
            }
        });
        assertThat(visible).isEmpty();
    }

    @Test
    void theyLookLikePlayersOfTheirLevel() {
        players.add(new CharacterDraft(new AccountId(1), new CharacterName("Connu"), Breed.IOP, Gender.MALE, new Level(1),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(ASTRUB_ZAAP, 311)));
        bots.change(asking(60).growing(GEARED));
        live(Duration.ofMinutes(10));
        assertThat(online()).hasSizeGreaterThan(50).allSatisfy(bot -> {
            PlayerCharacter character = bot.character();
            assertThat(character.level().value()).isBetween(10, 40);
            assertThat(character.breed()).isIn(Breed.CRA, Breed.IOP);
            assertThat(characters.findById(character.id())).isPresent();
            assertThat(characters.existsByName(character.name())).isTrue();
            BotProfile profile = roster.find(character.id()).orElseThrow();
            assertThat(profile.inventory().items()).allSatisfy(item -> assertThat(item.template().level()).isEqualTo(5));
            assertThat(profile.spellbook().find(FixedBreeds.EPEE_DIVINE)).isPresent();
            assertThat(profile.spellbook().find(FixedBreeds.PRESSION).orElseThrow().level()).isEqualTo(5);
        });
        assertThat(online().stream().map(bot -> bot.character().name()).distinct()).hasSameSizeAs(online());
        assertThat(online()).anySatisfy(bot -> assertThat(roster.find(bot.character().id()).orElseThrow().inventory()
                .equippedIn(EquipmentSlot.HAT)).isPresent());
    }

    @Test
    void theyAlsoLiveWhereNoZaapLeads() {
        int gate = BotZone.MINOTOROR.gates().getFirst();
        int beach = gate + 1;
        place(gate, 10, BotZone.MINOTOROR.areaId());
        place(beach, 11, BotZone.MINOTOROR.areaId());
        link(gate, EAST_EDGE, beach, WEST_EDGE + 1);
        link(beach, WEST_EDGE, gate, EAST_EDGE - 1);
        BotSettings asked = asking(10);
        bots.change(new BotSettings(true, asked.population(), Map.of(BotZone.MINOTOROR, 1), asked.activities(), 20, 20,
                asked.breeds(), false, BotHabits.DEFAULT));
        live(Duration.ofMinutes(5));
        assertThat(online()).isNotEmpty().extracting(OnlinePlayer::mapId).isSubsetOf(gate, beach);
    }

    @Test
    void theyWalkFromMapToMapButNeverThroughDoorsNorOutOfTheirZone() {
        enter(1, "Temoin", ASTRUB_ZAAP);
        bots.change(asking(15));
        Set<Integer> visited = new HashSet<>();
        Set<Integer> stops = new HashSet<>();
        for (int minute = 0; minute < 40; minute++) {
            live(Duration.ofMinutes(1));
            online().forEach(bot -> {
                visited.add(bot.mapId());
                if (bot.movement().isEmpty()) {
                    stops.add(bot.cellId());
                }
            });
        }
        assertThat(visited).containsExactlyInAnyOrder(ASTRUB_ZAAP, NEXT_DOOR);
        assertThat(stops).as("never on a door").doesNotContain(100);
        assertThat(witness.received()).hasAtLeastOneElementOfType(MapNotification.PlayerMoving.class)
                .hasAtLeastOneElementOfType(ChatNotification.EmotePlayed.class);
        assertThat(witness.received()).filteredOn(MapNotification.PlayerMoving.class::isInstance)
                .allSatisfy(moving -> assertThat(((MapNotification.PlayerMoving) moving).path().cells(
                        MapLayout.of(maps.findById(ASTRUB_ZAAP).orElseThrow())))
                        .doesNotContain(100));
    }

    @Test
    void theSameOnesComeBackThenTakeTurns() {
        bots.change(asking(10));
        live(Duration.ofHours(6));
        assertThat(bots.status().population()).as("twice as many as there are places").isEqualTo(20);
        assertThat(online()).hasSizeBetween(8, 10);
        CharacterId rich = online().getFirst().character().id();
        characters.updateKamas(rich, new Kamas(5000));
        bots.switchTo(false);
        assertThat(population.findAll()).hasSize(20);
        assertThat(characters.existsByName(roster.find(rich).orElseThrow().character().name())).as("still taken").isTrue();

        bots.switchTo(true);
        Set<CharacterId> seen = new HashSet<>();
        for (int hour = 0; hour < 6; hour++) {
            live(Duration.ofHours(1));
            online().forEach(bot -> seen.add(bot.character().id()));
        }
        assertThat(seen).hasSizeGreaterThan(12).contains(rich);
        assertThat(population.findAll()).hasSize(20);
        assertThat(roster.find(rich).orElseThrow().character().kamas().amount()).isEqualTo(5000);
    }

    @Test
    void nothingTheyAreGivenAtFirstCanBeSold() {
        bots.change(asking(10).growing(GEARED));
        live(Duration.ofMinutes(5));
        assertThat(roster.all()).isNotEmpty().allSatisfy(bot -> {
            assertThat(bot.character().kamas()).isEqualTo(Kamas.ZERO);
            assertThat(bot.inventory().items()).isNotEmpty().allMatch(Item::isBound);
        });
    }

    @Test
    void theyArriveWithNothingAndWhatWasGivenIsTakenBack() {
        bots.change(asking(10));
        live(Duration.ofMinutes(5));
        assertThat(roster.all()).isNotEmpty().allSatisfy(bot -> assertThat(bot.inventory().items()).isEmpty());
        assertThat(unpacked).as("they look into their bag as they arrive").hasSameSizeAs(roster.all());

        bots.switchTo(false);
        BotProfile owner = roster.all().iterator().next();
        ItemTemplate hat = piece(30, ItemSuperType.HAT, 3);
        Item found = new Item(roster.newItemId(), hat, 1, Optional.of(EquipmentSlot.HAT), List.of());
        roster.give(owner.character().id(), found);
        roster.give(owner.character().id(), new Item(roster.newItemId(), piece(31, ItemSuperType.CAPE, 3), 1,
                Optional.of(EquipmentSlot.CAPE), BotWardrobe.bound(List.of())));
        bots.switchTo(true);
        live(Duration.ofHours(4));
        assertThat(roster.find(owner.character().id()).orElseThrow().inventory().items()).containsExactly(found);
    }

    @Test
    void theAdministratorCanStartOverWithNewOnes() {
        bots.change(asking(5));
        live(Duration.ofMinutes(5));
        Set<CharacterName> known = roster.all().stream().map(bot -> bot.character().name()).collect(Collectors.toSet());
        bots.renew();
        assertThat(online()).isEmpty();
        assertThat(population.findAll()).isEmpty();
        live(Duration.ofMinutes(5));
        assertThat(online()).isNotEmpty().noneMatch(bot -> known.contains(bot.character().name()));
    }

    private static BotSettings fighting(int count, int helpPercent) {
        BotSettings asked = asking(count);
        return new BotSettings(true, asked.population(), asked.zones(), Map.of(BotActivity.FIGHT, 100), asked.minLevel(),
                asked.maxLevel(), asked.breeds(), false, BotHabits.DEFAULT.helping(helpPercent));
    }

    private MonsterGroup monsters(int monsterId, int... levels) {
        MonsterTemplate monster = new MonsterTemplate(monsterId, "Monstre " + monsterId, 1, "-1,-1,-1",
                Arrays.stream(levels).boxed().toList());
        return populations.addMonsterGroup(maps.findById(NEXT_DOOR).orElseThrow(), 150, Orientation.SOUTH_WEST,
                Arrays.stream(levels).mapToObj(level -> new MonsterGroup.Member(monster, level)).toList(), false);
    }

    private void place(CharacterId bot, boolean fighting) {
        presence.place(presence.find(bot).orElseThrow().inFight(fighting));
    }

    @Test
    void theyAttackMonstersOfTheirLevelAndLetPlayersJoin() {
        combats.onFight = bot -> place(bot, true);
        monsters(31, 5);
        bots.change(fighting(1, 0));
        live(Duration.ofMinutes(20));
        assertThat(combats.engaged).as("it waits for the end of its first fight").hasSize(1);
        assertThat(combats.ready).as("says so only once").containsExactlyElementsOf(combats.engaged);

        CharacterId bot = combats.engaged.getFirst();
        combats.health.put(bot, 30);
        place(bot, false);
        live(Duration.ofSeconds(30));
        assertThat(combats.recovered).as("it sits for a while").isEmpty();
        live(Duration.ofMinutes(5));
        assertThat(combats.recovered).contains(bot);
    }

    /** Le groupe se tient en 150 : ces murs l'entourent. */
    private void wallIn(int... cells) {
        StringBuilder data = new StringBuilder(WALKABLE.repeat(479));
        for (int cell : cells) {
            data.replace(cell * WALL.length(), (cell + 1) * WALL.length(), WALL);
        }
        maps.saveAll(List.of(new GameMap(NEXT_DOOR, "v", "", 15, 17, new MapCoordinates(1, 0, 0), data.toString())));
        maps.moveToArea(NEXT_DOOR, BotZone.ASTRUB.areaId());
    }

    @Test
    void theyGiveUpMonstersTheyCannotReach() {
        wallIn(121, 135, 136, 149, 151, 164, 165, 179);
        monsters(31, 5);
        bots.change(fighting(3, 0).watched(WATCHED));
        live(Duration.ofMinutes(30));
        assertThat(combats.engaged).isEmpty();
        assertThat(journals()).as("they tried").contains("près de la cellule 150 aucun chemin")
                .as("then went elsewhere").anyMatch(line -> line.startsWith(NEXT_DOOR + ":"));
        assertThat(anomalies.all()).isEmpty();
    }

    @Test
    void whoCannotLeaveAMapGoesBackToTheZaap() {
        link(ASTRUB_ZAAP, EAST_EDGE, NEXT_DOOR, 150);
        wallIn(121, 135, 136, 149, 151, 164, 165, 179);
        bots.change(asking(3).watched(WATCHED));
        live(Duration.ofHours(1));
        assertThat(anomalies.all()).anyMatch(anomaly -> anomaly.kind() == BotAnomaly.Kind.STUCK
                && anomaly.subject().equals("map:" + NEXT_DOOR));
        assertThat(journals()).anyMatch(line -> line.startsWith(NEXT_DOOR + ":150 vers " + ASTRUB_ZAAP + ":"));
    }

    private List<String> journals() {
        return online().stream().map(bot -> bot.character().name().value()).flatMap(name ->
                watchman.journalOf(name).stream()).map(action -> action.target() + " " + action.result()).toList();
    }

    @Test
    void whatTheyDoIsWrittenDownOnlyIfAsked() {
        findings.add(new BotInspector.Finding("npc:12", "Kerub", false, "ne dit rien"));
        bots.change(asking(3));
        live(Duration.ofMinutes(10));
        assertThat(journals()).isEmpty();
        assertThat(anomalies.all()).isEmpty();

        bots.change(asking(3).watched(WATCHED));
        live(Duration.ofMinutes(10));
        assertThat(journals()).isNotEmpty();
        assertThat(anomalies.all()).singleElement().extracting(BotAnomaly::subject).isEqualTo("npc:12");

        bots.change(asking(3));
        live(Duration.ofSeconds(1));
        assertThat(journals()).isEmpty();
    }

    @Test
    void theyLeaveAloneWhatIsTooStrongOrCoveted() {
        monsters(31, 60);
        monsters(32, 5, 5, 5, 5, 5, 5);
        monsters(33, 5);
        combats.coveted.add(33);
        bots.change(fighting(5, 0));
        live(Duration.ofMinutes(30));
        assertThat(online()).isNotEmpty();
        assertThat(combats.engaged).isEmpty();
    }

    @Test
    void theyHelpAPlayerOfTheirLevelIfAllowed() {
        combats.onFight = bot -> place(bot, true);
        combats.calls.add(new BotCombats.Call(1, 1, 200, false));
        bots.change(new BotSettings(true, asking(3).population(), asking(3).zones(), asking(3).activities(), 10, 12,
                asking(3).breeds(), false, BotHabits.DEFAULT.helping(100)));
        live(Duration.ofMinutes(5));
        assertThat(combats.joined).as("far above their level").isEmpty();
        combats.calls.set(0, new BotCombats.Call(2, 1, 15, false));
        live(Duration.ofSeconds(1));
        assertThat(combats.joined).as("nobody is that quick").isEmpty();
        live(Duration.ofMinutes(1));
        assertThat(combats.joined).isNotEmpty().doesNotHaveDuplicates();
        assertThat(combats.ready).containsAll(combats.joined);
    }

    @Test
    void theyNeverHelpWhenTheAdministratorSaysNo() {
        combats.calls.add(new BotCombats.Call(1, 1, 20, false));
        bots.change(fighting(3, 0));
        live(Duration.ofMinutes(5));
        assertThat(combats.joined).isEmpty();
    }

    @Test
    void theyKeepWhatTheyLearnedInAFight() {
        combats.onFight = bot -> place(bot, true);
        monsters(31, 5);
        bots.change(fighting(1, 0));
        live(Duration.ofMinutes(20));
        OnlinePlayer bot = presence.find(combats.engaged.getFirst()).orElseThrow();
        CharacterId id = bot.character().id();
        PlayerCharacter before = bot.character();
        unpacked.clear();
        presence.place(bot.withCharacter(before.gainingPoints(10, 0)).inFight(false));
        live(Duration.ofSeconds(1));
        PlayerCharacter after = roster.find(id).orElseThrow().character();
        assertThat(after.progress().characteristicPoints()).isZero();
        assertThat(after.baseCharacteristics().get(Characteristic.VITALITY))
                .isGreaterThan(before.baseCharacteristics().get(Characteristic.VITALITY));
        assertThat(presence.find(id).orElseThrow().character()).isEqualTo(after);
        assertThat(unpacked).as("and looks at what it won").containsExactly(id);
    }

    @Test
    void theyStopLearningAtTheHighestLevelAsked() {
        bots.change(new BotSettings(true, asking(5).population(), asking(5).zones(), asking(5).activities(), 10, 10,
                asking(5).breeds(), false, BotHabits.DEFAULT.helping(0)));
        live(Duration.ofMinutes(5));
        assertThat(online()).isNotEmpty().allMatch(bot -> characters.isExperienceLocked(bot.character().id()));
        bots.change(asking(5));
        live(Duration.ofSeconds(1));
        assertThat(online()).isNotEmpty().noneMatch(bot -> characters.isExperienceLocked(bot.character().id()));
        assertThat(online()).allSatisfy(bot -> assertThat(characters.findSavePoint(bot.character().id())).isPresent());
    }

    @Test
    void whoLeavesInAFightAbandonsIt() {
        combats.onFight = bot -> place(bot, true);
        monsters(31, 5);
        bots.change(fighting(1, 0));
        live(Duration.ofMinutes(20));
        bots.switchTo(false);
        assertThat(combats.abandoned).containsExactlyElementsOf(combats.engaged).isNotEmpty();
        assertThat(online()).isEmpty();
    }

    @Test
    void theyWalkUpToWhatTheyHarvestAndStayUntilItIsDone() {
        work.add(new BotLabour.Spot(155, new JobSkill(6, 2, JobSkill.Kind.HARVEST, 1, 1, 2, true, 10)));
        BotSettings asked = asking(1);
        combats.calls.add(new BotCombats.Call(1, 1, 20, false));
        bots.change(new BotSettings(true, asked.population(), asked.zones(), Map.of(BotActivity.JOB, 100), 10, 40,
                asked.breeds(), false, BotHabits.DEFAULT.helping(0)));
        live(Duration.ofMinutes(19));
        assertThat(harvested).as("four minutes each").hasSizeBetween(2, 5);
    }

    @Test
    void theyGoToTheMarketFromTimeToTime() {
        bots.change(asking(5));
        live(Duration.ofMinutes(3));
        assertThat(marketVisits).as("not as soon as they arrive").isEmpty();
        live(Duration.ofMinutes(57));
        assertThat(marketVisits).hasSizeBetween(5 * 3, 5 * 15);
        assertThat(marketVisits.stream().distinct().count()).isGreaterThan(4);
        characters.updateKamas(online().getFirst().character().id(), new Kamas(700));
        assertThat(bots.status().economy()).isEqualTo(new BotStatus.Economy(700, 12));
    }

    @Test
    void theyDeclineWhateverPlayersPropose() {
        bots.change(asking(1));
        live(Duration.ofMinutes(5));
        OnlinePlayer bot = online().getFirst();
        CharacterId id = bot.character().id();
        CharacterId player = new CharacterId(1);
        refused.clear();
        bot.connection().notify(new ExchangeNotification.TradeRequested(player, id));
        bot.connection().notify(new FightFlagNotification.ChallengeProposed(1, 2));
        bot.connection().notify(new FightFlagNotification.ChallengeProposed(1, id.value()));
        engine.tick();
        assertThat(refused).as("they take the time to read").isEmpty();
        live(Duration.ofSeconds(4));
        assertThat(refused).containsExactly("invitation", "challenge of 1");
    }

    @Test
    void aGameMasterCanKickThemOrTakeThemElsewhere() {
        bots.change(asking(2));
        live(Duration.ofMinutes(5));
        OnlinePlayer kicked = online().getFirst();
        kicked.connection().notify(new ChatNotification.Kicked("Admin", ""));
        engine.tick();
        assertThat(presence.find(kicked.character().id())).isEmpty();

        CharacterId jailed = online().getFirst().character().id();
        presence.place(presence.find(jailed).orElseThrow().standingAt(new MapPosition(OTHER_AREA, 300),
                Orientation.DEFAULT));
        live(Duration.ofMinutes(5));
        assertThat(presence.find(jailed).map(player -> player.character().position()))
                .isEqualTo(Optional.of(new MapPosition(OTHER_AREA, 300)));
    }

    @Test
    void thePopulationFollowsThePlayersInGame() {
        bots.change(new BotSettings(true, new BotPopulation(BotPopulation.Mode.RATIO, 0, 300, 50, BotPopulation.allDay()),
                Map.of(BotZone.ASTRUB, 1), Map.of(BotActivity.STROLL, 1), 1, 10, Set.of(Breed.IOP), false, BotHabits.DEFAULT));
        live(Duration.ofMinutes(5));
        assertThat(online()).isEmpty();
        enter(1, "Premier", OTHER_AREA);
        enter(2, "Second", OTHER_AREA);
        live(Duration.ofMinutes(10));
        assertThat(online()).hasSizeBetween(5, 6);
        presence.remove(new CharacterId(2));
        live(Duration.ofMinutes(10));
        assertThat(online()).hasSizeBetween(2, 3);
    }

    @Test
    void impossibleSettingsChangeNothing() {
        BotSettings noZone = new BotSettings(true, asking(1).population(), Map.of(), Map.of(BotActivity.STROLL, 1), 1, 10,
                Set.of(Breed.IOP), false, BotHabits.DEFAULT);
        assertThat(bots.change(noZone)).containsExactly(BotSettings.Problem.NO_ZONE);
        assertThat(bots.settings()).isEqualTo(BotSettings.DEFAULT);
    }

    /** Un battement toutes les 500 ms : 200 bots doivent n'en prendre qu'une petite part. */
    @Test
    void twoHundredBotsStayLight() {
        bots.change(asking(200));
        live(Duration.ofMinutes(8));
        assertThat(online()).hasSizeGreaterThan(180);
        long started = System.nanoTime();
        IntStream.range(0, 600).forEach(tick -> {
            clock.advance(Duration.ofMillis(500));
            engine.tick();
        });
        assertThat(Duration.ofNanos((System.nanoTime() - started) / 600)).isLessThan(Duration.ofMillis(50));
    }

    @Test
    void newOnesStartAtTheLowestLevelUnlessAskedOtherwise() {
        bots.change(asking(30));
        live(Duration.ofMinutes(8));
        assertThat(online()).isNotEmpty().allMatch(bot -> bot.character().level().value() == 10);
        assertThat(bots.status().levels()).isEqualTo(Map.of(1, (long) roster.all().size()));

        bots.renew();
        bots.change(asking(30).growing(new BotGrowth(false, 100, false)));
        live(Duration.ofMinutes(8));
        assertThat(online().stream().map(bot -> bot.character().level()).distinct().count()).isGreaterThan(8);
    }

    @Test
    void whoGrewUpMovesOnAndDressesBetter() {
        BotSettings asked = asking(4);
        BotSettings settings = new BotSettings(true, asked.population(), Map.of(BotZone.INCARNAM, 100,
                BotZone.ASTRUB, 1), asked.activities(), 1, 200, asked.breeds(), false, BotHabits.DEFAULT).growing(GEARED);
        maps.moveToArea(OTHER_AREA, BotZone.INCARNAM.areaId());
        zaaps.saveAll(List.of(new Zaap(new MapPosition(ASTRUB_ZAAP, 200)), new Zaap(new MapPosition(OTHER_AREA, 200))));
        bots.change(settings);
        live(Duration.ofHours(4));
        assertThat(roster.all()).hasSize(8).allSatisfy(bot ->
                assertThat(bot.inventory().items()).as("nothing for a first level").isEmpty());

        bots.switchTo(false);
        CharacterId first = roster.all().iterator().next().character().id();
        Item found = new Item(roster.newItemId(), piece(30, ItemSuperType.HAT, 3), 1, Optional.of(EquipmentSlot.HAT),
                List.of());
        roster.give(first, found);
        roster.all().forEach(bot -> characters.updateProgression(bot.character()
                .atLevel(new Level(160), new FixedExperience().load(), LevelGains.CLASSIC)));
        bots.switchTo(true);
        live(Duration.ofHours(4));

        assertThat(online()).isNotEmpty().extracting(OnlinePlayer::mapId).doesNotContain(OTHER_AREA);
        assertThat(roster.all()).extracting(bot -> bot.inventory().equippedIn(EquipmentSlot.HAT).orElseThrow()
                .template().level()).containsOnly(5, 150);
        assertThat(roster.find(first).orElseThrow().inventory().find(found.id()).orElseThrow().isEquipped())
                .as("his own hat goes back to his bag").isFalse();
    }

    private static final int CAVE = 500;
    private static final int MEMORY = 501;
    private static final int ROOM = 502;

    /** Deux étages ouverts : un souvenir à revivre seul, puis des champions qui attendent dans leur salle. */
    private final class TwoFloors implements BotTower {

        private final Map<CharacterId, Set<Integer>> beaten = new HashMap<>();
        private final List<Floor> open = new ArrayList<>(List.of(
                new Floor(1, new MapPosition(CAVE, 200), new ArrangedFight(List.of(new SummonedMonster(31, 1)), List.of(),
                        Optional.of(new ArrangedFight.Scene(new MapPosition(MEMORY, 200), new SummonedMonster(32, 1),
                                new MapPosition(CAVE, 200), Optional.empty())), false)),
                new Floor(2, new MapPosition(ROOM, 200), new ArrangedFight(List.of(new SummonedMonster(31, 1))))));

        private TwoFloors() {
            IntStream.of(CAVE, MEMORY, ROOM).forEach(room -> BotEngineTest.this.place(room, room, 999));
            populations.addMonsterGroup(maps.findById(ROOM).orElseThrow(), 150, Orientation.SOUTH_WEST,
                    List.of(new MonsterGroup.Member(new MonsterTemplate(31, "Champion", 1, "-1,-1,-1", List.of(5)), 5)), false);
            combats.championsLevel = 60;
            combats.onFight = bot -> BotEngineTest.this.place(bot, true);
        }

        @Override
        public String name() {
            return "Tour";
        }

        @Override
        public boolean holds(int mapId) {
            return mapId == CAVE || mapId == ROOM;
        }

        @Override
        public List<Floor> openFloors() {
            return List.copyOf(open);
        }

        @Override
        public Set<Integer> beatenBy(CharacterId bot) {
            return beaten.getOrDefault(bot, Set.of());
        }

        @Override
        public void begin(CharacterId bot, int floor) {
            assertThat(presence.find(bot).orElseThrow().mapId()).isEqualTo(floor == 1 ? CAVE : ROOM);
        }

        private void wins(CharacterId bot, Integer... floors) {
            beaten.put(bot, Set.of(floors));
            BotEngineTest.this.place(bot, false);
        }
    }

    private static BotSettings climbing(int count, int percent) {
        BotSettings asked = asking(count);
        return new BotSettings(true, asked.population(), asked.zones(), asked.activities(), 10, 40, asked.breeds(), false,
                BotHabits.DEFAULT.climbing(percent));
    }

    private List<CharacterId> botsOn(int mapId) {
        return online().stream().filter(bot -> bot.mapId() == mapId).map(bot -> bot.character().id()).toList();
    }

    @Test
    void someClimbTheTowerOneFloorAfterTheOther() {
        TwoFloors floors = new TwoFloors();
        tower = floors;
        bots.change(climbing(10, 50));
        live(Duration.ofMinutes(8));
        assertThat(combats.challenged).as("each relives the memory alone").hasSize(5).doesNotHaveDuplicates();
        assertThat(botsOn(MEMORY)).containsExactlyInAnyOrderElementsOf(combats.challenged);
        assertThat(bots.status().climbers()).isEqualTo(5);
        assertThat(bots.status().byZone()).containsExactly(Map.entry(BotZone.ASTRUB, 5L));
        assertThat(bots.status().tower()).contains("Tour");

        List.copyOf(combats.challenged).forEach(bot -> floors.wins(bot, 1));
        live(Duration.ofSeconds(20));
        assertThat(botsOn(ROOM)).hasSize(5);
        assertThat(combats.engaged).as("three at least are needed to dare").hasSize(3);
        live(Duration.ofMinutes(1));
        assertThat(combats.engaged).as("the last two are not strong enough").hasSize(3);
        assertThat(botsOn(ROOM)).containsAll(combats.engaged);
    }

    @Test
    void nobodyClimbsWhenTheAdministratorSaysSoNorWhenItIsTooHard() {
        TwoFloors floors = new TwoFloors();
        tower = floors;
        bots.change(climbing(10, 0));
        live(Duration.ofMinutes(8));
        assertThat(bots.status().climbers()).isZero();

        floors.open.removeFirst();
        combats.championsLevel = 61;
        bots.change(climbing(10, 50));
        live(Duration.ofMinutes(5));
        assertThat(bots.status().climbers()).as("three of them at level 10 are not enough").isZero();
        combats.championsLevel = 60;
        live(Duration.ofMinutes(2));
        assertThat(bots.status().climbers()).isPositive();
        bots.change(climbing(10, 0));
        List.copyOf(combats.engaged).forEach(bot -> place(bot, false));
        live(Duration.ofMinutes(1));
        assertThat(botsOn(ROOM)).as("they go home").isEmpty();
    }

    @Test
    void theyGoHomeWhenTheyKeepLosing() {
        tower = new TwoFloors();
        bots.change(climbing(1, 100));
        live(Duration.ofMinutes(4));
        CharacterId bot = combats.challenged.getFirst();
        for (int defeat = 1; defeat < 3; defeat++) {
            assertThat(combats.challenged).hasSize(defeat);
            place(bot, false);
            live(Duration.ofMinutes(1));
        }
        assertThat(combats.challenged).hasSize(3);
        place(bot, false);
        live(Duration.ofSeconds(9));
        assertThat(botsOn(MEMORY)).isEmpty();
        assertThat(botsOn(CAVE)).isEmpty();
    }

    @Test
    void theyFightBesideAPlayerInTheTower() {
        TwoFloors floors = new TwoFloors();
        tower = floors;
        enter(1, "Joueur", ROOM);
        combats.championsLevel = 1_000;
        bots.change(climbing(12, 50));
        live(Duration.ofMinutes(4));
        assertThat(botsOn(ROOM)).as("a full team with him").hasSize(3);
        assertThat(combats.engaged).as("they leave him the fight").isEmpty();
        combats.calls.add(new BotCombats.Call(7, 1, 90, false));
        live(Duration.ofSeconds(8));
        assertThat(combats.joined).containsExactlyInAnyOrderElementsOf(botsOn(ROOM));
    }

    @Test
    void theyFollowWhoCallsThemInTheTower() {
        tower = new TwoFloors();
        bots.change(climbing(8, 0));
        live(Duration.ofMinutes(5));
        enter(1, "Joueur", ROOM);
        engine.hear(CALLER, "venez");
        live(Duration.ofSeconds(20));
        assertThat(botsOn(ROOM)).hasSize(3);
    }

    @Test
    void theMostEagerPlayTheMost() {
        bots.change(asking(20));
        live(Duration.ofHours(3));
        Map<BotPace, Integer> seen = new EnumMap<>(BotPace.class);
        for (int minute = 0; minute < 24 * 60; minute += 5) {
            live(Duration.ofMinutes(5));
            online().forEach(bot -> seen.merge(BotPace.of(bot.character().id()), 1, Integer::sum));
        }
        double assiduous = seen.get(BotPace.ASSIDUOUS) / 2.0;
        double regular = seen.get(BotPace.REGULAR) / 5.0;
        double casual = seen.get(BotPace.CASUAL) / 3.0;
        assertThat(assiduous).isGreaterThan(regular * 1.2);
        assertThat(regular).isGreaterThan(casual * 1.4);
        assertThat(casual).as("they still show up").isPositive();
    }

    @Test
    void theyGoStraightToMonstersTheyCanBeat() {
        combats.onFight = bot -> place(bot, true);
        monsters(31, 5);
        bots.change(fighting(1, 0));
        live(Duration.ofMinutes(3));
        assertThat(combats.engaged).as("the next map holds the only group").hasSize(1);
    }

    private BotSettings banding(int count, int groupPercent) {
        BotSettings asked = fighting(count, 0);
        return new BotSettings(true, asked.population(), asked.zones(), asked.activities(), asked.minLevel(),
                asked.maxLevel(), asked.breeds(), false, asked.habits().grouping(groupPercent));
    }

    /** Le combat d'un bot s'ouvre aux autres, comme le fait le service des combats. */
    private void openTheFightsOfBots() {
        combats.onFight = bot -> {
            place(bot, true);
            if (combats.calls.isEmpty()) {
                combats.calls.add(new BotCombats.Call(1, bot.value(), 10, false));
            }
        };
    }

    @Test
    void theyFormBandsAndFightTogether() {
        openTheFightsOfBots();
        bots.change(banding(3, 100));
        live(Duration.ofMinutes(10));
        assertThat(online()).as("the two others follow the first").hasSize(3);
        monsters(31, 5);
        for (int minute = 0; minute < 10 && combats.joined.size() < 2; minute++) {
            live(Duration.ofMinutes(1));
        }
        assertThat(combats.engaged).as("only their leader chooses").hasSize(1);
        assertThat(combats.joined).hasSize(2).doesNotContainAnyElementsOf(combats.engaged);
    }

    @Test
    void togetherTheyAttackStrongerMonsters() {
        combats.onFight = bot -> place(bot, true);
        monsters(31, 10, 10);
        bots.change(banding(3, 0));
        live(Duration.ofMinutes(20));
        assertThat(combats.engaged).as("too much for one").isEmpty();
        bots.renew();
        bots.change(banding(3, 100));
        live(Duration.ofMinutes(20));
        assertThat(combats.engaged).isNotEmpty();
    }

    @Test
    void theyPlayAloneIfTheAdministratorSaysSo() {
        openTheFightsOfBots();
        monsters(31, 5);
        bots.change(banding(5, 0));
        live(Duration.ofMinutes(20));
        assertThat(combats.engaged).isNotEmpty();
        assertThat(combats.joined).isEmpty();
    }

    @Test
    void theyRunFromTheNextMapsToAPlayerWhoAsksForHelp() {
        combats.onFight = bot -> place(bot, true);
        BotSettings strolling = asking(12);
        bots.change(strolling);
        live(Duration.ofMinutes(10));
        BotCombats.Call call = new BotCombats.Call(1, 1, 12, true);
        combats.pleas.add(new BotCombats.Plea(NEXT_DOOR, call, 3));
        combats.calls.add(call);
        live(Duration.ofSeconds(30));
        assertThat(combats.joined).hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    void nobodyRunsWhenHelpIsOff() {
        bots.change(new BotSettings(true, asking(12).population(), asking(12).zones(), asking(12).activities(), 10, 40,
                asking(12).breeds(), false, BotHabits.DEFAULT.helping(0)));
        live(Duration.ofMinutes(10));
        BotCombats.Call call = new BotCombats.Call(1, 1, 12, true);
        combats.pleas.add(new BotCombats.Plea(NEXT_DOOR, call, 3));
        combats.calls.add(call);
        live(Duration.ofMinutes(1));
        assertThat(combats.joined).isEmpty();
    }

    private static final CharacterId CALLER = new CharacterId(1);

    private List<OnlinePlayer> escortsOn(int mapId) {
        return online().stream().filter(bot -> bot.mapId() == mapId).toList();
    }

    /** Le joueur attend sur une carte où aucun bot ne va de lui-même. */
    private void callFromElsewhere(BotSettings settings, String text) {
        link(OTHER_AREA, WEST_EDGE, NEXT_DOOR, EAST_EDGE - 1);
        bots.change(settings);
        live(Duration.ofMinutes(10));
        enter(1, "Joueur", OTHER_AREA);
        assertThat(escortsOn(OTHER_AREA)).isEmpty();
        engine.hear(CALLER, text);
        live(Duration.ofSeconds(20));
    }

    @Test
    void theyComeWhereverAPlayerCallsThemAndGoAwayWhenTold() {
        callFromElsewhere(asking(8), "Venez les gars !");
        assertThat(escortsOn(OTHER_AREA)).as("three by default").hasSize(3);
        assertThat(said).as("each says a word on arriving").hasSizeGreaterThanOrEqualTo(3);
        live(Duration.ofMinutes(5));
        assertThat(escortsOn(OTHER_AREA)).as("they stay with him").hasSize(3);
        engine.hear(CALLER, "merci, partez");
        live(Duration.ofSeconds(2));
        assertThat(escortsOn(OTHER_AREA)).isEmpty();
    }

    @Test
    void asManyComeAsThePlayerWantsButNeverMoreThanAllowed() {
        callFromElsewhere(asking(12), "venez 2");
        assertThat(escortsOn(OTHER_AREA)).hasSize(2);
        engine.hear(CALLER, "venez 9");
        live(Duration.ofSeconds(20));
        assertThat(escortsOn(OTHER_AREA)).hasSize(3);
    }

    @Test
    void theyFollowFromMapToMapEvenThroughAZaapThenGetTired() {
        callFromElsewhere(asking(8), "suivez-moi");
        List<CharacterId> escorts = escortsOn(OTHER_AREA).stream().map(bot -> bot.character().id()).toList();
        assertThat(escorts).hasSize(3);
        enter(1, "Joueur", ASTRUB_ZAAP);
        live(Duration.ofSeconds(30));
        assertThat(escortsOn(ASTRUB_ZAAP)).extracting(bot -> bot.character().id()).containsAll(escorts);
        enter(1, "Joueur", NEXT_DOOR);
        live(Duration.ofMinutes(1));
        assertThat(escortsOn(NEXT_DOOR)).as("on foot this time").extracting(bot -> bot.character().id())
                .containsAll(escorts);
        enter(1, "Joueur", HOUSE);
        live(Duration.ofMinutes(1));
        assertThat(escortsOn(HOUSE)).as("they wait outside").isEmpty();
        enter(1, "Joueur", OTHER_AREA);
        live(Duration.ofMinutes(35));
        assertThat(escortsOn(OTHER_AREA)).isEmpty();
    }

    @Test
    void theyFightBesideThePlayerTheyFollowEvenIfTheyNeverHelpOthers() {
        combats.onFight = bot -> place(bot, true);
        BotSettings asked = fighting(8, 0);
        callFromElsewhere(asked, "qui vient ?");
        combats.health.put(escortsOn(OTHER_AREA).getFirst().character().id(), 20);
        presence.place(presence.find(CALLER).orElseThrow().inFight(true));
        combats.calls.add(new BotCombats.Call(1, 1, 1, false));
        live(Duration.ofSeconds(10));
        assertThat(combats.joined).as("the wounded one too").hasSize(3);
    }

    @Test
    void theyLeaveWithThePlayer() {
        callFromElsewhere(asking(8), "venez");
        presence.remove(CALLER);
        live(Duration.ofSeconds(5));
        assertThat(escortsOn(OTHER_AREA)).isEmpty();
    }

    @Test
    void nobodyListensIfTheAdministratorSaysSo() {
        BotSettings asked = asking(8);
        callFromElsewhere(new BotSettings(true, asked.population(), asked.zones(), asked.activities(), 10, 40, asked.breeds(),
                false, BotHabits.DEFAULT.escorting(0)), "venez");
        assertThat(escortsOn(OTHER_AREA)).isEmpty();
    }

    @Test
    void theOneAskedInPrivateComesAlone() {
        callFromElsewhere(asking(8), "bonjour");
        assertThat(escortsOn(OTHER_AREA)).isEmpty();
        OnlinePlayer chosen = online().getFirst();
        chosen.connection().notify(new ChatNotification.ChatMessageReceived(ChatChannel.PRIVATE,
                presence.find(CALLER).orElseThrow().character(), new ChatText("viens avec moi"), ""));
        live(Duration.ofSeconds(40));
        assertThat(escortsOn(OTHER_AREA)).extracting(bot -> bot.character().id())
                .containsExactly(chosen.character().id());
    }

    private static final int DUNGEON = 50;
    private static final int NEXT_ROOM = 51;

    private void digADungeon() {
        for (int room : List.of(DUNGEON, NEXT_ROOM)) {
            place(room, 40, BotZone.AMAKNA.areaId());
            dungeons.save(new DungeonRoom(room, List.of(new MapPosition(NEXT_ROOM, 200))));
        }
    }

    private void invite(OnlinePlayer bot) {
        bot.connection().notify(new PartyNotification.PartyInvited("Joueur", bot.character().name().value()));
    }

    @Test
    void whoIsInvitedInAPartyFollowsIntoTheDungeonFromRoomToRoom() {
        digADungeon();
        callFromElsewhere(asking(8), "venez 2");
        List<OnlinePlayer> called = escortsOn(OTHER_AREA);
        invite(called.getFirst());
        live(Duration.ofSeconds(5));
        assertThat(party).containsExactly(called.getFirst().character().id());

        enter(1, "Joueur", DUNGEON);
        live(Duration.ofSeconds(10));
        assertThat(escortsOn(DUNGEON)).as("the other one is not in the party").extracting(bot -> bot.character().id())
                .containsExactlyElementsOf(party);
        live(Duration.ofHours(1));
        enter(1, "Joueur", NEXT_ROOM);
        live(Duration.ofSeconds(10));
        assertThat(escortsOn(NEXT_ROOM)).as("as long as it takes").hasSize(1);

        enter(1, "Joueur", OTHER_AREA);
        live(Duration.ofMinutes(4));
        assertThat(escortsOn(OTHER_AREA)).as("time for another one").hasSize(1);
        live(Duration.ofMinutes(2));
        assertThat(escortsOn(OTHER_AREA)).isEmpty();
        assertThat(party).isEmpty();
    }

    @Test
    void whoIsPutOutOfThePartyNeverStaysInTheDungeon() {
        digADungeon();
        bots.change(asking(4));
        live(Duration.ofMinutes(5));
        enter(1, "Joueur", DUNGEON);
        invite(online().getFirst());
        live(Duration.ofSeconds(40));
        assertThat(escortsOn(DUNGEON)).hasSize(1);
        party.clear();
        live(Duration.ofSeconds(5));
        assertThat(escortsOn(DUNGEON)).isEmpty();
        live(Duration.ofMinutes(30));
        assertThat(online()).hasSize(4).allMatch(bot -> bot.mapId() == ASTRUB_ZAAP || bot.mapId() == NEXT_DOOR);
    }

    @Test
    void aBotOnlyJoinsAPartyOfItsLevelAndIfAllowed() {
        BotSettings strong = asking(4);
        bots.change(new BotSettings(true, strong.population(), strong.zones(), strong.activities(), 30, 40, strong.breeds(),
                false, BotHabits.DEFAULT));
        live(Duration.ofMinutes(5));
        enter(1, "Joueur", OTHER_AREA);
        refused.clear();
        invite(online().getFirst());
        live(Duration.ofSeconds(5));
        assertThat(party).as("too strong for him").isEmpty();
        assertThat(refused).contains("invitation");

        bots.change(new BotSettings(true, strong.population(), strong.zones(), strong.activities(), 1, 10, strong.breeds(),
                false, BotHabits.DEFAULT.escorting(0)));
        live(Duration.ofMinutes(40));
        invite(online().getFirst());
        live(Duration.ofSeconds(5));
        assertThat(party).as("the administrator says no").isEmpty();
    }

    @Test
    void aPlayerAsksForTheRolesHeNeeds() {
        BotSettings asked = asking(30);
        callFromElsewhere(new BotSettings(true, asked.population(), asked.zones(), asked.activities(), 10, 20,
                EnumSet.of(Breed.IOP, Breed.ENIRIPSA, Breed.FECA), false, BotHabits.DEFAULT), "cherche un tank et un soin");
        assertThat(escortsOn(OTHER_AREA)).extracting(bot -> bot.character().breed())
                .containsExactlyInAnyOrder(Breed.FECA, Breed.ENIRIPSA);
        engine.hear(CALLER, "venez 1 dps");
        live(Duration.ofSeconds(20));
        assertThat(escortsOn(OTHER_AREA)).extracting(bot -> bot.character().breed())
                .containsExactlyInAnyOrder(Breed.FECA, Breed.ENIRIPSA, Breed.IOP);
    }
}
