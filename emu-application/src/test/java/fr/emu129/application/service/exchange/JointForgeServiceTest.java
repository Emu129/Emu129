package fr.emu129.application.service.exchange;

import static fr.emu129.application.fake.InMemoryJobCatalog.ASH_WOOD;
import static fr.emu129.application.fake.InMemoryJobCatalog.DAGGER_SMITH;
import static fr.emu129.application.fake.InMemoryJobCatalog.DAGGER_SMITHMAGUS;
import static fr.emu129.application.fake.InMemoryJobCatalog.DAGGER_TYPE;
import static fr.emu129.application.fake.InMemoryJobCatalog.FO;
import static fr.emu129.application.fake.InMemoryJobCatalog.REFORGE_DAGGER;
import static fr.emu129.application.fake.InMemoryJobCatalog.SMITHMAGUS_HAMMER;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInteractiveObjects;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.exchange.JointCraftUseCase.Request;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.JointCraftEvent;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.Workshops;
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
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.Crafting;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Skill;

/** Un forgemage devant son établi améliore la dague d'un client, qui apporte aussi les runes et paie. */
class JointForgeServiceTest {

    private static final int MAP = 7411;
    private static final int BENCH_GRAPHIC = 0;
    private static final int BENCH_TYPE = 2;
    private static final int DAGGER = 40;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final InMemoryCharacterJobRepository jobRepository = new InMemoryCharacterJobRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives, new InMemoryMountRepository(), jobRepository);
    private final Jobs jobs = new Jobs(new InMemoryJobCatalog(), jobRepository, presence, inventories, 1);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(
            resource(ASH_WOOD), resource(FO.templateId()), resource(Crafting.SIGNATURE_RUNE),
            new ItemTemplate(DAGGER, "Dague", DAGGER_TYPE, ItemSuperType.WEAPON, 1, 10, 50, List.of()),
            new ItemTemplate(SMITHMAGUS_HAMMER, "Marteau", 20, ItemSuperType.WEAPON, 1, 10, 50, List.of()));
    /** 0 réussit toujours, 99 rate une recette qui n'est pas sûre. */
    private int roll;
    private final RandomGenerator dice = new RandomGenerator() {
        @Override
        public long nextLong() {
            return 0;
        }

        @Override
        public int nextInt(int bound) {
            return roll;
        }
    };
    private final Workshops workshops = new Workshops(jobs, inventories, templates, dice);
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final ExchangeService exchanges = new ExchangeService(presence, maps,
            new MapPopulations(new InMemoryNpcRepository(), new InMemoryMonsterRepository(), new InMemoryTeleporters(),
                    new MapPopulator(new SplittableRandom(1))),
            templates, inventories, new InMemoryBankRepository(), new SplittableRandom(1), Optional.of(workshops),
            Runnable::run, scheduler);
    private final InMemoryInteractiveObjects objects = new InMemoryInteractiveObjects()
            .graphic(BENCH_GRAPHIC, BENCH_TYPE).skill(new Skill(REFORGE_DAGGER, BENCH_TYPE, DAGGER_SMITHMAGUS));
    private final JointCraftService crafts = new JointCraftService(exchanges, presence, inventories, jobs, workshops,
            maps, objects, scheduler);
    private final JointForgeService forges = new JointForgeService(exchanges, presence, inventories, workshops,
            scheduler);
    private final RecordingConnection crafterConnection = new RecordingConnection();
    private final RecordingConnection clientConnection = new RecordingConnection();
    private final PlayerCharacter crafter;
    private final PlayerCharacter client;

    JointForgeServiceTest() {
        // L'établi est sur la cellule 100.
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(100) + "HhGaeaacaa" + "HhGaeaaaaa".repeat(378))));
        crafter = enter("Forgemage", 101, crafterConnection);
        client = enter("Client", 300, clientConnection);
    }

    private static ItemTemplate resource(int id) {
        return new ItemTemplate(id, "Ressource " + id, 38, ItemSuperType.RESOURCE, 1, 5, 10, List.of());
    }

    private PlayerCharacter enter(String name, int cell, RecordingConnection connection) {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(1_000),
                new MapPosition(MAP, cell)));
        new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(), characters,
                new MapPosition(MAP, 311)).enterGame(character, connection, false);
        return character;
    }

    private Item give(PlayerCharacter owner, int templateId, int quantity) {
        ItemTemplate template = templates.findById(templateId).orElseThrow();
        Inventory inventory = inventories.of(owner.id());
        return inventories.apply(owner.id(), inventory, inventory.add(template, quantity, List.of())).items().stream()
                .filter(item -> item.template().id() == templateId).findFirst().orElseThrow();
    }

    private int quantityOf(PlayerCharacter owner, int templateId) {
        return inventories.of(owner.id()).items().stream().filter(item -> item.template().id() == templateId)
                .mapToInt(Item::quantity).sum();
    }

    private long kamasOf(PlayerCharacter owner) {
        return inventories.kamasOf(owner.id()).orElseThrow().amount();
    }

    private void takeTheHammer() {
        jobs.setLevel(crafter.id(), DAGGER_SMITH, 65);
        jobs.learn(crafter.id(), DAGGER_SMITHMAGUS);
        Item hammer = give(crafter, SMITHMAGUS_HAMMER, 1);
        inventories.apply(crafter.id(), inventories.of(crafter.id()),
                List.of(new InventoryChange.Moved(hammer.id(), Optional.of(EquipmentSlot.WEAPON))));
    }

    private void openTogether() {
        takeTheHammer();
        assertThat(crafts.request(crafter.id(), client.id().value(), REFORGE_DAGGER, true)).isEqualTo(Request.SENT);
        assertThat(crafts.accept(client.id())).isTrue();
        crafterConnection.received().clear();
        clientConnection.received().clear();
    }

    /** Le client confie sa dague et ses runes, contre 100 kamas, et l'artisan les pose sur l'établi. */
    private void handOver(Item dagger, Item runes, int count) {
        forges.changeBag(client.id(), dagger.id().value(), 1, true);
        forges.changeBag(client.id(), runes.id().value(), count, true);
        crafts.payWithKamas(client.id(), CraftPayment.ALWAYS, 100);
        forges.lockBag(client.id(), true);
        forges.moveOnBench(crafter.id(), dagger.id().value(), 1, true);
        forges.moveOnBench(crafter.id(), runes.id().value(), count, true);
    }

    private static JointCraftEvent.ForgeChanged lastForge(RecordingConnection connection) {
        return connection.received().stream()
                .filter(JobNotification.JointCraftChanged.class::isInstance)
                .map(notification -> ((JobNotification.JointCraftChanged) notification).event())
                .filter(JointCraftEvent.ForgeChanged.class::isInstance)
                .map(JointCraftEvent.ForgeChanged.class::cast)
                .reduce((first, second) -> second).orElseThrow();
    }

    private Item daggerOfTheClient() {
        return inventories.of(client.id()).items().stream().filter(item -> item.template().id() == DAGGER)
                .findFirst().orElseThrow();
    }

    @Test
    void theClientFillsAndLocksTheBagBeforeTheCrafterWorks() {
        openTogether();
        Item dagger = give(client, DAGGER, 1);
        Item runes = give(client, FO.templateId(), 5);
        Item wood = give(client, ASH_WOOD, 1);
        Item other = give(crafter, FO.templateId(), 5);
        crafterConnection.received().clear();

        forges.changeBag(client.id(), wood.id().value(), 1, true);
        forges.changeBag(crafter.id(), other.id().value(), 1, true);
        assertThat(crafterConnection.received()).as("neither wood nor the runes of the crafter").isEmpty();

        forges.changeBag(client.id(), dagger.id().value(), 1, true);
        forges.changeBag(client.id(), runes.id().value(), 9, true);
        forges.changeBag(client.id(), runes.id().value(), 2, false);
        assertThat(lastForge(crafterConnection)).isEqualTo(new JointCraftEvent.ForgeChanged(false,
                List.of(new JointCraftEvent.BagItem(dagger, 1), new JointCraftEvent.BagItem(runes, 3)),
                Optional.empty(), Optional.empty(), 0));

        forges.moveOnBench(crafter.id(), dagger.id().value(), 1, true);
        forges.lockBag(crafter.id(), true);
        assertThat(lastForge(crafterConnection).forged()).as("the bag is still open").isEmpty();

        forges.lockBag(client.id(), true);
        forges.changeBag(client.id(), dagger.id().value(), 1, false);
        crafts.payWithKamas(client.id(), CraftPayment.ALWAYS, 100);
        forges.moveOnBench(client.id(), dagger.id().value(), 1, true);
        forges.moveOnBench(crafter.id(), dagger.id().value(), 1, true);
        forges.moveOnBench(crafter.id(), runes.id().value(), 2, true);
        forges.moveOnBench(crafter.id(), runes.id().value(), 9, true);
        JointCraftEvent.ForgeChanged placed = lastForge(clientConnection);
        assertThat(placed.locked()).isTrue();
        assertThat(placed.bag()).hasSize(2);
        assertThat(placed.forged()).contains(dagger.id());
        assertThat(placed.rune()).contains(runes.id());
        assertThat(placed.runes()).isEqualTo(3);

        forges.moveOnBench(crafter.id(), runes.id().value(), 1, false);
        forges.moveOnBench(crafter.id(), dagger.id().value(), 1, false);
        assertThat(lastForge(clientConnection).runes()).isEqualTo(2);
        assertThat(lastForge(clientConnection).forged()).isEmpty();
        forges.lockBag(crafter.id(), false);
        assertThat(lastForge(clientConnection)).isEqualTo(new JointCraftEvent.ForgeChanged(false, placed.bag(),
                Optional.empty(), Optional.empty(), 0));
    }

    @Test
    void theCrafterMergesOneRuneAndIsPaidOnce() {
        openTogether();
        give(crafter, Crafting.SIGNATURE_RUNE, 1);
        handOver(give(client, DAGGER, 1), give(client, FO.templateId(), 3), 3);
        crafts.sign(crafter.id(), true);

        forges.forgeOnce(client.id());
        assertThat(quantityOf(client, FO.templateId())).as("only the crafter works").isEqualTo(3);
        forges.forgeOnce(crafter.id());

        Item forged = daggerOfTheClient();
        assertThat(forged.effects()).extracting(ItemEffect::effectId)
                .contains(FO.effectId(), ItemEffect.MODIFIED_BY);
        assertThat(quantityOf(client, FO.templateId())).isEqualTo(2);
        assertThat(quantityOf(crafter, Crafting.SIGNATURE_RUNE)).isZero();
        assertThat(kamasOf(client)).isEqualTo(900);
        assertThat(kamasOf(crafter)).isEqualTo(1_100);
        assertThat(lastForge(crafterConnection).forged()).as("ready for the next rune").contains(forged.id());
        assertThat(lastForge(crafterConnection).runes()).isEqualTo(2);
        assertThat(crafterConnection.received()).contains(
                new JobNotification.JointCraftChanged(
                        new JointCraftEvent.PaymentKamasChanged(CraftPayment.ALWAYS, 0)),
                new JobNotification.JointCraftChanged(new JointCraftEvent.SignatureChanged(false)));

        forges.forgeOnce(crafter.id());
        assertThat(quantityOf(client, FO.templateId())).isEqualTo(1);
        assertThat(kamasOf(client)).as("already paid").isEqualTo(900);
    }

    @Test
    void theCrafterMergesAllTheRunesOfTheBench() {
        openTogether();
        handOver(give(client, DAGGER, 1), give(client, FO.templateId(), 5), 3);

        forges.forgeAll(crafter.id(), true);
        assertThat(quantityOf(client, FO.templateId())).isEqualTo(4);
        scheduler.runNext();
        scheduler.runNext();
        assertThat(quantityOf(client, FO.templateId())).isEqualTo(2);
        assertThat(lastForge(clientConnection).rune()).isEmpty();
        assertThat(lastForge(clientConnection).forged()).contains(daggerOfTheClient().id());
        assertThat(clientConnection.received()).contains(new JobNotification.CraftLoopStarted(3),
                new JobNotification.CraftLoopProgressed(3, 3),
                new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.DONE));
        assertThat(kamasOf(client)).isEqualTo(900);
    }

    @Test
    void openingTheBagAgainStopsTheSeries() {
        openTogether();
        handOver(give(client, DAGGER, 1), give(client, FO.templateId(), 5), 5);

        forges.forgeAll(crafter.id(), true);
        forges.lockBag(client.id(), false);
        scheduler.runNext();

        assertThat(quantityOf(client, FO.templateId())).isEqualTo(4);
        assertThat(clientConnection.received()).contains(
                new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.INTERRUPTED));
        assertThat(lastForge(clientConnection).locked()).isFalse();
    }

    @Test
    void theOrdinaryOrderDoesNotTouchAForge() {
        openTogether();
        Item dagger = give(client, DAGGER, 1);
        assertThat(crafts.offerItem(client.id(), dagger.id().value(), 1)).isTrue();
        assertThat(crafts.setQuantity(client.id(), 5)).isTrue();
        assertThat(crafts.toggleReady(client.id())).isTrue();
        assertThat(crafts.toggleReady(crafter.id())).isTrue();
        assertThat(clientConnection.received()).noneMatch(notification ->
                notification instanceof ExchangeNotification.TradeItemChanged
                        || notification instanceof JobNotification.CraftEnded);
    }
}
