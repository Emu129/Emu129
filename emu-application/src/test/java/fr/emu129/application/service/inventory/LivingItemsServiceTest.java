package fr.emu129.application.service.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryHouses;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryOwnedHouses;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.SelectCharacterService;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.house.Homes;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.LivingItem;
import fr.emu129.domain.item.PetDiet;
import fr.emu129.domain.item.PetFood;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** Un joueur associe un Obvijevan à sa coiffe, le nourrit, change son apparence et le dissocie. */
class LivingItemsServiceTest {

    private static final int MAP = 7411;
    private static final ItemTemplate OBVIJEVAN = new ItemTemplate(9234, "Chapeau Obvijevan", 113,
            ItemSuperType.LIVING_ITEM, 1, 1, 1, List.of(ItemEffect.fixed(971, 1), ItemEffect.fixed(972, 1),
            ItemEffect.fixed(973, 10), ItemEffect.fixed(974, 1)));
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5,
            1000, List.of());
    private static final ItemTemplate GELOHAT = new ItemTemplate(2447, "Gelocoiffe", 16, ItemSuperType.HAT, 40, 5,
            3000, List.of());

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(OBVIJEVAN, HAT, GELOHAT);
    private final Spellbooks spellbooks = new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            spellbooks, inventories);
    private final ManageInventoryService manage = new ManageInventoryService(presence, inventories, templates,
            new Consumables(presence, lives, new Energies(characters, presence), progressions, spellbooks,
                    new Jobs(new InMemoryJobCatalog(), new InMemoryCharacterJobRepository(), presence, inventories, 1),
                    inventories,
                    new Gifts(templates, inventories, new SplittableRandom(1)),
                    new SavePoints(characters, new MapPosition(MAP, 311)),
                    new Homes(new InMemoryHouses(), new InMemoryOwnedHouses()),
                    new TeleportService(presence, maps, characters, events), maps, new SplittableRandom(1)));
    private final LivingItemsService living = new LivingItemsService(presence, inventories, templates, clock);
    private final RecordingConnection connection = new RecordingConnection();
    private final RecordingConnection neighbour = new RecordingConnection();
    private final PlayerCharacter player;
    private final Item obvijevan;
    private final Item hat;

    LivingItemsServiceTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(479))));
        EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
                new MapPosition(MAP, 311));
        player = character("Joueur");
        obvijevan = inventoryRepository.add(player.id(), new ItemDraft(OBVIJEVAN, 1, Optional.empty(),
                OBVIJEVAN.effects()));
        hat = inventoryRepository.add(player.id(), new ItemDraft(HAT, 1, Optional.of(EquipmentSlot.HAT), List.of()));
        enterGame.enterGame(player, connection, false);
        enterGame.enterGame(character("Voisin"), neighbour, false);
        connection.received().clear();
        neighbour.received().clear();
    }

    private PlayerCharacter character(String name) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(MAP, 100)));
    }

    private Item stored(ItemId id) {
        return inventoryRepository.load(player.id()).find(id).orElseThrow();
    }

    private LivingItem hatState() {
        return LivingItem.of(stored(hat.id())).orElseThrow();
    }

    private Item food(ItemTemplate template) {
        return inventoryRepository.add(player.id(), new ItemDraft(template, 1, Optional.empty(), List.of()));
    }

    @Test
    void droppingTheObvijevanOnTheWornHatAssociatesIt() {
        InventoryResult result = manage.moveItem(player.id(), obvijevan.id().value(), EquipmentSlot.HAT.position());

        assertThat(result).isEqualTo(new InventoryResult.Done());
        assertThat(inventoryRepository.load(player.id()).find(obvijevan.id())).isEmpty();
        assertThat(hatState()).isEqualTo(new LivingItem(9234, 16, 1, 1, LivingItem.Mood.SATISFIED, Optional.empty()));
        assertThat(connection.received()).contains(new ItemNotification.ItemRemoved(obvijevan.id()),
                new ItemNotification.ItemChanged(stored(hat.id())));
        Accessories look = presence.find(player.id()).orElseThrow().accessories();
        assertThat(look.hat()).hasValue(9234);
        assertThat(look.livingHat()).contains(new Accessories.LivingLook(16, 1));
        assertThat(neighbour.received()).contains(new MapNotification.AccessoriesChanged(player.id(), look));
    }

    @Test
    void anObvijevanIsNotWornDirectly() {
        manage.moveItem(player.id(), hat.id().value(), -1);

        assertThat(manage.moveItem(player.id(), obvijevan.id().value(), EquipmentSlot.HAT.position()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.LIVING_ITEM_NEEDS_HOST));
        assertThat(manage.moveItem(player.id(), obvijevan.id().value(), EquipmentSlot.CAPE.position()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.LIVING_ITEM_NEEDS_HOST));
    }

    @Test
    void feedingTwiceInTwelveHoursMakesItFat() {
        manage.moveItem(player.id(), obvijevan.id().value(), EquipmentSlot.HAT.position());
        Item first = food(GELOHAT);
        Item second = food(HAT);
        Item third = food(HAT);

        assertThat(living.feed(player.id(), hat.id().value(), first.id().value())).isEqualTo(new InventoryResult.Done());
        assertThat(hatState().experience()).isEqualTo(21);
        assertThat(hatState().lastMeal()).contains(clock.instant());
        assertThat(inventoryRepository.load(player.id()).find(first.id())).isEmpty();

        clock.advance(Duration.ofHours(2));
        living.feed(player.id(), hat.id().value(), second.id().value());
        assertThat(hatState().mood()).isEqualTo(LivingItem.Mood.FAT);
        assertThat(living.feed(player.id(), hat.id().value(), third.id().value()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.LIVING_ITEM_NOT_HUNGRY));
        assertThat(inventoryRepository.load(player.id()).find(third.id())).as("not eaten").isPresent();

        clock.advance(Duration.ofHours(12));
        assertThat(living.feed(player.id(), hat.id().value(), third.id().value())).isEqualTo(new InventoryResult.Done());
        assertThat(hatState().mood()).isEqualTo(LivingItem.Mood.SATISFIED);
    }

    @Test
    void choosesAnUnlockedSkinSeenByEveryone() {
        manage.moveItem(player.id(), obvijevan.id().value(), EquipmentSlot.HAT.position());
        living.feed(player.id(), hat.id().value(), food(GELOHAT).id().value());
        neighbour.received().clear();

        assertThat(living.changeSkin(player.id(), hat.id().value(), 4))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM));
        assertThat(living.changeSkin(player.id(), hat.id().value(), 2)).isEqualTo(new InventoryResult.Done());

        assertThat(hatState().skin()).isEqualTo(2);
        assertThat(neighbour.received()).singleElement().isInstanceOfSatisfying(
                MapNotification.AccessoriesChanged.class, changed -> assertThat(changed.accessories().livingHat())
                        .contains(new Accessories.LivingLook(16, 2)));
    }

    @Test
    void dissociationGivesTheObvijevanBack() {
        manage.moveItem(player.id(), obvijevan.id().value(), EquipmentSlot.HAT.position());
        living.feed(player.id(), hat.id().value(), food(GELOHAT).id().value());

        assertThat(living.dissociate(player.id(), hat.id().value())).isEqualTo(new InventoryResult.Done());

        assertThat(stored(hat.id()).effects()).isEmpty();
        assertThat(presence.find(player.id()).orElseThrow().accessories().hat()).hasValue(HAT.id());
        Item back = inventoryRepository.load(player.id()).items().stream().filter(LivingItem::isLivingItem)
                .findFirst().orElseThrow();
        assertThat(LivingItem.of(back).orElseThrow().experience()).isEqualTo(21);
        assertThat(back.slot()).isEmpty();
        assertThat(living.dissociate(player.id(), hat.id().value()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM));
    }

    @Test
    void itIsLeanAtTheNextLoginAfterThreeDaysWithoutFood() {
        manage.moveItem(player.id(), obvijevan.id().value(), EquipmentSlot.HAT.position());
        living.feed(player.id(), hat.id().value(), food(GELOHAT).id().value());
        clock.advance(Duration.ofDays(3));

        new SelectCharacterService(characters, inventoryRepository, inventories, events, spellbooks, Optional.empty(), clock)
                .selectCharacter(new AccountId(1), player.id()).orElseThrow();

        assertThat(hatState().mood()).isEqualTo(LivingItem.Mood.LEAN);
    }

    @Test
    void foodDroppedOnTheWornPetIsEaten() {
        ItemTemplate seeds = new ItemTemplate(287, "Graine de Sésame", 34, ItemSuperType.OTHER, 1, 1, 1, List.of());
        ItemTemplate ghost = new ItemTemplate(7542, "Fantôme", 90, ItemSuperType.OTHER, 1, 1, 1, List.of());
        ItemTemplate bwak = new ItemTemplate(2077, "Bwak de Terre", 18, ItemSuperType.PET, 1, 1, 1, List.of())
                .raisedWith(new PetDiet(80, Optional.of(new PetDiet.MealTimes(Duration.ofHours(11),
                        Duration.ofHours(36))), OptionalInt.of(ghost.id()),
                        List.of(new PetFood(118, PetFood.Kind.ITEM, seeds.id(), 1))));
        templates.save(seeds, ghost, bwak);
        Item pet = inventoryRepository.add(player.id(), new ItemDraft(bwak, 1, Optional.of(EquipmentSlot.PET),
                List.of()));

        Item meal = food(seeds);
        assertThat(manage.moveItem(player.id(), meal.id().value(), EquipmentSlot.PET.position()))
                .isEqualTo(new InventoryResult.Done());
        assertThat(manage.moveItem(player.id(), food(GELOHAT).id().value(), EquipmentSlot.PET.position()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.PET_DISLIKES_FOOD));

        assertThat(inventoryRepository.load(player.id()).find(meal.id())).isEmpty();
        assertThat(connection.received()).contains(new ItemNotification.ItemChanged(stored(pet.id())),
                new ItemNotification.PetReacted(Pets.Reaction.ENJOYED));

        PetCare care = new PetCare(inventories, templates, presence, clock);
        for (int defeat = 0; defeat < 10; defeat++) {
            care.fightLost(player.id());
        }
        assertThat(connection.received()).contains(new ItemNotification.PetReacted(Pets.Reaction.DIED));
        assertThat(inventoryRepository.load(player.id()).items()).extracting(Item::template).contains(ghost)
                .doesNotContain(bwak);
        assertThat(presence.find(player.id()).orElseThrow().accessories().pet()).isEmpty();
    }
}
