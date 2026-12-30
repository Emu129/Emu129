package fr.emu129.application.service.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBots;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInteractiveObjects;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.SceneryMaps;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.UseInteractiveObjectService;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.Skill;

/** Deux frênes et un châtaignier sur une carte, et un bot de niveau 5. */
class BotArtisanTest {

    private static final int FOREST = 1;
    private static final int DESERT = 2;
    private static final int NEAR_ASH = 120;
    private static final int FAR_ASH = 400;
    private static final int CHESTNUT = 130;
    private static final String WALKABLE = "HhGaeaaaaa";
    private static final ItemTemplate WOOD = new ItemTemplate(InMemoryJobCatalog.ASH_WOOD, "Bois de Frêne", 38,
            ItemSuperType.RESOURCE, 1, 5, 10, List.of());

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryBots saved = new InMemoryBots();
    private final BotRoster roster = new BotRoster(saved);
    private final InMemoryCharacterRepository players = new InMemoryCharacterRepository();
    private final BotAwareCharacterRepository characters = new BotAwareCharacterRepository(players, roster);
    private final BotAwareInventoryRepository items = new BotAwareInventoryRepository(new InMemoryInventoryRepository(),
            roster);
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(), lives);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(WOOD,
            new ItemTemplate(InMemoryJobCatalog.PLANK, "Planche", 95, ItemSuperType.RESOURCE, 1, 5, 10, List.of()),
            new ItemTemplate(InMemoryJobCatalog.LUMBERJACK_AXE, "Hache", 19, ItemSuperType.WEAPON, 1, 10, 50, List.of()));
    private final InMemoryInteractiveObjects objects = new InMemoryInteractiveObjects()
            .graphic(7500, 1).skill(new Skill(InMemoryJobCatalog.CUT_ASH, 1, InMemoryJobCatalog.LUMBERJACK))
            .graphic(7501, 33).skill(new Skill(InMemoryJobCatalog.CUT_CHESTNUT, 33, InMemoryJobCatalog.LUMBERJACK));
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final BotAwareCharacterJobRepository practices = new BotAwareCharacterJobRepository(
            new InMemoryCharacterJobRepository(), roster);
    private final Jobs jobs = new Jobs(new InMemoryJobCatalog(), practices, presence, inventories, 1);
    private final UseInteractiveObjectService scenery = new UseInteractiveObjectService(presence, maps, objects,
            new TeleportService(presence, maps, characters, new RecordingEventPublisher()),
            new Gifts(templates, inventories, new SplittableRandom(1)), lives, scheduler, new SplittableRandom(1),
            breed -> new MapPosition(DESERT, 200), Optional.of(jobs), Optional.empty(), Optional.empty());
    private final BotArtisan artisan = new BotArtisan(jobs, new Workshops(jobs, inventories, templates,
            new SplittableRandom(4)), scenery, objects, maps, presence, inventories, templates, new SplittableRandom(2));
    private final CharacterId bot = roster.newCharacterId();

    BotArtisanTest() {
        StringBuilder forest = new StringBuilder(WALKABLE.repeat(479));
        SceneryMaps.placeObject(forest, NEAR_ASH, 7500);
        SceneryMaps.placeObject(forest, FAR_ASH, 7500);
        SceneryMaps.placeObject(forest, CHESTNUT, 7501);
        maps.saveAll(List.of(new GameMap(FOREST, "v", "", 15, 17, new MapCoordinates(0, 0, 0), forest.toString()),
                new GameMap(DESERT, "v", "", 15, 17, new MapCoordinates(1, 0, 0), WALKABLE.repeat(479))));
        PlayerCharacter character = draft("Abatteur").withId(bot);
        roster.add(new BotProfile(character, Inventory.EMPTY, Spellbook.EMPTY));
        enter(character, 105);
    }

    private static CharacterDraft draft(String name) {
        return new CharacterDraft(new AccountId(9), new CharacterName(name), Breed.IOP, Gender.MALE, new Level(5),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(FOREST, 105));
    }

    private void enter(PlayerCharacter character, int cell) {
        presence.place(new OnlinePlayer(character, Orientation.DEFAULT, new RecordingConnection(), false)
                .standingAt(new MapPosition(FOREST, cell), Orientation.DEFAULT));
    }

    private List<Integer> workCells() {
        return artisan.workAround(presence.find(bot).orElseThrow()).stream().map(BotLabour.Spot::cellId).toList();
    }

    private void give(ItemTemplate template, int quantity) {
        items.add(bot, new ItemDraft(template, quantity, Optional.empty(), List.of()));
    }

    @Test
    void itLearnsATradeOfItsRegionOnceAndKeepsIt() {
        artisan.learnTrade(bot, List.of(DESERT));
        assertThat(jobs.of(bot).isEmpty()).as("nothing to harvest there").isTrue();
        artisan.learnTrade(bot, List.of(DESERT, FOREST));
        CharacterJob job = jobs.of(bot).find(InMemoryJobCatalog.LUMBERJACK).orElseThrow();
        assertThat(job.level()).as("no better than its own level").isBetween(1, 5);
        artisan.learnTrade(bot, List.of(FOREST));
        assertThat(jobs.of(bot).all()).containsExactly(job);
        assertThat(new BotRoster(saved).find(bot).orElseThrow().jobs().all()).as("after a restart").containsExactly(job);
        assertThat(practices.forget(bot, job.jobId())).isFalse();
    }

    @Test
    void itHarvestsLikeAPlayerWithAToolItCannotSell() {
        jobs.learn(bot, InMemoryJobCatalog.LUMBERJACK);
        assertThat(workCells()).as("the chestnut tree asks for level 10").containsExactly(NEAR_ASH, FAR_ASH);
        BotLabour.Spot ash = artisan.workAround(presence.find(bot).orElseThrow()).getFirst();
        assertThat(artisan.harvest(bot, ash)).isEqualTo(Duration.ofMillis(11_900));
        assertThat(items.load(bot).items()).singleElement().matches(Item::isBound).matches(Item::isEquipped);
        assertThat(workCells()).as("already cut").containsExactly(FAR_ASH);
        assertThat(artisan.harvest(bot, ash)).isEqualTo(Duration.ZERO);

        scheduler.runNext();
        assertThat(items.load(bot).owned(WOOD.id())).isBetween(1, 2);
        assertThat(jobs.of(bot).find(InMemoryJobCatalog.LUMBERJACK).orElseThrow().experience()).isEqualTo(10);
    }

    @Test
    void itLeavesToPlayersWhatTheyStandBy() {
        jobs.learn(bot, InMemoryJobCatalog.LUMBERJACK);
        BotLabour.Spot ash = artisan.workAround(presence.find(bot).orElseThrow()).getFirst();
        PlayerCharacter player = players.add(draft("Joueur"));
        enter(player, NEAR_ASH + 15);
        assertThat(workCells()).containsExactly(FAR_ASH);
        assertThat(artisan.harvest(bot, ash)).as("he came first").isEqualTo(Duration.ZERO);
    }

    @Test
    void itMakesWhatItCanAndKnowsWhatItLacks() {
        assertThat(artisan.wantedBy(bot)).as("no trade").isEmpty();
        artisan.craft(bot);
        jobs.setLevel(bot, InMemoryJobCatalog.LUMBERJACK, 9);
        long before = jobs.of(bot).find(InMemoryJobCatalog.LUMBERJACK).orElseThrow().experience();
        assertThat(artisan.keptBy(bot)).containsExactly(WOOD.id());
        assertThat(artisan.wantedBy(bot)).isEqualTo(Map.of(WOOD.id(), 6));
        give(WOOD, 1);
        artisan.craft(bot);
        assertThat(items.load(bot).owned(WOOD.id())).as("not enough for one").isEqualTo(1);
        assertThat(artisan.wantedBy(bot)).isEqualTo(Map.of(WOOD.id(), 5));

        give(WOOD, 40);
        artisan.craft(bot);
        assertThat(items.load(bot).owned(WOOD.id())).as("ten at a time").isEqualTo(21);
        assertThat(items.load(bot).owned(InMemoryJobCatalog.PLANK)).as("some of them fail").isBetween(1, 10);
        assertThat(jobs.of(bot).find(InMemoryJobCatalog.LUMBERJACK).orElseThrow().experience()).isGreaterThan(before);
    }
}
