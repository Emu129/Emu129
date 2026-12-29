package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryDungeonRepository;
import fr.emu129.application.fake.InMemoryEmoteRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.InMemoryTitleRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.BaseCharacteristics;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.character.TitleTemplate;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.Dungeon;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class AdminConsoleServiceTest {

    private static final int START_MAP = 7411;
    private static final int OTHER_MAP = 10_300;
    private static final int INCARNAM_MAP = 10_301;
    private static final int FAR_MAP = 20_000;
    /** Cellule praticable, et la même avec un mouvement à 0 (troisième caractère). */
    private static final String WALKABLE = "HhGaeaaaaa";
    private static final String BLOCKED = "Hhaaeaaaaa";
    private static final int LARVA = 31;
    private static final int TOFU = 34;
    private static final int GUARD = 100;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final InMemoryTitleRepository titleRepository = new InMemoryTitleRepository();
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events,
            characters, new MapPosition(START_MAP, 311), titleRepository::worn,
            character -> Optional.empty());
    private final KnownEmotes emotes = new KnownEmotes(presence, new InMemoryEmoteRepository(), inventories, List.of());
    private final Titles titles = new Titles(() -> List.of(new TitleTemplate(1, "Goule de %1", 0xFFFFFF, 0),
            new TitleTemplate(2, "Vampyre", 0xFFFFFF, 0), new TitleTemplate(8, "Pourfendeur de Bworker", 0xFFFFFF, 0),
            new TitleTemplate(60, "Tueur de %1", 0xFFFFFF, TitleTemplate.MONSTER_PARAMETER)),
            titleRepository, characters, presence);
    private final InMemoryItemTemplates itemTemplates = new InMemoryItemTemplates();
    private final InMemoryNpcRepository npcs = new InMemoryNpcRepository();
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final InMemoryTeleporters teleporters = new InMemoryTeleporters();
    private final MapPopulations populations = new MapPopulations(npcs, monsters, teleporters,
            new MapPopulator(new SplittableRandom(3)));
    private final InMemorySpellbookRepository spellbookRepository = new InMemorySpellbookRepository();
    private final Spellbooks spellbooks = new Spellbooks(spellbookRepository, new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            spellbooks, inventories);
    private final InMemoryCombatData combatData = new InMemoryCombatData();
    private final TravelCommands travel = new TravelCommands(
            new TeleportService(presence, maps, characters, events), maps);
    private final AdminConsoleService console = new AdminConsoleService(presence, travel, new ConsoleCommandRegistry(List.of(
            travel,
            new GiftCommands(new Gifts(itemTemplates, inventories, new SplittableRandom(1)), progressions),
            new LevelCommands(progressions),
            new CombatCommands(combatData, new InMemoryMonsterRepository(), progressions, inventories, lives,
                    new Energies(characters, presence)),
            new MapCommands(presence, maps, populations, npcs, monsters, new SplittableRandom(5)),
            new FightCommands(character -> false),
            new DungeonCommands(new Dungeons(new InMemoryDungeonRepository()
                    .save(new Dungeon(1, "Bouftou", OptionalInt.of(1568), START_MAP, new MapPosition(OTHER_MAP, 201)))
                    .save(new Dungeon(2, "Blop", OptionalInt.empty(), START_MAP, new MapPosition(OTHER_MAP, 203)))
                    .save(new Dungeon(3, "Blop Multicolore", OptionalInt.empty(), START_MAP,
                            new MapPosition(OTHER_MAP, 205))),
                    characters, new SplittableRandom(6)),
                    new TeleportService(presence, maps, characters, events), maps),
            new PlayerCommands(presence, new TeleportService(presence, maps, characters, events)),
            new CharacterCommands(progressions, spellbooks, combatData, presence),
            new WorldEditCommands(maps, teleporters),
            new IdentityCommands(titles, progressions, emotes))));
    private final RecordingConnection adminConnection = new RecordingConnection();
    private final RecordingConnection neighbour = new RecordingConnection();
    private final PlayerCharacter admin;
    private final PlayerCharacter player;

    AdminConsoleServiceTest() {
        maps.saveAll(List.of(
                map(START_MAP, new MapCoordinates(4, -19, 440), WALKABLE.repeat(479)),
                map(OTHER_MAP, new MapCoordinates(-1, 13, 95), (BLOCKED + WALKABLE).repeat(239) + BLOCKED),
                map(1, new MapCoordinates(0, 0, 0), BLOCKED.repeat(479)),
                map(INCARNAM_MAP, new MapCoordinates(-1, 13, 444), WALKABLE.repeat(479)),
                map(FAR_MAP, new MapCoordinates(7, 7, 500), WALKABLE.repeat(479)),
                map(FAR_MAP + 1, new MapCoordinates(7, 7, 501), WALKABLE.repeat(479))));
        maps.place(INCARNAM_MAP, "Champs", "Incarnam", "Zone de départ");
        maps.place(FAR_MAP, "Champs", "Incarnam", "Zone de départ");
        maps.place(FAR_MAP + 1, "Plage", "Île des Wabbits", "Îles lointaines");
        monsters.saveMonsters(List.of(
                new MonsterTemplate(LARVA, "Larve Bleue", 1563, MonsterTemplate.DEFAULT_COLORS, List.of(2, 4, 6)),
                new MonsterTemplate(TOFU, "Tofu", 1559, MonsterTemplate.DEFAULT_COLORS, List.of(1))));
        npcs.saveTemplates(List.of(new NpcTemplate(GUARD, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0,
                -1)));
        admin = character("Gardien");
        player = character("Joueur");
        enterGame.enterGame(admin, adminConnection, true);
        enterGame.enterGame(player, neighbour, false);
        adminConnection.received().clear();
        neighbour.received().clear();
    }

    private static GameMap map(int id, MapCoordinates coordinates, String cells) {
        return new GameMap(id, "v", "", 15, 17, coordinates, cells);
    }

    private PlayerCharacter character(String name) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(START_MAP, 100)));
    }

    @Test
    void whoListsThePlayersInGame() {
        assertThat(console.execute(admin.id(), "WHO").lines()).extracting(ConsoleLine::text)
                .containsExactly("2 joueurs en jeu :",
                        "Gardien, niveau 1, carte " + START_MAP + " cellule 100, maître du jeu",
                        "Joueur, niveau 1, carte " + START_MAP + " cellule 100");
    }

    @Test
    void nameGoBringsThePlayerAndTellsTheirClientToLoadTheMap() {
        console.execute(admin.id(), "TP " + OTHER_MAP + " 201");
        neighbour.received().clear();

        ConsoleReply reply = console.execute(admin.id(), "NAMEGO joueur");

        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(presence.find(player.id()).orElseThrow().mapId()).isEqualTo(OTHER_MAP);
        assertThat(neighbour.received()).filteredOn(MapNotification.TeleportedAway.class::isInstance)
                .singleElement().isEqualTo(new MapNotification.TeleportedAway(player.id(),
                        maps.findById(OTHER_MAP).orElseThrow()));
        assertThat(console.execute(admin.id(), "NAMEGO personne").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void goNameJoinsThePlayerOnTheirMap() {
        console.execute(admin.id(), "TP " + OTHER_MAP + " 201");

        ConsoleReply reply = console.execute(admin.id(), "GONAME Joueur");

        assertThat(reply.teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(START_MAP));
    }

    @Test
    void announceReachesEveryPlayer() {
        console.execute(admin.id(), "ANNOUNCE Bonjour à tous");

        assertThat(neighbour.received()).containsExactly(new ChatNotification.Announcement("Bonjour à tous"));
        assertThat(adminConnection.received()).containsExactly(new ChatNotification.Announcement("Bonjour à tous"));
    }

    @Test
    void morphAndSizeRedrawThePlayerForTheMapUntilDemorph() {
        console.execute(admin.id(), "MORPH 1563 joueur");
        console.execute(admin.id(), "SIZE 150 joueur");

        assertThat(presence.find(player.id()).orElseThrow().appearance())
                .isEqualTo(new Appearance(OptionalInt.of(1563), 150));
        assertThat(adminConnection.received()).filteredOn(MapNotification.AppearanceChanged.class::isInstance)
                .hasSize(2);

        console.execute(admin.id(), "DEMORPH joueur");
        assertThat(presence.find(player.id()).orElseThrow().appearance()).isEqualTo(Appearance.NORMAL);
        assertThat(console.execute(admin.id(), "SIZE 5").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void capitalAndSpellPointsChangeThePointsWithoutGoingBelowZero() {
        console.execute(admin.id(), "CAPITAL 10 joueur");
        console.execute(admin.id(), "SPELLPOINT -5 joueur");

        Progress progress = presence.find(player.id()).orElseThrow().character().progress();
        assertThat(progress.characteristicPoints()).isEqualTo(10);
        assertThat(progress.spellPoints()).isZero();
    }

    @Test
    void restatGivesBackEveryCharacteristicPointOfTheLevelAndKeepsTheScrolls() {
        console.execute(admin.id(), "LEVEL 10 joueur");
        progressions.save(presence.find(player.id()).orElseThrow().character()
                .gainingCharacteristic(Characteristic.STRENGTH, 30).gainingPoints(-20, 0));

        assertThat(console.execute(admin.id(), "RESTAT joueur").lines()).singleElement()
                .extracting(ConsoleLine::text)
                .isEqualTo("Caractéristiques de Joueur remises à zéro : 45 points de caractéristiques à répartir.");
        PlayerCharacter reset = presence.find(player.id()).orElseThrow().character();
        assertThat(reset.baseCharacteristics())
                .isEqualTo(BaseCharacteristics.NONE.plusScrolled(Characteristic.STRENGTH, 30));
        assertThat(reset.progress().characteristicPoints()).isEqualTo(45);
        assertThat(characters.findById(player.id()).orElseThrow().progress().characteristicPoints()).isEqualTo(45);
        assertThat(neighbour.received()).hasAtLeastOneElementOfType(CharacterNotification.CharacteristicsChanged.class);
    }

    @Test
    void spellRestatPutsTheClassSpellsBackToLevelOneAndGivesBackTheSpellPoints() {
        console.execute(admin.id(), "LEVEL 10 joueur");
        progressions.save(presence.find(player.id()).orElseThrow().character().gainingPoints(0, -9));
        spellbookRepository.save(player.id(), spellbookRepository.load(player.id())
                .teach(FixedBreeds.PRESSION, 4).teach(999, 2));

        assertThat(console.execute(admin.id(), "SPELLRESTAT joueur").lines()).singleElement()
                .extracting(ConsoleLine::text)
                .isEqualTo("Sorts de Joueur remis au niveau 1 : 9 points de sorts à répartir.");
        assertThat(presence.find(player.id()).orElseThrow().character().progress().spellPoints()).isEqualTo(9);
        assertThat(spellbookRepository.load(player.id()).find(FixedBreeds.PRESSION).orElseThrow().level())
                .isEqualTo(1);
        assertThat(spellbookRepository.load(player.id()).find(999).orElseThrow().level()).as("not of the class")
                .isEqualTo(2);
        assertThat(neighbour.received()).hasAtLeastOneElementOfType(CharacterNotification.SpellsChanged.class);
        assertThat(console.execute(admin.id(), "RESTATSPELL inconnu").lines()).singleElement()
                .extracting(ConsoleLine::text).isEqualTo("Aucun personnage nommé inconnu.");
    }

    @Test
    void learnSpellTeachesAnySpellAtTheWantedLevel() {
        SpellLevel first = new SpellLevel(999, 1, 1, 4, new SpellLevel.CastRange(0, 6, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE, List.of(), List.of(), Set.of(), Set.of());
        SpellLevel second = new SpellLevel(999, 2, 1, 4, new SpellLevel.CastRange(0, 6, false, false, false, false),
                0, 0, false, SpellLevel.CastLimits.NONE, List.of(), List.of(), Set.of(), Set.of());
        combatData.save(new Spell(999, "Test", List.of(first, second)));

        console.execute(admin.id(), "LEARNSPELL 999 joueur");
        assertThat(spellbookRepository.load(player.id()).find(999)).hasValue(new SpellSlot(999, 1, 1));
        assertThat(neighbour.received()).contains(new CharacterNotification.SpellLearned(999));

        console.execute(admin.id(), "LEARNSPELL 999 2 joueur");
        assertThat(spellbookRepository.load(player.id()).find(999)).hasValue(new SpellSlot(999, 2, 1));
        assertThat(console.execute(admin.id(), "LEARNSPELL 999 3").lines()).singleElement()
                .extracting(ConsoleLine::text).isEqualTo("Test (999) a les niveaux 1 à 2.");

        // Le coup de poing (sort 0) existe dans les données mais ne tient pas dans un livre de sorts.
        combatData.save(new Spell(0, "Punch", List.of(new SpellLevel(0, 1, 1, 4,
                new SpellLevel.CastRange(0, 6, false, false, false, false), 0, 0, false, SpellLevel.CastLimits.NONE,
                List.of(), List.of(), Set.of(), Set.of()))));
        assertThat(console.execute(admin.id(), "LEARNSPELL 0").lines()).singleElement()
                .extracting(ConsoleLine::text).isEqualTo("Aucun sort numéro 0.");
    }

    @Test
    void itemKamasAndItemSetCanGoToAnotherPlayer() {
        itemTemplates.save(new ItemTemplate(2411, "Coiffe", 16, ItemSuperType.HAT, 1, 10, 100, List.of()),
                new ItemTemplate(2414, "Cape", 17, ItemSuperType.CAPE, 1, 10, 100, List.of()));
        itemTemplates.saveSet(new ItemSet(1, "Panoplie du Bouftou", List.of(2411, 2414)));

        console.execute(admin.id(), "ITEM 2411 2 MAX joueur");
        console.execute(admin.id(), "KAMAS 500 Joueur");
        console.execute(admin.id(), "ITEMSET 1 MAX joueur");

        assertThat(neighbour.received()).containsSubsequence(new ItemNotification.ItemsReceived(2411, 2),
                new ItemNotification.KamasReceived(500), new ItemNotification.ItemsReceived(2411, 1),
                new ItemNotification.ItemsReceived(2414, 1));
        assertThat(adminConnection.received()).noneMatch(ItemNotification.ItemsReceived.class::isInstance);
        neighbour.received().clear();
        console.execute(admin.id(), "ITEMSETOF 2414 2 joueur");
        assertThat(neighbour.received()).filteredOn(ItemNotification.ItemsReceived.class::isInstance)
                .containsExactly(new ItemNotification.ItemsReceived(2411, 1), new ItemNotification.ItemsReceived(2411, 1),
                        new ItemNotification.ItemsReceived(2414, 1), new ItemNotification.ItemsReceived(2414, 1));
        assertThat(console.execute(admin.id(), "ITEMSETOF 9999").lines()).singleElement()
                .extracting(ConsoleLine::text).isEqualTo("L'objet 9999 ne fait partie d'aucune panoplie.");
        assertThat(console.execute(admin.id(), "ITEMSET bouf").lines()).extracting(ConsoleLine::text)
                .containsExactly("1 : Panoplie du Bouftou (2 objets)");
        assertThat(console.execute(admin.id(), "KAMAS 500 personne").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void fightPosEditsThePlacementCellsOfTheMap() {
        console.execute(admin.id(), "FIGHTPOS ADD 1 100");
        console.execute(admin.id(), "FIGHTPOS ADD 2 120");
        console.execute(admin.id(), "FIGHTPOS ADD 2");

        assertThat(maps.findFightPlaces(START_MAP)).hasValue(new FightPlaces(List.of(), List.of(120, 100)));

        console.execute(admin.id(), "FIGHTPOS DEL 120");
        assertThat(maps.findFightPlaces(START_MAP)).hasValue(new FightPlaces(List.of(), List.of(100)));
        console.execute(admin.id(), "FIGHTPOS CLEAR");
        assertThat(maps.findFightPlaces(START_MAP)).isEmpty();
    }

    @Test
    void triggerAddsAndRemovesAnExitOnTheGameMasterCell() {
        assertThat(console.execute(admin.id(), "TRIGGER ADD " + OTHER_MAP + " 200").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);

        console.execute(admin.id(), "TRIGGER ADD " + OTHER_MAP + " 201");

        assertThat(teleporters.findAt(new MapPosition(START_MAP, 100))).hasValue(new Teleporter(
                new MapPosition(START_MAP, 100), new MapPosition(OTHER_MAP, 201)));
        assertThat(console.execute(admin.id(), "TRIGGER").lines()).extracting(ConsoleLine::text)
                .containsExactly("Cellule 100 vers la carte " + OTHER_MAP + ", cellule 201");

        assertThat(console.execute(admin.id(), "TRIGGER DEL -1").lines()).singleElement()
                .extracting(ConsoleLine::text).asString().startsWith("Usage : TRIGGER");
        console.execute(admin.id(), "TRIGGER DEL");
        assertThat(teleporters.findAt(new MapPosition(START_MAP, 100))).isEmpty();
    }

    @Test
    void namesCommandsOnceAndResolvesAliases() {
        List<String> help = console.execute(admin.id(), "").lines().stream().map(ConsoleLine::text).toList();
        assertThat(help).extracting(line -> line.split(" ")[0]).startsWith("HELP", "FOR", "WHERE", "TELEPORT")
                .contains("DUNGEON").doesNotContain("TP").doesNotHaveDuplicates();
        assertThat(console.execute(admin.id(), "?").lines()).extracting(ConsoleLine::text).isEqualTo(help);
    }

    @Test
    void dungeonListsTheDungeonsAndLeadsIntoTheFirstRoom() {
        assertThat(console.execute(admin.id(), "DUNGEON").lines()).extracting(ConsoleLine::text)
                .containsExactly("2 : Blop (gardien sur la carte " + START_MAP + ", première salle " + OTHER_MAP + ")",
                        "3 : Blop Multicolore (gardien sur la carte " + START_MAP + ", première salle " + OTHER_MAP
                                + ")",
                        "1 : Bouftou (gardien sur la carte " + START_MAP + ", première salle " + OTHER_MAP + ")");

        ConsoleReply byName = console.execute(admin.id(), "donjon bouf");
        assertThat(byName.teleported()).hasValueSatisfying(teleported -> {
            assertThat(teleported.map().id()).isEqualTo(OTHER_MAP);
            assertThat(teleported.cellId()).isEqualTo(201);
        });
        assertThat(console.execute(admin.id(), "DUNGEON blop").teleported()).as("the exact name wins")
                .hasValueSatisfying(teleported -> assertThat(teleported.cellId()).isEqualTo(203));
        assertThat(console.execute(admin.id(), "DUNGEON 3").teleported())
                .hasValueSatisfying(teleported -> assertThat(teleported.cellId()).isEqualTo(205));
        assertThat(console.execute(admin.id(), "DUNGEON bl").lines()).singleElement()
                .extracting(ConsoleLine::text).isEqualTo("Plusieurs donjons : 2 Blop, 3 Blop Multicolore.");
        assertThat(console.execute(admin.id(), "DUNGEON tofu").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void teleportMovesTheGameMasterAndTellsBothMaps() {
        ConsoleReply reply = console.execute(admin.id(), "tp 10300 200");

        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(reply.teleported()).hasValueSatisfying(teleported -> {
            assertThat(teleported.map().id()).isEqualTo(OTHER_MAP);
            assertThat(teleported.cellId()).as("200 is blocked, 199 is its closest walkable neighbour")
                    .isIn(199, 201);
        });
        assertThat(neighbour.received()).containsExactly(new MapNotification.PlayerDisappeared(admin.id()));
        assertThat(presence.find(admin.id()).orElseThrow().mapId()).isEqualTo(OTHER_MAP);
        assertThat(characters.savedPosition(admin.id())).hasValueSatisfying(
                position -> assertThat(position.mapId()).isEqualTo(OTHER_MAP));
    }

    @Test
    void coordinatesFindTheMap() {
        assertThat(console.execute(admin.id(), "TPPOS -1 13").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(OTHER_MAP));
        assertThat(console.teleportOnWorldMap(admin.id(), 4, -19).teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(START_MAP));
        assertThat(console.execute(admin.id(), "goto 4,-19").teleported()).isPresent();
    }

    @Test
    void zoneChoosesBetweenMapsSharingCoordinates() {
        assertThat(console.execute(admin.id(), "TPPOS -1 13 incarnam").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(INCARNAM_MAP));
        assertThat(console.execute(admin.id(), "TPPOS -1,13 Continent Amaknien").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(OTHER_MAP));
        assertThat(console.execute(admin.id(), "TPPOS 7 7 wabbit").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(FAR_MAP + 1));
    }

    @Test
    void withoutZoneTheCurrentSuperAreaWinsOtherwiseTheChoiceIsAsked() {
        assertThat(console.execute(admin.id(), "TPPOS -1 13").teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(OTHER_MAP));

        assertThat(errorOf("TPPOS 7 7")).contains("Incarnam", "Île des Wabbits", "TPPOS 7 7 Incarnam");
        assertThat(errorOf("TPPOS 7 7 bonta")).contains("coordonnées 7,7 dans « bonta »");
    }

    @Test
    void worldMapDoubleClickNeverLeavesIncarnam() {
        console.execute(admin.id(), "TP " + INCARNAM_MAP);

        ConsoleReply refused = console.teleportOnWorldMap(admin.id(), 4, -19);
        assertThat(refused.teleported()).as("4,-19 is only on the continent").isEmpty();
        assertThat(refused.lines()).singleElement().extracting(ConsoleLine::text).asString()
                .contains("coordonnées 4,-19 dans « Zone de départ »");
        assertThat(presence.find(admin.id()).orElseThrow().mapId()).isEqualTo(INCARNAM_MAP);

        assertThat(console.teleportOnWorldMap(admin.id(), -1, 13).teleported()).hasValueSatisfying(
                teleported -> assertThat(teleported.map().id()).isEqualTo(INCARNAM_MAP));
        assertThat(console.execute(admin.id(), "TPPOS 4 -19").teleported()).as("the console may still leave")
                .hasValueSatisfying(teleported -> assertThat(teleported.map().id()).isEqualTo(START_MAP));
    }

    @Test
    void mistakesAreExplained() {
        assertThat(errorOf("TP 99999")).contains("carte 99999");
        assertThat(errorOf("TPPOS 50 50")).contains("coordonnées 50,50");
        assertThat(errorOf("TP 1")).contains("aucune cellule praticable");
        assertThat(errorOf("TP abc")).startsWith("Usage");
        assertThat(errorOf("DANSE")).contains("Commande inconnue");
        assertThat(errorOf("WIN")).as("no fight here").contains("pas en combat");
    }

    @Test
    void playersCannotUseTheConsole() {
        ConsoleReply reply = console.execute(player.id(), "TP 10300");
        assertThat(reply.teleported()).isEmpty();
        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::text).asString().contains("réservée");
        assertThat(console.teleportOnWorldMap(player.id(), -1, 13).teleported()).isEmpty();
        assertThat(presence.find(player.id()).orElseThrow().mapId()).isEqualTo(START_MAP);
    }

    @Test
    void whereShowsThePosition() {
        assertThat(console.execute(admin.id(), "where").lines()).singleElement().extracting(ConsoleLine::text)
                .asString().isEqualTo("Carte 7411 (4,-19 — Amakna, Le village), cellule 100");
    }

    @Test
    void temporaryGroupAppearsOnTheGameMasterCellUntilTheMapIsReloaded() {
        assertThat(successOf("MOBSPAWN 31 31:4 34")).contains("cellule 100", "Larve Bleue (31) niv. 4", "Tofu");

        MapNotification.InhabitantsAppeared appeared = (MapNotification.InhabitantsAppeared)
                neighbour.received().getFirst();
        MonsterGroup group = appeared.monsterGroups().getFirst();
        assertThat(group.temporary()).isTrue();
        assertThat(group.cellId()).isEqualTo(100);
        assertThat(group.members()).extracting(MonsterGroup.Member::level).hasSize(3).element(1).isEqualTo(4);
        assertThat(populations.ifPopulated(START_MAP).orElseThrow().monsterGroups()).containsExactly(group);

        neighbour.received().clear();
        assertThat(successOf("MOBRELOAD")).contains("0 groupe(s)");
        assertThat(neighbour.received()).containsExactly(new MapNotification.InhabitantRemoved(group.actorId()));
        assertThat(populations.ifPopulated(START_MAP).orElseThrow().monsterGroups()).isEmpty();
    }

    @Test
    void spawnRefusesUnknownMonstersAndLevels() {
        assertThat(errorOf("MOBSPAWN 31:5")).contains("Larve Bleue (31) n'existe qu'aux niveaux 2, 4, 6");
        assertThat(errorOf("MOBSPAWN 999")).contains("Aucun monstre numéro 999");
        assertThat(errorOf("MOBSPAWN")).startsWith("Usage");
        assertThat(errorOf("MOBSPAWN 31 31 31 31 31 31 31 31 31")).startsWith("Usage");
        assertThat(neighbour.received()).isEmpty();
    }

    @Test
    void npcsArePlacedAndRemovedInTheWorldDatabase() {
        assertThat(successOf("NPCADD 100 3")).contains("Garde (100) posé cellule 100, orientation 3");
        assertThat(npcs.findSpawnsOn(START_MAP)).containsExactly(
                new NpcSpawn(GUARD, new MapPosition(START_MAP, 100), Orientation.fromId(3).orElseThrow()));
        Npc npc = ((MapNotification.InhabitantsAppeared) neighbour.received().getFirst()).npcs().getFirst();
        assertThat(npc.cellId()).isEqualTo(100);

        assertThat(errorOf("NPCADD 100")).contains("occupe déjà");
        assertThat(errorOf("NPCADD 555")).contains("Aucun PNJ numéro 555");

        neighbour.received().clear();
        assertThat(successOf("NPCDEL")).contains("Garde (100) retiré de la cellule 100");
        assertThat(npcs.findSpawnsOn(START_MAP)).isEmpty();
        assertThat(neighbour.received()).containsExactly(new MapNotification.InhabitantRemoved(npc.actorId()));
        assertThat(errorOf("NPCDEL")).contains("Cette carte n'en a aucun");
    }

    @Test
    void npcAwayFromTheGameMasterIsRemovedByItsCell() {
        npcs.placeNpc(new NpcSpawn(GUARD, new MapPosition(START_MAP, 300), Orientation.DEFAULT));

        assertThat(errorOf("NPCDEL")).contains("Garde (100) cellule 300");
        assertThat(successOf("NPCDEL 300")).contains("retiré de la cellule 300");
        assertThat(npcs.findSpawnsOn(START_MAP)).isEmpty();
    }

    @Test
    void spawnRulesAndPoolAreShownChangedAndAppliedAtOnce() {
        assertThat(infoOf("MOBRULES")).contains("Aucune règle");
        assertThat(infoOf("MOBPOOL")).contains("Aucun monstre possible");

        assertThat(successOf("MOBPOOL ADD 31")).contains("niveau 2, 4, 6", "Règle créée : 3 groupe(s)",
                "3 groupe(s) de monstres");
        assertThat(neighbour.received()).singleElement().isInstanceOfSatisfying(
                MapNotification.InhabitantsAppeared.class,
                appeared -> assertThat(appeared.monsterGroups()).hasSize(3));
        successOf("MOBPOOL ADD 31 4");
        successOf("MOBRULES 5 2");
        assertThat(monsters.findRules(START_MAP)).contains(new MapMonsterRules(START_MAP, List.of(
                new MonsterGrade(LARVA, 2), new MonsterGrade(LARVA, 4), new MonsterGrade(LARVA, 6),
                new MonsterGrade(LARVA, 4)), 5, 2));
        assertThat(populations.ifPopulated(START_MAP).orElseThrow().monsterGroups()).hasSize(5)
                .allSatisfy(group -> assertThat(group.members()).hasSizeLessThanOrEqualTo(2));
        assertThat(infoOf("MOBRULES")).contains("5 groupe(s) à la fois, jusqu'à 2 monstre(s)", "1 monstre(s) possible");
        assertThat(console.execute(admin.id(), "MOBPOOL").lines()).extracting(ConsoleLine::text)
                .contains("Larve Bleue (31) : niveau 2, 4 (×2), 6");

        successOf("MOBPOOL DEL 31 4");
        assertThat(monsters.findRules(START_MAP).orElseThrow().pool()).extracting(MonsterGrade::level)
                .containsExactly(2, 6);
        assertThat(errorOf("MOBPOOL DEL 34")).contains("n'est pas dans le pool");
        assertThat(errorOf("MOBPOOL ADD 31 5")).contains("niveaux 2, 4, 6");
        assertThat(errorOf("MOBRULES 0 9")).startsWith("Usage");
        assertThat(errorOf("MOBPOOL KEEP 31")).startsWith("Usage");
    }

    private String successOf(String commandLine) {
        ConsoleReply reply = console.execute(admin.id(), commandLine);
        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        return reply.lines().getFirst().text();
    }

    private String infoOf(String commandLine) {
        ConsoleReply reply = console.execute(admin.id(), commandLine);
        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.INFO);
        return reply.lines().getFirst().text();
    }

    private String errorOf(String commandLine) {
        ConsoleReply reply = console.execute(admin.id(), commandLine);
        assertThat(reply.teleported()).isEmpty();
        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        return reply.lines().getFirst().text();
    }

    @Test
    void titleIsGrantedWornAndRedrawnForTheWholeMap() {
        ConsoleReply reply = console.execute(admin.id(), "TITLE 8 joueur");

        assertThat(reply.lines()).extracting(ConsoleLine::text)
                .containsExactly("Joueur porte désormais le titre « Pourfendeur de Bworker ».");
        OnlinePlayer titled = presence.find(player.id()).orElseThrow();
        assertThat(titled.title()).contains(new Title(8));
        GameNotification redrawn = new MapNotification.PlayerRedrawn(titled.toActor());
        assertThat(neighbour.received()).containsExactly(redrawn);
        assertThat(adminConnection.received()).containsExactly(redrawn);
    }

    @Test
    void titleWithAParameterNeedsIt() {
        assertThat(console.execute(admin.id(), "TITLE 1").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "TITLE 60:bouftou").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "TITLE 2:texte").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "TITLE 1:a;b").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "TITLE 99").lines()).singleElement()
                .extracting(ConsoleLine::text).isEqualTo("Aucun titre numéro 99. Tape TITLE pour la liste.");

        assertThat(console.execute(admin.id(), "TITLE 1:Joueur").lines()).extracting(ConsoleLine::text)
                .containsExactly("Gardien porte désormais le titre « Goule de Joueur ».");
        assertThat(presence.find(admin.id()).orElseThrow().title()).contains(new Title(1, "Joueur"));
    }

    @Test
    void titleListsTheCatalogAndTitlesListsWhatACharacterOwns() {
        assertThat(console.execute(admin.id(), "TITLE").lines()).extracting(ConsoleLine::text)
                .contains("1 : Goule de %1", "8 : Pourfendeur de Bworker");
        console.execute(admin.id(), "TITLE 2 joueur");
        console.execute(admin.id(), "TITLE 8 joueur");

        assertThat(console.execute(admin.id(), "TITLES joueur").lines()).extracting(ConsoleLine::text)
                .containsExactly("Titres de Joueur :", "2 : Vampyre", "8 : Pourfendeur de Bworker (porté)");
        assertThat(console.execute(admin.id(), "TITLES").lines()).extracting(ConsoleLine::text)
                .containsExactly("Gardien n'a aucun titre.");
    }

    @Test
    void emoteTeachesAnEmoteOfTheClient() {
        assertThat(console.execute(admin.id(), "EMOTE 10 joueur").lines()).extracting(ConsoleLine::text)
                .containsExactly("Joueur connaît l'attitude 10.");
        assertThat(emotes.of(player.id()).knows(10)).isTrue();
        assertThat(console.execute(admin.id(), "EMOTE 24").lines()).extracting(ConsoleLine::text)
                .containsExactly("Usage : EMOTE <numéro de 2 à 23> [personnage]");
    }

    @Test
    void titleOffAndDelTakeTheTitleAway() {
        console.execute(admin.id(), "TITLE 2 joueur");
        console.execute(admin.id(), "TITLE 8 joueur");

        console.execute(admin.id(), "TITLE OFF joueur");
        assertThat(presence.find(player.id()).orElseThrow().title()).isEmpty();
        assertThat(titleRepository.owned(player.id())).hasSize(2);

        console.execute(admin.id(), "TITLE 8 joueur");
        assertThat(console.execute(admin.id(), "TITLE DEL 8 joueur").lines()).extracting(ConsoleLine::text)
                .containsExactly("Joueur perd le titre 8.");
        assertThat(presence.find(player.id()).orElseThrow().title()).isEmpty();
        assertThat(titleRepository.owned(player.id())).containsExactly(new Title(2));
        assertThat(console.execute(admin.id(), "TITLE DEL 8 joueur").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void theWornTitleComesBackAtTheNextConnection() {
        console.execute(admin.id(), "TITLE 2 joueur");
        presence.remove(player.id());

        enterGame.enterGame(characters.findById(player.id()).orElseThrow(), new RecordingConnection(), false);

        assertThat(presence.find(player.id()).orElseThrow().title()).contains(new Title(2));
    }

    @Test
    void renameChangesTheNameEverywhere() {
        ConsoleReply reply = console.execute(admin.id(), "RENAME joueur bou-tal");

        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level)
                .isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(characters.findById(player.id()).orElseThrow().name().value()).isEqualTo("Bou-Tal");
        OnlinePlayer renamed = presence.find(player.id()).orElseThrow();
        assertThat(renamed.character().name().value()).isEqualTo("Bou-Tal");
        assertThat(neighbour.received()).containsExactly(new MapNotification.PlayerRedrawn(renamed.toActor()),
                new MapNotification.CharacterReloaded());
        assertThat(adminConnection.received()).containsExactly(
                new MapNotification.PlayerRedrawn(renamed.toActor()));
        assertThat(console.execute(admin.id(), "WHO").lines()).extracting(ConsoleLine::text)
                .contains("Bou-Tal, niveau 1, carte " + START_MAP + " cellule 100");
    }

    @Test
    void renameRenamesTheGameMasterWithASingleWordAndRefusesNamesThePacketsCannotCarry() {
        assertThat(console.execute(admin.id(), "RENAME Sentinelle").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(presence.find(admin.id()).orElseThrow().character().name().value()).isEqualTo("Sentinelle");

        assertThat(console.execute(admin.id(), "RENAME joueur sentinelle").lines()).extracting(ConsoleLine::text)
                .containsExactly("Un personnage s'appelle déjà Sentinelle.");
        assertThat(console.execute(admin.id(), "RENAME joueur Bou;Tal").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "RENAME joueur [Admin]Gardien-Chef-Supreme").lines())
                .singleElement().extracting(ConsoleLine::level).as("too long").isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "RENAME personne Nouveau").lines()).extracting(ConsoleLine::text)
                .containsExactly("Aucun personnage nommé personne.");
        assertThat(console.execute(admin.id(), "RENAME joueur JOUEUR").lines()).singleElement()
                .extracting(ConsoleLine::level).as("only the case changes").isEqualTo(ConsoleReply.Level.SUCCESS);
    }

    @Test
    void renameAcceptsAFreeNameForTheStaff() {
        assertThat(console.execute(admin.id(), "RENAME [Admin]Gardien").lines()).extracting(ConsoleLine::text)
                .containsExactly("Gardien s'appelle désormais [Admin]Gardien.");
        assertThat(characters.findById(admin.id()).orElseThrow().name().value()).isEqualTo("[Admin]Gardien");
        assertThat(console.execute(admin.id(), "RENAME joueur admin").lines()).extracting(ConsoleLine::text)
                .as("kept as typed").containsExactly("Joueur s'appelle désormais admin.");
    }

    @Test
    void renameWaitsForTheEndOfAFight() {
        presence.place(presence.find(player.id()).orElseThrow().inFight(true));

        assertThat(console.execute(admin.id(), "RENAME joueur Nouveau").lines()).extracting(ConsoleLine::text)
                .containsExactly("Joueur est en combat : renomme-le après.");
        assertThat(characters.findById(player.id()).orElseThrow().name().value()).isEqualTo("Joueur");
    }

    private String only(String commandLine) {
        return console.execute(admin.id(), commandLine).lines().stream().map(ConsoleLine::text)
                .reduce((left, right) -> left + " / " + right).orElse("");
    }

    @Test
    void theConsoleNeedsAPlayerInGame() {
        assertThat(console.execute(new CharacterId(999), "WHO").lines()).extracting(ConsoleLine::text)
                .containsExactly("Entre en jeu avant d'utiliser la console.");
    }

    @Test
    void anEmptyLineListsTheCommands() {
        ConsoleReply help = console.execute(admin.id(), "   ");

        assertThat(help.teleported()).isEmpty();
        assertThat(help.lines()).hasSizeGreaterThan(20).extracting(ConsoleLine::text)
                .anyMatch(line -> line.startsWith("TPPOS <x> <y> [zone] : "))
                .anyMatch(line -> line.startsWith("ITEMSETOF <objet> [exemplaires] [MAX] [personnage] : "));
    }

    @Test
    void aWronglyTypedCommandRecallsItsUsage() {
        assertThat(only("TPPOS")).isEqualTo("Usage : TPPOS <x> <y> [zone]");
        assertThat(only("TPPOS 4")).isEqualTo("Usage : TPPOS <x> <y> [zone]");
        assertThat(only("TPPOS a b")).isEqualTo("Usage : TPPOS <x> <y> [zone]");
        assertThat(only("ITEMSET"))
                .isEqualTo("Usage : ITEMSET <numéro> [MAX] [personnage], ou ITEMSET <nom> pour chercher");
        assertThat(only("ITEMSET panoplie inconnue")).isEqualTo("Aucune panoplie ne contient « panoplie inconnue ».");
        assertThat(only("ITEMSETOF")).isEqualTo("Usage : ITEMSETOF <objet> [exemplaires 1 à 10] [MAX] [personnage]");
        assertThat(only("ITEMSETOF abc")).isEqualTo("Usage : ITEMSETOF <objet> [exemplaires 1 à 10] [MAX] [personnage]");
        assertThat(only("ITEMSETOF 2025 0")).isEqualTo("Usage : ITEMSETOF <objet> [exemplaires 1 à 10] [MAX] [personnage]");
        assertThat(only("ITEMSETOF 2025 11"))
                .isEqualTo("Usage : ITEMSETOF <objet> [exemplaires 1 à 10] [MAX] [personnage]");
        assertThat(only("WIN maintenant")).isEqualTo("Usage : WIN");
        assertThat(only("WIN")).isEqualTo("Tu n'es pas en combat.");
        assertThat(only("GAGNER")).isEqualTo("Tu n'es pas en combat.");
    }
}
