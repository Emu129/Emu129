package fr.emu129.application.service.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryHouses;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryLaidObjectRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.in.item.InventoryResult.Reason;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.GroundItem;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.LivingItem;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Orientation;

class GroundItemsServiceTest {

    private static final int MAP = 7411;
    private static final int START = 100;
    private static final ItemTemplate BREAD = new ItemTemplate(468, "Pain", 33, ItemSuperType.CONSUMABLE, 1, 1, 15,
            List.of());
    private static final ItemTemplate LETTER = new ItemTemplate(470, "Lettre", 24, ItemSuperType.QUEST, 1, 1, 0,
            List.of());
    private static final ItemTemplate ANVIL = new ItemTemplate(471, "Enclume", 15, ItemSuperType.RESOURCE, 1, 900, 0,
            List.of());

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryInventoryRepository items = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(),
            new Lives(characters, presence, new TestClock()));
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(MAP, START));
    private final ManualFightScheduler timers = new ManualFightScheduler();
    private final GroundItemsService ground = new GroundItemsService(presence, inventories, maps,
            new InMemoryTeleporters(), new InMemoryLaidObjectRepository(), new InMemoryHouses(), timers);
    private final RecordingConnection thrower = new RecordingConnection();
    private final RecordingConnection passerBy = new RecordingConnection();
    private final PlayerCharacter owner;
    private final PlayerCharacter other;

    GroundItemsServiceTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(479))));
        owner = enter("Semeur", thrower);
        other = enter("Passant", passerBy);
    }

    private PlayerCharacter enter(String name, RecordingConnection connection) {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, START)));
        enterGame.enterGame(character, connection, false);
        return character;
    }

    private long give(ItemTemplate template, int quantity, ItemEffect... effects) {
        inventories.give(owner.id(), template, quantity, List.of(effects));
        thrower.received().clear();
        return bagOf(owner).getLast().id().value();
    }

    private List<Item> bagOf(PlayerCharacter character) {
        return items.load(character.id()).items();
    }

    private void standOn(PlayerCharacter character, int cellId) {
        presence.place(presence.find(character.id()).orElseThrow()
                .standingAt(new MapPosition(MAP, cellId), Orientation.DEFAULT));
    }

    @Test
    void theFirstToWalkOnADroppedItemGetsItOnce() {
        long bread = give(BREAD, 5, ItemEffect.fixed(110, 7));

        assertThat(ground.drop(owner.id(), bread, 3)).isEqualTo(new InventoryResult.Done());

        assertThat(bagOf(owner)).singleElement().extracting(Item::quantity).isEqualTo(2);
        GroundItem lying = ground.itemsAround(other.id()).getFirst();
        assertThat(lying.cellId()).isNotEqualTo(START);
        assertThat(passerBy.received()).contains(new GameNotification.GroundItemsShown(List.of(lying)));

        standOn(other, lying.cellId());
        standOn(owner, lying.cellId());
        ground.pickUp(other.id());
        ground.pickUp(owner.id());

        assertThat(bagOf(other)).singleElement().satisfies(item -> {
            assertThat(item.quantity()).isEqualTo(3);
            assertThat(item.effects()).containsExactly(ItemEffect.fixed(110, 7));
        });
        assertThat(bagOf(owner)).singleElement().extracting(Item::quantity).isEqualTo(2);
        assertThat(thrower.received()).contains(new GameNotification.GroundItemGone(lying.cellId()));

        ground.drop(owner.id(), bread, 1);
        timers.runNext();
        assertThat(ground.itemsAround(owner.id())).as("the first timer leaves the newer item alone").hasSize(1);
        timers.runNext();
        assertThat(ground.itemsAround(owner.id())).isEmpty();
        assertThat(timers.delays()).isEmpty();
    }

    @Test
    void moreThanOwnedDropsNoMoreThanOwned() {
        long bread = give(BREAD, 5);

        ground.drop(owner.id(), bread, 5000);

        assertThat(bagOf(owner)).isEmpty();
        assertThat(ground.itemsAround(owner.id())).singleElement().extracting(GroundItem::quantity).isEqualTo(5);
        assertThat(timers.delays()).containsExactly(Duration.ofMinutes(10));
        assertThat(ground.drop(owner.id(), bread, 1)).isEqualTo(new InventoryResult.Refused(Reason.UNKNOWN_ITEM));
    }

    @Test
    void anItemTooHeavyStaysOnTheGround() {
        long anvils = give(ANVIL, 2);
        ground.drop(owner.id(), anvils, 2);
        int cellId = ground.itemsAround(owner.id()).getFirst().cellId();
        standOn(other, cellId);

        assertThat(ground.pickUp(other.id())).isEqualTo(new InventoryResult.Refused(Reason.INVENTORY_FULL));

        assertThat(bagOf(other)).isEmpty();
        assertThat(ground.itemsAround(other.id())).hasSize(1);
    }

    @Test
    void boundAndQuestItemsAreNotDropped() {
        long letter = give(LETTER, 1);
        long bound = give(BREAD, 1, ItemEffect.fixed(LivingItem.NOT_EXCHANGEABLE_EFFECT, 1));

        assertThat(ground.drop(owner.id(), letter, 1)).isEqualTo(new InventoryResult.Refused(Reason.NOT_DROPPABLE));
        assertThat(ground.drop(owner.id(), bound, 1)).isEqualTo(new InventoryResult.Refused(Reason.NOT_DROPPABLE));
        assertThat(ground.drop(owner.id(), bound, -1)).isEqualTo(new InventoryResult.Refused(Reason.UNKNOWN_ITEM));
        assertThat(bagOf(owner)).hasSize(2);
        assertThat(ground.itemsAround(owner.id())).isEmpty();
    }

    @Test
    void thereIsNoRoomLeftOnceEveryCellAroundIsTaken() {
        long bread = give(BREAD, 50);
        InventoryResult result = new InventoryResult.Done();
        int dropped = 0;
        while (result instanceof InventoryResult.Done && dropped < 50) {
            result = ground.drop(owner.id(), bread, 1);
            dropped++;
        }

        assertThat(result).isEqualTo(new InventoryResult.Refused(Reason.NO_ROOM_ON_GROUND));
        assertThat(ground.itemsAround(owner.id())).hasSize(dropped - 1).extracting(GroundItem::cellId)
                .doesNotHaveDuplicates();
        assertThat(bagOf(owner)).singleElement().extracting(Item::quantity).isEqualTo(50 - dropped + 1);
    }
}
