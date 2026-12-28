package fr.emu129.application.service.exchange;

import static fr.emu129.application.fake.InMemoryJobCatalog.ASH_WOOD;
import static fr.emu129.application.fake.InMemoryJobCatalog.CHESTNUT_WOOD;
import static fr.emu129.application.fake.InMemoryJobCatalog.LUMBERJACK;
import static fr.emu129.application.fake.InMemoryJobCatalog.LUMBERJACK_AXE;
import static fr.emu129.application.fake.InMemoryJobCatalog.PLANK;
import static fr.emu129.application.fake.InMemoryJobCatalog.SAW;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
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
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.JointCraftEvent;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.SharedCraftPositions;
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
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.Crafting;
import fr.emu129.domain.job.JobOptions;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.Skill;

/** Un bûcheron devant sa scie travaille pour un client, qui apporte le bois et paie. */
class JointCraftServiceTest {

    private static final int MAP = 7411;
    private static final int SAW_GRAPHIC = 0;
    private static final int SAW_TYPE = 2;
    private static final int BREAD = 468;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final InMemoryCharacterJobRepository jobRepository = new InMemoryCharacterJobRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives, new InMemoryMountRepository(), jobRepository);
    private final Jobs jobs = new Jobs(new InMemoryJobCatalog(), jobRepository, presence, inventories, 1);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(
            resource(ASH_WOOD), resource(CHESTNUT_WOOD), resource(PLANK), resource(BREAD),
            resource(Crafting.SIGNATURE_RUNE),
            new ItemTemplate(LUMBERJACK_AXE, "Hache", 19, ItemSuperType.WEAPON, 1, 10, 50, List.of()));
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
            .graphic(SAW_GRAPHIC, SAW_TYPE).skill(new Skill(SAW, SAW_TYPE, LUMBERJACK));
    private final JointCraftService crafts = new JointCraftService(exchanges, presence, inventories, jobs, workshops,
            maps, objects, scheduler);
    private final RecordingConnection crafterConnection = new RecordingConnection();
    private final RecordingConnection clientConnection = new RecordingConnection();
    private final PlayerCharacter crafter;
    private final PlayerCharacter client;

    JointCraftServiceTest() {
        // La scie est sur la cellule 100.
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(100) + "HhGaeaacaa" + "HhGaeaaaaa".repeat(378))));
        crafter = enter("Scieur", 101, crafterConnection);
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

    private void takeTheAxe() {
        jobs.learn(crafter.id(), LUMBERJACK);
        Item axe = give(crafter, LUMBERJACK_AXE, 1);
        inventories.apply(crafter.id(), inventories.of(crafter.id()),
                List.of(new InventoryChange.Moved(axe.id(), Optional.of(EquipmentSlot.WEAPON))));
    }

    private void openTogether() {
        takeTheAxe();
        assertThat(crafts.request(crafter.id(), client.id().value(), SAW, true)).isEqualTo(Request.SENT);
        assertThat(crafts.accept(client.id())).isTrue();
        crafterConnection.received().clear();
        clientConnection.received().clear();
    }

    private void bothReady() {
        crafts.toggleReady(client.id());
        crafts.toggleReady(crafter.id());
    }

    private static GameNotification event(JointCraftEvent event) {
        return new JobNotification.JointCraftChanged(event);
    }

    @Test
    void onlyAPublicCrafterNearHisWorkshopIsOffered() {
        takeTheAxe();
        GameNotification offered = event(new JointCraftEvent.CrafterSkillsChanged(crafter.id(), List.of(SAW)));
        crafts.refresh(crafter.id());
        assertThat(crafterConnection.received()).as("he may invite a client").contains(offered);
        assertThat(clientConnection.received()).doesNotContain(offered);
        assertThat(crafts.request(client.id(), crafter.id().value(), SAW, false)).isEqualTo(Request.UNKNOWN_TARGET);

        crafts.setPublic(crafter.id(), true);
        assertThat(crafterConnection.received()).contains(event(new JointCraftEvent.PublicModeChanged(true)));
        assertThat(clientConnection.received()).contains(offered);
        clientConnection.received().clear();
        crafts.discover(client.id());
        assertThat(clientConnection.received()).as("a newcomer sees him too").contains(offered);

        assertThat(crafts.request(client.id(), crafter.id().value(), SAW, false)).isEqualTo(Request.SENT);
        assertThat(crafterConnection.received()).contains(
                event(new JointCraftEvent.Requested(client.id(), crafter.id(), true)));
        assertThat(clientConnection.received()).contains(
                event(new JointCraftEvent.Requested(client.id(), crafter.id(), false)));
        assertThat(crafts.request(client.id(), crafter.id().value(), SAW, false)).isEqualTo(Request.BUSY);
        exchanges.leave(crafter.id());
        assertThat(exchanges.isBusy(client.id())).as("refused for both").isFalse();

        crafts.setPublic(crafter.id(), false);
        assertThat(clientConnection.received()).contains(
                event(new JointCraftEvent.CrafterSkillsChanged(crafter.id(), List.of())));
    }

    @Test
    void thePublicCraftersAreListedWithTheirConditions() {
        jobs.learn(crafter.id(), LUMBERJACK);
        crafts.changeOptions(crafter.id(), 0, 5, 3);
        crafts.changeOptions(crafter.id(), 0, 5, 1);
        crafts.changeOptions(crafter.id(), 4, 0, 2);
        CharacterJob job = jobs.of(crafter.id()).find(LUMBERJACK).orElseThrow();
        assertThat(job.options()).as("the invalid options are ignored").isEqualTo(new JobOptions(5, 3));

        crafts.showCrafters(client.id(), LUMBERJACK);
        assertThat(exchanges.openCrafterBook(client.id())).isTrue();
        assertThat(exchanges.openCrafterBook(client.id())).as("already reading").isFalse();
        crafts.showCrafters(client.id(), LUMBERJACK);
        assertThat(clientConnection.received()).as("not public yet").doesNotContain(listed(job, false));

        crafts.setPublic(crafter.id(), true);
        assertThat(crafterConnection.received()).contains(event(new JointCraftEvent.Referenced(LUMBERJACK, true)));
        assertThat(clientConnection.received()).as("the open list follows").contains(listed(job, false));
        takeTheAxe();
        assertThat(clientConnection.received()).contains(listed(job, true));

        crafts.setPublic(crafter.id(), false);
        assertThat(clientConnection.received()).contains(
                event(new JointCraftEvent.CrafterUnlisted(crafter.id(), LUMBERJACK)));
        assertThat(crafterConnection.received()).contains(event(new JointCraftEvent.Referenced(LUMBERJACK, false)));
        exchanges.leave(client.id());
        assertThat(exchanges.isBusy(client.id())).isFalse();
    }

    @Test
    void aJobRuneGivesThePositionOfACrafterOutsideAWorkshop() {
        SharedCraftPositions positions = new SharedCraftPositions();
        crafts.sharePositionsWith(positions);
        jobs.learn(crafter.id(), LUMBERJACK);
        CharacterJob job = jobs.of(crafter.id()).find(LUMBERJACK).orElseThrow();
        crafts.setPublic(crafter.id(), true);
        exchanges.openCrafterBook(client.id());
        crafts.showCrafters(client.id(), LUMBERJACK);
        assertThat(clientConnection.received()).contains(listed(job, OptionalInt.empty(), false));

        positions.share(crafter.id(), LUMBERJACK);

        assertThat(clientConnection.received()).as("the open list follows")
                .contains(listed(job, OptionalInt.of(MAP), false));
        presence.remove(crafter.id());
        crafts.refresh(crafter.id());
        assertThat(positions.isShared(crafter.id(), LUMBERJACK)).as("until he leaves").isFalse();
    }

    /** Sans rune, un artisan ne donne sa position que depuis son atelier. */
    private GameNotification listed(CharacterJob job, boolean inWorkshop) {
        return listed(job, inWorkshop ? OptionalInt.of(MAP) : OptionalInt.empty(), inWorkshop);
    }

    private GameNotification listed(CharacterJob job, OptionalInt mapId, boolean inWorkshop) {
        return event(new JointCraftEvent.CrafterListed(presence.find(crafter.id()).orElseThrow().toActor(), job, mapId,
                inWorkshop));
    }

    @Test
    void theCrafterNeedsHisToolAndHisWorkshop() {
        jobs.learn(crafter.id(), LUMBERJACK);
        assertThat(crafts.request(crafter.id(), client.id().value(), SAW, true)).isEqualTo(Request.TOOL_REQUIRED);
        takeTheAxe();
        presence.place(presence.find(crafter.id()).orElseThrow()
                .standingAt(new MapPosition(MAP, 400), Orientation.SOUTH_EAST));
        assertThat(crafts.request(crafter.id(), client.id().value(), SAW, true)).isEqualTo(Request.TOO_FAR);
        assertThat(crafts.request(crafter.id(), crafter.id().value(), SAW, true)).isEqualTo(Request.UNKNOWN_TARGET);
    }

    @Test
    void theClientReceivesTheItemAndPaysTheCrafter() {
        Item clientAsh = give(client, ASH_WOOD, 1);
        Item crafterAsh = give(crafter, ASH_WOOD, 5);
        Item bread = give(client, BREAD, 3);
        openTogether();

        crafts.offerItem(client.id(), clientAsh.id().value(), 1);
        crafts.offerItem(crafter.id(), crafterAsh.id().value(), 1);
        crafts.payWithItem(client.id(), CraftPayment.ALWAYS, bread.id().value(), 2, true);
        crafts.payWithItem(client.id(), CraftPayment.ON_SUCCESS, bread.id().value(), 2, true);
        crafts.payWithKamas(client.id(), CraftPayment.ALWAYS, 700);
        crafts.payWithKamas(client.id(), CraftPayment.ON_SUCCESS, 700);
        crafts.payWithKamas(crafter.id(), CraftPayment.ALWAYS, 5);
        assertThat(crafterConnection.received()).contains(
                new ExchangeNotification.TradeItemChanged(false, clientAsh, 1),
                event(new JointCraftEvent.PaymentItemChanged(false, CraftPayment.ALWAYS, bread, 2)),
                event(new JointCraftEvent.PaymentItemChanged(false, CraftPayment.ON_SUCCESS, bread, 1)),
                event(new JointCraftEvent.PaymentKamasChanged(CraftPayment.ON_SUCCESS, 300)));
        bothReady();

        assertThat(quantityOf(client, PLANK)).isEqualTo(1);
        assertThat(quantityOf(crafter, PLANK)).isZero();
        assertThat(quantityOf(client, ASH_WOOD)).isZero();
        assertThat(quantityOf(crafter, ASH_WOOD)).isEqualTo(4);
        assertThat(quantityOf(crafter, BREAD)).isEqualTo(3);
        assertThat(kamasOf(client)).isZero();
        assertThat(kamasOf(crafter)).isEqualTo(2_000);
        assertThat(jobs.of(crafter.id()).find(LUMBERJACK).orElseThrow().experience()).isEqualTo(1);
        Item plank = inventories.of(client.id()).items().getFirst();
        assertThat(clientConnection.received()).contains(
                event(new JointCraftEvent.Succeeded(plank, crafter.name(), false)));
        assertThat(crafterConnection.received()).contains(
                event(new JointCraftEvent.Succeeded(plank, client.name(), true)));
        assertThat(exchanges.isBusy(client.id())).as("ready for the next one").isTrue();
    }

    @Test
    void aFailureOnlyCostsTheSurePayment() {
        Item ash = give(client, ASH_WOOD, 2);
        openTogether();
        roll = 99;
        crafts.offerItem(client.id(), ash.id().value(), 2);
        crafts.payWithKamas(client.id(), CraftPayment.ALWAYS, 100);
        crafts.payWithKamas(client.id(), CraftPayment.ON_SUCCESS, 200);
        bothReady();
        assertThat(kamasOf(client)).isEqualTo(900);
        assertThat(kamasOf(crafter)).isEqualTo(1_100);
        assertThat(clientConnection.received()).contains(
                new JobNotification.CraftEnded(JobNotification.CraftResult.FAILED, PLANK));
    }

    @Test
    void theClientOrdersSeveralItemsAndPaysForEach() {
        Item ash = give(client, ASH_WOOD, 5);
        openTogether();
        crafts.offerItem(client.id(), ash.id().value(), 2);
        crafts.payWithKamas(client.id(), CraftPayment.ALWAYS, 100);
        crafts.setQuantity(crafter.id(), 9);
        crafts.setQuantity(client.id(), 3);
        assertThat(crafterConnection.received()).contains(new JobNotification.CraftQuantityChanged(3))
                .doesNotContain(new JobNotification.CraftQuantityChanged(9));
        bothReady();
        assertThat(quantityOf(client, PLANK)).isEqualTo(1);
        scheduler.runNext();

        assertThat(quantityOf(client, PLANK)).isEqualTo(2);
        assertThat(quantityOf(client, ASH_WOOD)).as("not enough left for the third").isEqualTo(1);
        assertThat(kamasOf(crafter)).isEqualTo(1_200);
        assertThat(clientConnection.received()).contains(new JobNotification.CraftLoopStarted(3),
                new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.OUT_OF_INGREDIENTS));
        assertThat(scheduler.delays()).isEmpty();
    }

    @Test
    void theCrafterStopsASeries() {
        Item ash = give(client, ASH_WOOD, 9);
        openTogether();
        crafts.offerItem(client.id(), ash.id().value(), 2);
        crafts.setQuantity(client.id(), 4);
        bothReady();
        assertThat(crafts.stop(crafter.id())).isTrue();
        scheduler.runNext();
        assertThat(quantityOf(client, PLANK)).isEqualTo(1);
        assertThat(clientConnection.received()).contains(
                new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.INTERRUPTED));
    }

    @Test
    void theCrafterSignsWithOneOfHisRunesWithoutUsingASlot() {
        Item ash = give(client, ASH_WOOD, 2);
        openTogether();
        crafts.sign(crafter.id(), true);
        assertThat(clientConnection.received()).as("no rune").contains(
                event(new JointCraftEvent.SignatureChanged(false)));
        give(crafter, Crafting.SIGNATURE_RUNE, 2);
        crafts.sign(crafter.id(), true);
        assertThat(clientConnection.received()).contains(event(new JointCraftEvent.SignatureChanged(true)));

        crafts.offerItem(client.id(), ash.id().value(), 2);
        bothReady();
        assertThat(quantityOf(crafter, Crafting.SIGNATURE_RUNE)).isEqualTo(1);
        assertThat(inventories.of(client.id()).items().getFirst().effects())
                .contains(ItemEffect.signature(ItemEffect.CRAFTED_BY, "Scieur"));
    }

    @Test
    void nothingHappensWhenSomethingIsMissingAndAnyChangeCancelsTheAgreement() {
        Item ash = give(client, ASH_WOOD, 2);
        Item chestnut = give(crafter, CHESTNUT_WOOD, 1);
        Item bread = give(crafter, BREAD, 1);
        openTogether();
        crafts.offerItem(client.id(), ash.id().value(), 2);
        crafts.toggleReady(client.id());
        crafts.offerItem(crafter.id(), chestnut.id().value(), 1);
        assertThat(clientConnection.received()).contains(
                new ExchangeNotification.TradeReadinessChanged(client.id(), false));
        crafts.offerItem(crafter.id(), bread.id().value(), 1);
        assertThat(clientConnection.received()).as("two slots for both").doesNotContain(
                new ExchangeNotification.TradeItemChanged(false, bread, 1));
        crafts.withdrawItem(crafter.id(), chestnut.id().value(), 1);
        crafts.payWithKamas(client.id(), CraftPayment.ALWAYS, 100);

        inventories.apply(client.id(), inventories.of(client.id()),
                inventories.of(client.id()).remove(ash.id(), 1).orElseThrow());
        bothReady();
        assertThat(kamasOf(client)).isEqualTo(1_000);
        assertThat(quantityOf(client, ASH_WOOD)).isEqualTo(1);
        assertThat(clientConnection.received()).contains(
                new JobNotification.CraftEnded(JobNotification.CraftResult.NO_RECIPE, 0));
    }
}
