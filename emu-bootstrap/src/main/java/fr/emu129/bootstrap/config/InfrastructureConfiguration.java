package fr.emu129.bootstrap.config;

import java.net.URI;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.function.SingletonSupplier;

import fr.emu129.application.port.out.LoginScreenRepository;
import fr.emu129.bootstrap.config.LoginDatabaseConfiguration.LoginDatabase;
import fr.emu129.bootstrap.config.WorldDatabaseConfiguration.WorldDatabase;
import fr.emu129.infrastructure.client.RssLoginNewsFeed;
import fr.emu129.infrastructure.client.SwfClientMapLibrary;
import fr.emu129.infrastructure.event.InMemoryEventBus;
import fr.emu129.infrastructure.lang.LangAchievementCatalog;
import fr.emu129.infrastructure.lang.LangEncyclopediaTexts;
import fr.emu129.infrastructure.lang.LangFiles;
import fr.emu129.infrastructure.lang.LangTitleCatalog;
import fr.emu129.infrastructure.lang.ServerIdentity;
import fr.emu129.infrastructure.persistence.DropScope;
import fr.emu129.infrastructure.persistence.JdbcAccountRepository;
import fr.emu129.infrastructure.persistence.JdbcAchievementRepository;
import fr.emu129.infrastructure.persistence.JdbcAuctionHouseRepository;
import fr.emu129.infrastructure.persistence.JdbcAuctionRepository;
import fr.emu129.infrastructure.persistence.JdbcBankRepository;
import fr.emu129.infrastructure.persistence.JdbcBestiaryText;
import fr.emu129.infrastructure.persistence.JdbcBreedRepository;
import fr.emu129.infrastructure.persistence.JdbcCharacterJobRepository;
import fr.emu129.infrastructure.persistence.JdbcCharacterQuestRepository;
import fr.emu129.infrastructure.persistence.JdbcCharacterRepository;
import fr.emu129.infrastructure.persistence.JdbcCombatDataRepository;
import fr.emu129.infrastructure.persistence.JdbcContactRepository;
import fr.emu129.infrastructure.persistence.JdbcDocumentRepository;
import fr.emu129.infrastructure.persistence.JdbcDungeonRepository;
import fr.emu129.infrastructure.persistence.JdbcEmoteRepository;
import fr.emu129.infrastructure.persistence.JdbcEncyclopediaSource;
import fr.emu129.infrastructure.persistence.JdbcEquipmentSetRepository;
import fr.emu129.infrastructure.persistence.JdbcExperienceRepository;
import fr.emu129.infrastructure.persistence.JdbcGateRepository;
import fr.emu129.infrastructure.persistence.JdbcGearExpressionRepository;
import fr.emu129.infrastructure.persistence.JdbcGuildRepository;
import fr.emu129.infrastructure.persistence.JdbcHouseChestRepository;
import fr.emu129.infrastructure.persistence.JdbcHouseRepository;
import fr.emu129.infrastructure.persistence.JdbcHuntRepository;
import fr.emu129.infrastructure.persistence.JdbcIncarnationRepository;
import fr.emu129.infrastructure.persistence.JdbcInteractiveObjectRepository;
import fr.emu129.infrastructure.persistence.JdbcIntroductionRepository;
import fr.emu129.infrastructure.persistence.JdbcInventoryRepository;
import fr.emu129.infrastructure.persistence.JdbcItemShortcutRepository;
import fr.emu129.infrastructure.persistence.JdbcItemTemplateRepository;
import fr.emu129.infrastructure.persistence.JdbcJackpotRepository;
import fr.emu129.infrastructure.persistence.JdbcJobCatalog;
import fr.emu129.infrastructure.persistence.JdbcKnownZaapRepository;
import fr.emu129.infrastructure.persistence.JdbcLaidObjectRepository;
import fr.emu129.infrastructure.persistence.JdbcLoginScreenRepository;
import fr.emu129.infrastructure.persistence.JdbcMapRepository;
import fr.emu129.infrastructure.persistence.JdbcMarriageRepository;
import fr.emu129.infrastructure.persistence.JdbcMazeRepository;
import fr.emu129.infrastructure.persistence.JdbcMerchantRepository;
import fr.emu129.infrastructure.persistence.JdbcMonsterRepository;
import fr.emu129.infrastructure.persistence.JdbcMountBagRepository;
import fr.emu129.infrastructure.persistence.JdbcMountCatalog;
import fr.emu129.infrastructure.persistence.JdbcMountRepository;
import fr.emu129.infrastructure.persistence.JdbcNpcRepository;
import fr.emu129.infrastructure.persistence.JdbcOwnedHouseRepository;
import fr.emu129.infrastructure.persistence.JdbcOwnedParkRepository;
import fr.emu129.infrastructure.persistence.JdbcPhoenixStatueRepository;
import fr.emu129.infrastructure.persistence.JdbcPrismRepository;
import fr.emu129.infrastructure.persistence.JdbcPrisonRepository;
import fr.emu129.infrastructure.persistence.JdbcPrisonerRepository;
import fr.emu129.infrastructure.persistence.JdbcQuestRepository;
import fr.emu129.infrastructure.persistence.JdbcRememberedLoginStore;
import fr.emu129.infrastructure.persistence.JdbcRestPlaceRepository;
import fr.emu129.infrastructure.persistence.JdbcSceneryTouchRepository;
import fr.emu129.infrastructure.persistence.JdbcSpellbookRepository;
import fr.emu129.infrastructure.persistence.JdbcTaxCollectorRepository;
import fr.emu129.infrastructure.persistence.JdbcTeleporterRepository;
import fr.emu129.infrastructure.persistence.JdbcTerritoryRepository;
import fr.emu129.infrastructure.persistence.JdbcTitleRepository;
import fr.emu129.infrastructure.persistence.JdbcVillageOwnerRepository;
import fr.emu129.infrastructure.persistence.JdbcZaapRepository;
import fr.emu129.infrastructure.persistence.JdbcZaapiRepository;
import fr.emu129.infrastructure.persistence.TransactionalUnitOfWork;
import fr.emu129.infrastructure.presence.InMemoryPresenceRegistry;
import fr.emu129.infrastructure.schedule.ExecutorFightScheduler;
import fr.emu129.infrastructure.security.BcryptPasswordHasher;
import fr.emu129.infrastructure.ticket.InMemoryGameTicketStore;
import fr.emu129.infrastructure.ticket.InMemoryLoginTokenStore;
import fr.emu129.network.game.ItemStatisticsText;

/** Câblage des adaptateurs de sortie. La source de données et Flyway viennent de Spring Boot. */
@Configuration(proxyBeanMethods = false)
class InfrastructureConfiguration {

    @Bean
    ExecutorFightScheduler fightScheduler() {
        return new ExecutorFightScheduler();
    }

    @Bean
    TransactionalUnitOfWork unitOfWork(PlatformTransactionManager transactions) {
        return new TransactionalUnitOfWork(new TransactionTemplate(transactions));
    }

    @Bean
    JdbcAccountRepository accountRepository(LoginDatabase login) {
        return new JdbcAccountRepository(login.jdbc());
    }

    @Bean
    JdbcRememberedLoginStore rememberedLoginStore(LoginDatabase login) {
        return new JdbcRememberedLoginStore(login.jdbc());
    }

    @Bean
    JdbcCharacterRepository characterRepository(JdbcClient jdbc) {
        return new JdbcCharacterRepository(jdbc);
    }

    @Bean
    JdbcSpellbookRepository spellbookRepository(JdbcClient jdbc) {
        return new JdbcSpellbookRepository(jdbc);
    }

    @Bean
    JdbcBreedRepository breedRepository(WorldDatabase world) {
        return new JdbcBreedRepository(world.jdbc());
    }

    @Bean
    JdbcKnownZaapRepository knownZaapRepository(JdbcClient jdbc) {
        return new JdbcKnownZaapRepository(jdbc);
    }

    @Bean
    JdbcMarriageRepository marriageRepository(JdbcClient jdbc) {
        return new JdbcMarriageRepository(jdbc);
    }

    @Bean
    JdbcContactRepository contactRepository(JdbcClient jdbc) {
        return new JdbcContactRepository(jdbc);
    }

    @Bean
    JdbcEquipmentSetRepository equipmentSetRepository(JdbcClient jdbc) {
        return new JdbcEquipmentSetRepository(jdbc);
    }

    @Bean
    JdbcItemShortcutRepository itemShortcutRepository(JdbcClient jdbc) {
        return new JdbcItemShortcutRepository(jdbc);
    }

    @Bean
    JdbcEmoteRepository emoteRepository(JdbcClient jdbc) {
        return new JdbcEmoteRepository(jdbc);
    }

    @Bean
    JdbcGearExpressionRepository gearExpressionRepository(WorldDatabase world) {
        return new JdbcGearExpressionRepository(world.jdbc());
    }

    @Bean
    JdbcTitleRepository titleRepository(JdbcClient jdbc) {
        return new JdbcTitleRepository(jdbc);
    }

    @Bean
    LangAchievementCatalog achievementCatalog(EmuProperties properties) {
        return LangAchievementCatalog.french(Path.of(properties.lang().directory()).toAbsolutePath().normalize());
    }

    @Bean
    LangTitleCatalog titleCatalog(EmuProperties properties) {
        return LangTitleCatalog.french(Path.of(properties.lang().directory()).toAbsolutePath().normalize());
    }

    // Les news viennent du flux du site quand emu.server.news-feed est réglé, sinon de la table login_news.
    @Bean
    LoginScreenRepository loginScreenRepository(LoginDatabase login, EmuProperties properties, Clock clock) {
        JdbcLoginScreenRepository database = new JdbcLoginScreenRepository(login.jdbc());
        String feed = properties.server().newsFeed();
        return feed.isBlank() ? database : RssLoginNewsFeed.fromUrl(database, URI.create(feed), clock);
    }

    @Bean
    BcryptPasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    InMemoryGameTicketStore gameTicketStore(EmuProperties properties, Clock clock) {
        return new InMemoryGameTicketStore(clock, properties.network().ticketTimeToLive());
    }

    @Bean
    InMemoryLoginTokenStore loginTokenStore(EmuProperties properties, Clock clock) {
        return new InMemoryLoginTokenStore(clock, properties.network().loginTokenTimeToLive());
    }

    @Bean
    InMemoryEventBus eventBus() {
        return new InMemoryEventBus();
    }

    @Bean
    JdbcMapRepository mapRepository(WorldDatabase world) {
        return new JdbcMapRepository(world.jdbc(), world.transaction());
    }

    @Bean
    JdbcExperienceRepository experienceRepository(WorldDatabase world) {
        return new JdbcExperienceRepository(world.jdbc());
    }

    @Bean
    JdbcDungeonRepository dungeonRepository(WorldDatabase world) {
        return new JdbcDungeonRepository(world.jdbc());
    }

    @Bean
    JdbcTeleporterRepository teleporterRepository(WorldDatabase world) {
        return new JdbcTeleporterRepository(world.jdbc());
    }

    @Bean
    JdbcNpcRepository npcRepository(WorldDatabase world) {
        return new JdbcNpcRepository(world.jdbc());
    }

    @Bean
    JdbcZaapRepository zaapRepository(WorldDatabase world) {
        return new JdbcZaapRepository(world.jdbc());
    }

    @Bean
    JdbcDocumentRepository documentRepository(WorldDatabase world) {
        return new JdbcDocumentRepository(world.jdbc());
    }

    @Bean
    JdbcPhoenixStatueRepository phoenixStatueRepository(WorldDatabase world) {
        return new JdbcPhoenixStatueRepository(world.jdbc());
    }

    @Bean
    JdbcRestPlaceRepository restPlaceRepository(WorldDatabase world) {
        return new JdbcRestPlaceRepository(world.jdbc());
    }

    @Bean
    JdbcZaapiRepository zaapiRepository(WorldDatabase world) {
        return new JdbcZaapiRepository(world.jdbc());
    }

    @Bean
    JdbcMazeRepository mazeRepository(WorldDatabase world) {
        return new JdbcMazeRepository(world.jdbc());
    }

    @Bean
    JdbcGateRepository gateRepository(WorldDatabase world) {
        return new JdbcGateRepository(world.jdbc());
    }

    @Bean
    JdbcSceneryTouchRepository sceneryTouchRepository(WorldDatabase world) {
        return new JdbcSceneryTouchRepository(world.jdbc());
    }

    @Bean
    JdbcInteractiveObjectRepository interactiveObjectRepository(WorldDatabase world) {
        return new JdbcInteractiveObjectRepository(world.jdbc());
    }

    @Bean
    JdbcMonsterRepository monsterRepository(WorldDatabase world) {
        return new JdbcMonsterRepository(world.jdbc(), world.transaction());
    }

    @Bean
    JdbcCombatDataRepository combatDataRepository(EmuProperties properties, WorldDatabase world) {
        return new JdbcCombatDataRepository(world.jdbc(), DropScope.of(properties.drops().allItems()));
    }

    @Bean
    JdbcEncyclopediaSource encyclopediaSource(EmuProperties properties, WorldDatabase world) {
        return new JdbcEncyclopediaSource(world.jdbc(), DropScope.of(properties.drops().allItems()));
    }

    @Bean
    LangEncyclopediaTexts encyclopediaTexts(EmuProperties properties) {
        return LangEncyclopediaTexts.french(Path.of(properties.lang().directory()).toAbsolutePath().normalize());
    }

    @Bean
    JdbcItemTemplateRepository itemTemplateRepository(WorldDatabase world) {
        return new JdbcItemTemplateRepository(world.jdbc());
    }

    @Bean
    JdbcJobCatalog jobCatalog(WorldDatabase world) {
        return new JdbcJobCatalog(world.jdbc());
    }

    @Bean
    JdbcCharacterJobRepository characterJobRepository(JdbcClient jdbc) {
        return new JdbcCharacterJobRepository(jdbc);
    }

    @Bean
    JdbcHouseRepository houseRepository(WorldDatabase world) {
        return new JdbcHouseRepository(world.jdbc());
    }

    @Bean
    JdbcOwnedHouseRepository ownedHouseRepository(JdbcClient jdbc) {
        return new JdbcOwnedHouseRepository(jdbc);
    }

    @Bean
    JdbcOwnedParkRepository ownedParkRepository(JdbcClient jdbc) {
        return new JdbcOwnedParkRepository(jdbc);
    }

    @Bean
    JdbcHouseChestRepository houseChestRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates) {
        return new JdbcHouseChestRepository(jdbc, templates);
    }

    @Bean
    JdbcJackpotRepository jackpotRepository(JdbcClient jdbc) {
        return new JdbcJackpotRepository(jdbc);
    }

    @Bean
    JdbcTaxCollectorRepository taxCollectorRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates) {
        return new JdbcTaxCollectorRepository(jdbc, templates);
    }

    @Bean
    JdbcPrismRepository prismRepository(JdbcClient jdbc) {
        return new JdbcPrismRepository(jdbc);
    }

    @Bean
    JdbcVillageOwnerRepository villageOwnerRepository(JdbcClient jdbc) {
        return new JdbcVillageOwnerRepository(jdbc);
    }

    @Bean
    JdbcHuntRepository huntRepository(JdbcClient jdbc) {
        return new JdbcHuntRepository(jdbc);
    }

    @Bean
    JdbcIncarnationRepository incarnationRepository(WorldDatabase world) {
        return new JdbcIncarnationRepository(world.jdbc());
    }

    @Bean
    JdbcPrisonRepository prisonRepository(WorldDatabase world) {
        return new JdbcPrisonRepository(world.jdbc());
    }

    @Bean
    JdbcPrisonerRepository prisonerRepository(JdbcClient jdbc) {
        return new JdbcPrisonerRepository(jdbc);
    }

    @Bean
    JdbcTerritoryRepository territoryRepository(WorldDatabase world) {
        return new JdbcTerritoryRepository(world.jdbc());
    }

    @Bean
    JdbcIntroductionRepository introductionRepository(JdbcClient jdbc) {
        return new JdbcIntroductionRepository(jdbc);
    }

    @Bean
    JdbcGuildRepository guildRepository(JdbcClient jdbc) {
        return new JdbcGuildRepository(jdbc);
    }

    @Bean
    JdbcAchievementRepository achievementRepository(JdbcClient jdbc) {
        return new JdbcAchievementRepository(jdbc);
    }

    @Bean
    JdbcCharacterQuestRepository characterQuestRepository(JdbcClient jdbc) {
        return new JdbcCharacterQuestRepository(jdbc);
    }

    @Bean
    JdbcQuestRepository questRepository(WorldDatabase world) {
        return new JdbcQuestRepository(world.jdbc());
    }

    @Bean
    JdbcMountCatalog mountCatalog(WorldDatabase world) {
        return new JdbcMountCatalog(world.jdbc());
    }

    @Bean
    JdbcMountRepository mountRepository(JdbcClient jdbc, JdbcMountCatalog catalog) {
        return new JdbcMountRepository(jdbc, catalog);
    }

    @Bean
    JdbcLaidObjectRepository laidObjectRepository(JdbcClient jdbc, JdbcMountCatalog catalog) {
        return new JdbcLaidObjectRepository(jdbc, catalog);
    }

    @Bean
    JdbcInventoryRepository inventoryRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates) {
        return new JdbcInventoryRepository(jdbc, templates);
    }

    @Bean
    JdbcBankRepository bankRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates) {
        return new JdbcBankRepository(jdbc, templates);
    }

    @Bean
    JdbcAuctionHouseRepository auctionHouseRepository(WorldDatabase world) {
        return new JdbcAuctionHouseRepository(world.jdbc());
    }

    @Bean
    JdbcAuctionRepository auctionRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates) {
        return new JdbcAuctionRepository(jdbc, templates);
    }

    @Bean
    JdbcMountBagRepository mountBagRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates) {
        return new JdbcMountBagRepository(jdbc, templates);
    }

    @Bean
    JdbcMerchantRepository merchantRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates, Clock clock) {
        return new JdbcMerchantRepository(jdbc, templates, clock);
    }

    @Bean
    SwfClientMapLibrary clientMapLibrary(EmuProperties properties) {
        return SwfClientMapLibrary.configured(properties.world().clientMaps());
    }

    @Bean
    LangFiles langFiles(EmuProperties properties, JdbcItemTemplateRepository templates, WorldDatabase world) {
        return new LangFiles(Path.of(properties.lang().directory()).toAbsolutePath().normalize(),
                new ServerIdentity(properties.login().serverId(), properties.server().name(),
                        properties.server().description(), properties.server().website()),
                Map.of(ItemStatisticsText.FILE, SingletonSupplier.of(
                        () -> ItemStatisticsText.write(templates.findAll())),
                        JdbcBestiaryText.FILE, SingletonSupplier.of(
                                new JdbcBestiaryText(world.jdbc(), DropScope.of(properties.drops().allItems()))::write)));
    }

    @Bean
    InMemoryPresenceRegistry presenceRegistry() {
        return new InMemoryPresenceRegistry();
    }
}
