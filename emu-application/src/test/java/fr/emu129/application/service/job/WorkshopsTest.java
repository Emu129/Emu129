package fr.emu129.application.service.job;

import static fr.emu129.application.fake.InMemoryJobCatalog.ASH_WOOD;
import static fr.emu129.application.fake.InMemoryJobCatalog.CHESTNUT_WOOD;
import static fr.emu129.application.fake.InMemoryJobCatalog.LUMBERJACK;
import static fr.emu129.application.fake.InMemoryJobCatalog.LUMBERJACK_AXE;
import static fr.emu129.application.fake.InMemoryJobCatalog.PLANK;
import static fr.emu129.application.fake.InMemoryJobCatalog.SAW;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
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
import fr.emu129.application.port.in.exchange.WorkshopOpening;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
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
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.EtherealWeapon;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.Crafting;
import fr.emu129.domain.job.Crushing;
import fr.emu129.domain.job.Forgemagic;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** Scier des planches à l'atelier du bûcheron : deux bois de frêne donnent une planche. */
class WorkshopsTest {

    private static final int MAP = 7411;
    private static final ItemTemplate DAGGER = new ItemTemplate(42, "Dague Boisaille", InMemoryJobCatalog.DAGGER_TYPE,
            ItemSuperType.WEAPON, 10, 10, 100, List.of(new ItemEffect(100, 4, 10), new ItemEffect(118, 5, 10)));

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final InMemoryCharacterJobRepository jobRepository = new InMemoryCharacterJobRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives, new InMemoryMountRepository(), jobRepository);
    private final Jobs jobs = new Jobs(new InMemoryJobCatalog(), jobRepository, presence, inventories, 1);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(
            new ItemTemplate(ASH_WOOD, "Bois de Frêne", 38, ItemSuperType.RESOURCE, 1, 5, 10, List.of()),
            new ItemTemplate(CHESTNUT_WOOD, "Bois de Châtaignier", 38, ItemSuperType.RESOURCE, 10, 5, 10, List.of()),
            new ItemTemplate(PLANK, "Planche Agglomérée", 38, ItemSuperType.RESOURCE, 1, 5, 30, List.of()),
            new ItemTemplate(LUMBERJACK_AXE, "Hache de l'apprenti bûcheron", 19, ItemSuperType.WEAPON, 1, 10, 50,
                    List.of()),
            new ItemTemplate(InMemoryJobCatalog.SMITHMAGUS_HAMMER, "Marteau du forgemage", 7, ItemSuperType.WEAPON, 1,
                    10, 50, List.of()),
            DAGGER,
            new ItemTemplate(Crafting.SIGNATURE_RUNE, "Rune de signature", 78, ItemSuperType.RESOURCE, 1, 1, 10,
                    List.of()),
            new ItemTemplate(InMemoryJobCatalog.FO.templateId(), "Rune Fo", 78, ItemSuperType.RESOURCE, 10, 1, 10,
                    List.of()),
            new ItemTemplate(InMemoryJobCatalog.SPARK.templateId(), "Potion d'Etincelle", 26,
                    ItemSuperType.RESOURCE, 1, 1, 10, List.of()));
    /** Tirage du pourcentage de réussite : 0 réussit toujours, 99 rate une recette qui n'est pas sûre. */
    private int roll;
    private final RandomGenerator dice = new RandomGenerator() {
        @Override
        public long nextLong() {
            return 0;
        }

        @Override
        public int nextInt(int bound) {
            return Math.min(roll, bound - 1);
        }
    };
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final ExchangeService exchanges = new ExchangeService(presence, maps,
            new MapPopulations(new InMemoryNpcRepository(), new InMemoryMonsterRepository(), new InMemoryTeleporters(),
                    new MapPopulator(new SplittableRandom(1))),
            templates, inventories, new InMemoryBankRepository(), new SplittableRandom(1),
            Optional.of(new Workshops(jobs, inventories, templates, dice)), Runnable::run, scheduler);
    private final RecordingConnection connection = new RecordingConnection();
    private final PlayerCharacter player;

    WorkshopsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(479))));
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Scieur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
        new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(), characters,
                new MapPosition(MAP, 311)).enterGame(player, connection, false);
    }

    private Item give(int templateId, int quantity) {
        ItemTemplate template = templates.findById(templateId).orElseThrow();
        return inventories.apply(player.id(), inventories.of(player.id()),
                        inventories.of(player.id()).add(template, quantity, List.of()))
                .items().stream().filter(item -> item.template().id() == templateId).findFirst().orElseThrow();
    }

    private int quantityOf(int templateId) {
        return inventories.of(player.id()).items().stream().filter(item -> item.template().id() == templateId)
                .mapToInt(Item::quantity).sum();
    }

    /** Bûcheron, hache en main, devant sa scie. */
    private void openSaw() {
        jobs.learn(player.id(), LUMBERJACK);
        Item axe = give(LUMBERJACK_AXE, 1);
        inventories.apply(player.id(), inventories.of(player.id()),
                List.of(new InventoryChange.Moved(axe.id(), Optional.of(EquipmentSlot.WEAPON))));
        assertThat(exchanges.openWorkshop(player.id(), SAW)).isEqualTo(new WorkshopOpening.Opened(SAW, 2));
        connection.received().clear();
    }

    @Test
    void aWorkshopNeedsTheJobAndItsTool() {
        assertThat(exchanges.openWorkshop(player.id(), SAW))
                .isEqualTo(new WorkshopOpening.Refused(WorkshopOpening.Reason.JOB_REQUIRED));
        jobs.learn(player.id(), LUMBERJACK);
        assertThat(exchanges.openWorkshop(player.id(), SAW))
                .isEqualTo(new WorkshopOpening.Refused(WorkshopOpening.Reason.TOOL_REQUIRED));
        assertThat(exchanges.openWorkshop(player.id(), InMemoryJobCatalog.CUT_ASH))
                .isEqualTo(new WorkshopOpening.Refused(WorkshopOpening.Reason.NOT_A_WORKSHOP));
    }

    @Test
    void someWorkshopsAreOpenToAll() {
        Item ash = give(ASH_WOOD, 3);
        assertThat(exchanges.openWorkshop(player.id(), InMemoryJobCatalog.PEEL))
                .isEqualTo(new WorkshopOpening.Opened(InMemoryJobCatalog.PEEL, Workshops.OPEN_SLOTS));

        roll = 99;
        exchanges.offerItem(player.id(), ash.id().value(), 1);
        exchanges.toggleReady(player.id());
        assertThat(quantityOf(PLANK)).as("never fails").isEqualTo(1);
        assertThat(jobRepository.load(player.id())).as("no job is learned").isEmpty();

        exchanges.offerItem(player.id(), ash.id().value(), 2);
        exchanges.toggleReady(player.id());
        assertThat(quantityOf(PLANK)).as("no such recipe").isEqualTo(1);
        assertThat(quantityOf(ASH_WOOD)).isZero();
    }

    @Test
    void aRecipeConsumesItsIngredientsAndGivesTheItemAndJobExperience() {
        Item ash = give(ASH_WOOD, 5);
        openSaw();

        exchanges.offerItem(player.id(), ash.id().value(), 2);
        assertThat(connection.received()).containsExactly(new ExchangeNotification.TradeItemChanged(true,
                inventories.of(player.id()).find(ash.id()).orElseThrow(), 2));
        exchanges.toggleReady(player.id());

        assertThat(quantityOf(ASH_WOOD)).isEqualTo(3);
        assertThat(quantityOf(PLANK)).isEqualTo(1);
        assertThat(connection.received()).contains(
                new JobNotification.CraftEnded(JobNotification.CraftResult.CRAFTED, PLANK));
        assertThat(jobs.of(player.id()).find(LUMBERJACK).orElseThrow().experience())
                .as("one kind of ingredient below level 10").isEqualTo(1);

        connection.received().clear();
        exchanges.repeatCraft(player.id(), 2);
        scheduler.runNext();
        assertThat(quantityOf(PLANK)).isEqualTo(2);
        assertThat(quantityOf(ASH_WOOD)).isEqualTo(1);
        assertThat(connection.received()).contains(new JobNotification.CraftLoopProgressed(1, 2),
                new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.OUT_OF_INGREDIENTS));
    }

    @Test
    void aRecipeIsMadeAsManyTimesAsAskedOneAfterTheOther() {
        Item ash = give(ASH_WOOD, 7);
        openSaw();
        exchanges.offerItem(player.id(), ash.id().value(), 2);
        exchanges.setCraftQuantity(player.id(), 3);
        connection.received().clear();
        exchanges.toggleReady(player.id());

        assertThat(quantityOf(PLANK)).isEqualTo(1);
        assertThat(connection.received()).contains(new JobNotification.CraftLoopStarted(3),
                new JobNotification.CraftLoopProgressed(1, 3));
        exchanges.withdrawItem(player.id(), ash.id().value(), 2);
        exchanges.toggleReady(player.id());
        assertThat(quantityOf(PLANK)).as("nothing changes while it runs").isEqualTo(1);
        scheduler.runNext();
        scheduler.runNext();
        assertThat(quantityOf(PLANK)).isEqualTo(3);
        assertThat(quantityOf(ASH_WOOD)).isEqualTo(1);
        assertThat(connection.received()).endsWith(new JobNotification.CraftLoopProgressed(3, 3),
                new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.DONE));
        assertThat(scheduler.delays()).isEmpty();
    }

    @Test
    void stoppingASeriesGivesBackTheIngredientsOfTheNextOne() {
        Item ash = give(ASH_WOOD, 6);
        openSaw();
        exchanges.offerItem(player.id(), ash.id().value(), 2);
        exchanges.setCraftQuantity(player.id(), 3);
        exchanges.toggleReady(player.id());
        connection.received().clear();

        exchanges.stopCraft(player.id());
        assertThat(connection.received()).containsExactly(new ExchangeNotification.TradeItemChanged(true,
                        inventories.of(player.id()).find(ash.id()).orElseThrow(), 0),
                new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.INTERRUPTED));
        scheduler.runNext();
        assertThat(quantityOf(PLANK)).isEqualTo(1);
        exchanges.offerItem(player.id(), ash.id().value(), 2);
        exchanges.toggleReady(player.id());
        assertThat(quantityOf(PLANK)).as("back to one at a time").isEqualTo(2);
        assertThat(scheduler.delays()).isEmpty();
    }

    @Test
    void failedAndUnknownRecipesLoseTheirIngredients() {
        Item ash = give(ASH_WOOD, 5);
        openSaw();

        roll = 99;
        exchanges.offerItem(player.id(), ash.id().value(), 2);
        exchanges.toggleReady(player.id());
        assertThat(connection.received()).contains(
                new JobNotification.CraftEnded(JobNotification.CraftResult.FAILED, PLANK));
        assertThat(quantityOf(ASH_WOOD)).isEqualTo(3);
        assertThat(quantityOf(PLANK)).isZero();
        assertThat(jobs.of(player.id()).find(LUMBERJACK).orElseThrow().experience()).isZero();

        exchanges.offerItem(player.id(), ash.id().value(), 1);
        exchanges.toggleReady(player.id());
        assertThat(connection.received()).contains(
                new JobNotification.CraftEnded(JobNotification.CraftResult.NO_RECIPE, 0));
        assertThat(quantityOf(ASH_WOOD)).isEqualTo(2);
    }

    @Test
    void aWorkshopHoldsNoMoreKindsOfIngredientsThanItsSlotsAndReplaysTheLastRecipe() {
        Item ash = give(ASH_WOOD, 4);
        Item chestnut = give(CHESTNUT_WOOD, 1);
        Item plank = give(PLANK, 1);
        openSaw();

        exchanges.offerItem(player.id(), ash.id().value(), 1);
        exchanges.offerItem(player.id(), chestnut.id().value(), 1);
        exchanges.offerItem(player.id(), plank.id().value(), 1);
        assertThat(connection.received()).as("two slots below level 10").hasSize(2);
        exchanges.withdrawItem(player.id(), chestnut.id().value(), 1);
        exchanges.offerItem(player.id(), ash.id().value(), 1);
        exchanges.toggleReady(player.id());
        assertThat(quantityOf(PLANK)).isEqualTo(2);

        connection.received().clear();
        exchanges.replayCraft(player.id());
        assertThat(connection.received()).containsExactly(new ExchangeNotification.TradeItemChanged(true,
                inventories.of(player.id()).find(ash.id()).orElseThrow(), 2));
        exchanges.leave(player.id());
        assertThat(exchanges.openWorkshop(player.id(), SAW)).isInstanceOf(WorkshopOpening.Opened.class);
    }

    @Test
    void aSmithGivesResistanceBackToAnEtherealWeapon() {
        ItemTemplate potion = new ItemTemplate(2538, "Potion de métal lourd liquide", 26, ItemSuperType.RESOURCE, 1, 1,
                10, List.of());
        ItemTemplate shavings = new ItemTemplate(2539, "Potion de Copeaux de Bois", 26, ItemSuperType.RESOURCE, 1, 1,
                10, List.of());
        ItemTemplate smithHammer = new ItemTemplate(InMemoryJobCatalog.SMITH_HAMMER, "Marteau du forgeur de dagues", 7,
                ItemSuperType.WEAPON, 1, 10, 50, List.of());
        templates.save(potion, shavings, smithHammer);
        jobs.learn(player.id(), InMemoryJobCatalog.DAGGER_SMITH);
        Item hammer = give(InMemoryJobCatalog.SMITH_HAMMER, 1);
        inventories.apply(player.id(), inventories.of(player.id()),
                List.of(new InventoryChange.Moved(hammer.id(), Optional.of(EquipmentSlot.WEAPON))));
        Item metal = give(potion.id(), 3);
        Item wood = give(shavings.id(), 1);
        ItemEffect strength = ItemEffect.fixed(118, 7);
        inventories.apply(player.id(), inventories.of(player.id()), inventories.of(player.id()).add(DAGGER, 1,
                List.of(strength, new ItemEffect(EtherealWeapon.RESISTANCE_EFFECT, 2, 20))));
        Item dagger = daggerInBag();
        exchanges.openWorkshop(player.id(), InMemoryJobCatalog.REPAIR_DAGGER);

        repair(dagger, wood);
        assertThat(quantityOf(shavings.id())).as("pour les armes sculptées").isEqualTo(1);

        roll = 99;
        repair(dagger, metal);
        assertThat(daggerInBag()).as("ratée : l'arme reste comme elle était").isEqualTo(dagger);
        assertThat(quantityOf(potion.id())).isEqualTo(2);

        roll = 0;
        repair(dagger, metal);
        assertThat(quantityOf(potion.id())).isEqualTo(1);
        assertThat(daggerInBag().effects()).contains(strength)
                .anyMatch(effect -> effect.effectId() == EtherealWeapon.RESISTANCE_EFFECT && effect.min() >= 6
                        && effect.min() <= 8 && effect.max() == 20);
    }

    private Item daggerInBag() {
        return inventories.of(player.id()).items().stream().filter(item -> item.template().equals(DAGGER)).findFirst()
                .orElseThrow();
    }

    private void repair(Item weapon, Item potion) {
        exchanges.offerItem(player.id(), weapon.id().value(), 1);
        exchanges.offerItem(player.id(), potion.id().value(), 1);
        exchanges.toggleReady(player.id());
    }

    /** Forgemage de dagues, marteau en main, devant son atelier, une dague à 7 de force dans le sac. */
    private Item openForge() {
        jobRepository.save(player.id(), CharacterJob.learned(InMemoryJobCatalog.DAGGER_SMITHMAGUS));
        Item hammer = give(InMemoryJobCatalog.SMITHMAGUS_HAMMER, 1);
        inventories.apply(player.id(), inventories.of(player.id()),
                List.of(new InventoryChange.Moved(hammer.id(), Optional.of(EquipmentSlot.WEAPON))));
        assertThat(exchanges.openWorkshop(player.id(), InMemoryJobCatalog.REFORGE_DAGGER))
                .isEqualTo(new WorkshopOpening.Opened(InMemoryJobCatalog.REFORGE_DAGGER, 2));
        Inventory inventory = inventories.of(player.id());
        Inventory after = inventories.apply(player.id(), inventory, inventory.add(DAGGER, 1,
                List.of(new ItemEffect(100, 4, 10), ItemEffect.fixed(118, 7))));
        connection.received().clear();
        return after.items().stream().filter(item -> item.template().equals(DAGGER)).findFirst().orElseThrow();
    }

    @Test
    void aRuneImprovesTheItemAndCanBePassedAgain() {
        Item dagger = openForge();
        Item runes = give(InMemoryJobCatalog.FO.templateId(), 2);

        exchanges.offerItem(player.id(), dagger.id().value(), 1);
        exchanges.offerItem(player.id(), runes.id().value(), 2);
        connection.received().clear();
        exchanges.toggleReady(player.id());

        Item forged = inventories.of(player.id()).items().stream()
                .filter(item -> item.template().equals(DAGGER)).findFirst().orElseThrow();
        assertThat(forged.effects()).containsExactly(new ItemEffect(100, 4, 10), ItemEffect.fixed(118, 8));
        assertThat(quantityOf(InMemoryJobCatalog.FO.templateId())).isEqualTo(1);
        assertThat(connection.received()).contains(new ExchangeNotification.TradeItemChanged(false, forged, 1),
                new JobNotification.ForgemagicApplied(Forgemagic.Outcome.CRITICAL_SUCCESS, false),
                new JobNotification.CraftEnded(JobNotification.CraftResult.CRAFTED, DAGGER.id()));
        Item left = inventories.of(player.id()).find(runes.id()).orElseThrow();
        assertThat(connection.received()).as("the item and the other rune are ready for the next attempt").endsWith(
                new ExchangeNotification.TradeItemChanged(true, forged, 1),
                new ExchangeNotification.TradeItemChanged(true, left, 1));
        assertThat(jobs.of(player.id()).find(InMemoryJobCatalog.DAGGER_SMITHMAGUS).orElseThrow().experience())
                .isEqualTo(Workshops.FORGE_EXPERIENCE);

        connection.received().clear();
        exchanges.repeatCraft(player.id(), 1);
        scheduler.runNext();
        assertThat(inventories.of(player.id()).items()).filteredOn(item -> item.template().equals(DAGGER))
                .singleElement().satisfies(again -> assertThat(again.effects()).contains(ItemEffect.fixed(118, 9)));
        assertThat(connection.received()).contains(
                new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.DONE));
    }

    @Test
    void aFailedPotionIsLostAndAWrongCombinationCostsNothing() {
        Item dagger = openForge();
        Item potion = give(InMemoryJobCatalog.SPARK.templateId(), 1);
        Item wood = give(ASH_WOOD, 1);

        exchanges.offerItem(player.id(), wood.id().value(), 1);
        exchanges.offerItem(player.id(), potion.id().value(), 1);
        exchanges.toggleReady(player.id());
        assertThat(connection.received()).contains(
                new JobNotification.CraftEnded(JobNotification.CraftResult.NO_RECIPE, 0));
        assertThat(quantityOf(ASH_WOOD)).isEqualTo(1);
        assertThat(quantityOf(InMemoryJobCatalog.SPARK.templateId())).isEqualTo(1);

        exchanges.offerItem(player.id(), dagger.id().value(), 1);
        exchanges.offerItem(player.id(), potion.id().value(), 1);
        exchanges.toggleReady(player.id());
        assertThat(connection.received()).as("no chance at level 1").contains(
                new JobNotification.ForgemagicApplied(Forgemagic.Outcome.FAILURE, false),
                new JobNotification.CraftEnded(JobNotification.CraftResult.FAILED, DAGGER.id()));
        assertThat(quantityOf(InMemoryJobCatalog.SPARK.templateId())).isZero();
        assertThat(inventories.of(player.id()).items()).filteredOn(item -> item.template().equals(DAGGER))
                .singleElement().satisfies(kept -> assertThat(kept.effects()).contains(new ItemEffect(100, 4, 10)));
    }

    @Test
    void theCrusherTurnsEquipmentIntoRunesOfItsEffects() {
        Inventory inventory = inventories.of(player.id());
        Item dagger = inventories.apply(player.id(), inventory, inventory.add(DAGGER, 1,
                List.of(ItemEffect.fixed(118, 20)))).items().getFirst();
        Item wood = give(ASH_WOOD, 1);
        assertThat(exchanges.openWorkshop(player.id(), Crushing.SKILL))
                .isEqualTo(new WorkshopOpening.Opened(Crushing.SKILL, Crushing.SLOTS));

        exchanges.offerItem(player.id(), wood.id().value(), 1);
        exchanges.offerItem(player.id(), dagger.id().value(), 1);
        exchanges.toggleReady(player.id());
        assertThat(quantityOf(ASH_WOOD)).as("wood is not crushed").isEqualTo(1);
        assertThat(quantityOf(DAGGER.id())).isZero();
        assertThat(quantityOf(InMemoryJobCatalog.FO.templateId())).as("nearly half of the 20 strength").isEqualTo(8);
    }

    @Test
    void aSignatureRuneWritesTheNameOfTheCrafterOnTheItem() {
        Item ash = give(ASH_WOOD, 4);
        Item runes = give(Crafting.SIGNATURE_RUNE, 1);
        openSaw();
        exchanges.offerItem(player.id(), ash.id().value(), 2);
        exchanges.offerItem(player.id(), runes.id().value(), 1);
        exchanges.toggleReady(player.id());

        assertThat(quantityOf(Crafting.SIGNATURE_RUNE)).isZero();
        assertThat(inventories.of(player.id()).items()).filteredOn(item -> item.template().id() == PLANK)
                .singleElement().satisfies(plank -> assertThat(plank.effects())
                        .containsExactly(ItemEffect.signature(ItemEffect.CRAFTED_BY, "Scieur")));

        exchanges.offerItem(player.id(), ash.id().value(), 2);
        exchanges.toggleReady(player.id());
        assertThat(inventories.of(player.id()).items()).as("a signed item is not like the others")
                .filteredOn(item -> item.template().id() == PLANK).hasSize(2);
    }

    @Test
    void aSignedForgemagicReplacesThePreviousSignatureOnlyWhenItSucceeds() {
        openForge();
        jobRepository.save(player.id(), CharacterJob.learned(InMemoryJobCatalog.DAGGER_SMITHMAGUS)
                .atLevel(10, jobs.catalog().experience()));
        exchanges.leave(player.id());
        exchanges.openWorkshop(player.id(), InMemoryJobCatalog.REFORGE_DAGGER);
        give(InMemoryJobCatalog.FO.templateId(), 2);
        give(Crafting.SIGNATURE_RUNE, 2);

        roll = 99;
        passSignedRune();
        assertThat(dagger().effects()).noneMatch(effect -> effect.effectId() == ItemEffect.MODIFIED_BY);
        roll = 0;
        passSignedRune();
        assertThat(dagger().effects()).contains(ItemEffect.signature(ItemEffect.MODIFIED_BY, "Scieur"));
        assertThat(quantityOf(Crafting.SIGNATURE_RUNE)).isZero();
    }

    private Item dagger() {
        return inventories.of(player.id()).items().stream().filter(item -> item.template().equals(DAGGER))
                .findFirst().orElseThrow();
    }

    private void passSignedRune() {
        exchanges.offerItem(player.id(), dagger().id().value(), 1);
        inventories.of(player.id()).items().stream()
                .filter(item -> item.template().id() == Crafting.SIGNATURE_RUNE
                        || item.template().id() == InMemoryJobCatalog.FO.templateId())
                .forEach(rune -> exchanges.offerItem(player.id(), rune.id().value(), 1));
        exchanges.toggleReady(player.id());
    }

    @Test
    void theServerMultipliesTheRunesOfTheCrusher() {
        Inventory inventory = inventories.of(player.id());
        Item dagger = inventories.apply(player.id(), inventory, inventory.add(DAGGER, 1,
                List.of(ItemEffect.fixed(118, 20)))).items().getFirst();

        new Workshops(jobs, inventories, templates, dice, 1, 3).crush(player.id(), Map.of(dagger.id(), 1));
        assertThat(quantityOf(InMemoryJobCatalog.FO.templateId())).as("three times 8").isEqualTo(24);
    }
}
