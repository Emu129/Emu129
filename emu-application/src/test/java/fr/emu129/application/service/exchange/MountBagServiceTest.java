package fr.emu129.application.service.exchange;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryMountBagRepository;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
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
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountBag;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;

/** Un cavalier confie des objets à sa dragodinde de niveau 1, qui porte 515 pods. */
class MountBagServiceTest {

    private static final int FIELD = 7411;
    private static final ItemTemplate STONE = new ItemTemplate(1, "Pierre", 34, ItemSuperType.RESOURCE, 1, 100, 1,
            List.of());
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5,
            1000, List.of(new ItemEffect(125, 10, 20)));

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final MapPopulations populations = new MapPopulations(new InMemoryNpcRepository(),
            new InMemoryMonsterRepository(), new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)));
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(FIELD, 311));
    private final ExchangeService exchange = new ExchangeService(presence, maps, populations,
            new InMemoryItemTemplates().save(STONE, HAT), inventories, new InMemoryBankRepository(),
            new SplittableRandom(7));
    private final InMemoryMountRepository mounts = new InMemoryMountRepository();
    private final InMemoryMountBagRepository repository = new InMemoryMountBagRepository();
    private final MountBagService bags = new MountBagService(exchange, presence, mounts, repository, inventories);
    private final RecordingConnection connection = new RecordingConnection();
    private final PlayerCharacter rider;

    MountBagServiceTest() {
        maps.saveAll(List.of(new GameMap(FIELD, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        rider = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Cavalier"), Breed.IOP,
                Gender.MALE, new Level(60), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(0),
                new MapPosition(FIELD, 100)));
        enterGame.enterGame(rider, connection);
        connection.received().clear();
    }

    private Mount equipMount() {
        return mounts.create(rider.id(), new MountModel(3, "Dragodinde Ebène", 7808, List.of()), Gender.MALE,
                MountPlace.EQUIPPED);
    }

    private Item give(ItemTemplate template, int quantity, ItemEffect... effects) {
        return inventoryRepository.add(rider.id(),
                new ItemDraft(template, quantity, Optional.empty(), List.of(effects)));
    }

    private List<Integer> carriedBy(Mount mount) {
        return repository.load(mount.id()).items().stream().map(Item::quantity).toList();
    }

    private List<Integer> bagOfRider() {
        return inventoryRepository.load(rider.id()).items().stream().map(Item::quantity).toList();
    }

    private static GameNotification notice(MountNotice notice) {
        return new CharacterNotification.MountChanged(notice);
    }

    @Test
    void opensOnlyWithAnEquippedMountAndOneWindowAtATime() {
        assertThat(bags.open(rider.id())).isEmpty();
        assertThat(bags.isOpen(rider.id())).isFalse();

        equipMount();
        assertThat(bags.open(rider.id())).map(MountBag::maxPods).contains(515);
        assertThat(bags.isOpen(rider.id())).isTrue();
        assertThat(bags.open(rider.id())).as("already open").isEmpty();

        exchange.leave(rider.id());
        assertThat(bags.isOpen(rider.id())).isFalse();
    }

    @Test
    void carriesItemsWithTheirEffectsAndGivesThemBack() {
        Mount mount = equipMount();
        Item hat = give(HAT, 1, ItemEffect.fixed(125, 17));
        bags.open(rider.id());

        bags.deposit(rider.id(), hat.id().value(), 1);

        assertThat(bagOfRider()).isEmpty();
        Item carried = repository.load(mount.id()).items().getFirst();
        assertThat(carried.effects()).containsExactly(ItemEffect.fixed(125, 17));
        assertThat(connection.received()).contains(new ExchangeNotification.BankItemChanged(carried),
                notice(new MountNotice.LoadChanged(5, 515)));

        bags.withdraw(rider.id(), carried.id().value(), 3);

        assertThat(carriedBy(mount)).isEmpty();
        assertThat(inventoryRepository.load(rider.id()).items()).singleElement()
                .extracting(Item::effects).isEqualTo(List.of(ItemEffect.fixed(125, 17)));
        assertThat(connection.received()).contains(new ExchangeNotification.BankItemRemoved(carried.id()),
                notice(new MountNotice.LoadChanged(0, 515)));
    }

    @Test
    void takesOnlyWhatItCanCarry() {
        Mount mount = equipMount();
        Item stones = give(STONE, 8);
        bags.open(rider.id());

        bags.deposit(rider.id(), stones.id().value(), 8);
        assertThat(carriedBy(mount)).containsExactly(5);
        assertThat(bagOfRider()).containsExactly(3);
        assertThat(connection.received()).doesNotContain(notice(new MountNotice.BagFull()));

        bags.deposit(rider.id(), stones.id().value(), 1);
        assertThat(carriedBy(mount)).containsExactly(5);
        assertThat(connection.received()).contains(notice(new MountNotice.BagFull()));
    }

    @Test
    void takesSeveralItemsAtOnce() {
        Mount mount = equipMount();
        Item stones = give(STONE, 2);
        Item hat = give(HAT, 1);
        Set<Long> both = Set.of(stones.id().value(), hat.id().value());
        bags.open(rider.id());
        bags.deposit(rider.id(), stones.id().value(), 1);

        bags.depositAll(rider.id(), true, both);
        assertThat(carriedBy(mount)).as("only what it already carries").containsExactly(2);

        bags.depositAll(rider.id(), false, both);
        assertThat(carriedBy(mount)).containsExactly(2, 1);
        assertThat(bagOfRider()).isEmpty();
    }

    @Test
    void nothingMovesOnceClosed() {
        Mount mount = equipMount();
        Item stones = give(STONE, 2);
        bags.open(rider.id());
        exchange.leave(rider.id());

        bags.deposit(rider.id(), stones.id().value(), 2);

        assertThat(carriedBy(mount)).isEmpty();
        assertThat(bagOfRider()).containsExactly(2);
    }
}
