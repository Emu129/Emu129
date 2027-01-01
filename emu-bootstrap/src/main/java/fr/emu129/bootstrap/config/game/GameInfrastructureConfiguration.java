package fr.emu129.bootstrap.config.game;

import java.nio.file.Path;
import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.service.bot.BotAwareCharacterJobRepository;
import fr.emu129.application.service.bot.BotAwareCharacterQuestRepository;
import fr.emu129.application.service.bot.BotAwareCharacterRepository;
import fr.emu129.application.service.bot.BotAwareInventoryRepository;
import fr.emu129.application.service.bot.BotAwareMerchantRepository;
import fr.emu129.application.service.bot.BotAwareSpellbookRepository;
import fr.emu129.application.service.bot.BotRoster;
import fr.emu129.application.service.game.ExtensionMonsters;
import fr.emu129.application.service.game.ExtensionRules;
import fr.emu129.application.service.game.ExtensionSpells;
import fr.emu129.application.service.game.ExtensionWorld;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.WorldDatabase;
import fr.emu129.infrastructure.client.SwfClientMapLibrary;
import fr.emu129.infrastructure.lang.LangAchievementCatalog;
import fr.emu129.infrastructure.lang.LangEncyclopediaTexts;
import fr.emu129.infrastructure.lang.LangTitleCatalog;
import fr.emu129.infrastructure.persistence.DropScope;
import fr.emu129.infrastructure.persistence.JdbcAchievementRepository;
import fr.emu129.infrastructure.persistence.JdbcAuctionHouseRepository;
import fr.emu129.infrastructure.persistence.JdbcAuctionRepository;
import fr.emu129.infrastructure.persistence.JdbcBankRepository;
import fr.emu129.infrastructure.persistence.JdbcBreedRepository;
import fr.emu129.infrastructure.persistence.JdbcCharacterJobRepository;
import fr.emu129.infrastructure.persistence.JdbcCharacterQuestRepository;
import fr.emu129.infrastructure.persistence.JdbcCharacterRepository;
import fr.emu129.infrastructure.persistence.JdbcClassStatueRepository;
import fr.emu129.infrastructure.persistence.JdbcCombatDataRepository;
import fr.emu129.infrastructure.persistence.JdbcCommunitySource;
import fr.emu129.infrastructure.persistence.JdbcContactRepository;
import fr.emu129.infrastructure.persistence.JdbcCustomCommandRepository;
import fr.emu129.infrastructure.persistence.JdbcDocumentRepository;
import fr.emu129.infrastructure.persistence.JdbcDungeonRepository;
import fr.emu129.infrastructure.persistence.JdbcEmoteRepository;
import fr.emu129.infrastructure.persistence.JdbcEncyclopediaSource;
import fr.emu129.infrastructure.persistence.JdbcEquipmentSetRepository;
import fr.emu129.infrastructure.persistence.JdbcEventGuideSource;
import fr.emu129.infrastructure.persistence.JdbcEventRepository;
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
import fr.emu129.infrastructure.persistence.JdbcMapRepository;
import fr.emu129.infrastructure.persistence.JdbcMarriageRepository;
import fr.emu129.infrastructure.persistence.JdbcMazeRepository;
import fr.emu129.infrastructure.persistence.JdbcMerchantRepository;
import fr.emu129.infrastructure.persistence.JdbcModuleDataRepository;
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
import fr.emu129.infrastructure.persistence.JdbcRestPlaceRepository;
import fr.emu129.infrastructure.persistence.JdbcSceneryTouchRepository;
import fr.emu129.infrastructure.persistence.JdbcSoulVesselRepository;
import fr.emu129.infrastructure.persistence.JdbcSpellbookRepository;
import fr.emu129.infrastructure.persistence.JdbcTaxCollectorRepository;
import fr.emu129.infrastructure.persistence.JdbcTeleporterRepository;
import fr.emu129.infrastructure.persistence.JdbcTerritoryRepository;
import fr.emu129.infrastructure.persistence.JdbcTitleRepository;
import fr.emu129.infrastructure.persistence.JdbcVillageOwnerRepository;
import fr.emu129.infrastructure.persistence.JdbcZaapRepository;
import fr.emu129.infrastructure.persistence.JdbcZaapiRepository;
import fr.emu129.infrastructure.presence.InMemoryPresenceRegistry;
import fr.emu129.infrastructure.schedule.ExecutorFightScheduler;
import fr.emu129.infrastructure.ticket.InMemoryGameTicketStore;

/** Adaptateurs de sortie du serveur de jeu. */
@Configuration(proxyBeanMethods = false)
class GameInfrastructureConfiguration {

    @Bean
    ExecutorFightScheduler fightScheduler() {
        return new ExecutorFightScheduler();
    }

    @Bean
    CharacterRepository characterRepository(JdbcClient jdbc, BotRoster bots) {
        return new BotAwareCharacterRepository(new JdbcCharacterRepository(jdbc), bots);
    }

    @Bean
    SpellbookRepository spellbookRepository(JdbcClient jdbc, BotRoster bots) {
        return new BotAwareSpellbookRepository(new JdbcSpellbookRepository(jdbc), bots);
    }

    @Bean
    JdbcModuleDataRepository moduleDataRepository(JdbcClient jdbc) {
        return new JdbcModuleDataRepository(jdbc);
    }

    @Bean
    ExtensionSpells extensionSpells() {
        return new ExtensionSpells();
    }

    @Bean
    ExtensionRules extensionRules() {
        return new ExtensionRules();
    }

    @Bean
    BreedRepository breedRepository(WorldDatabase world, ExtensionSpells spells, ExtensionRules rules) {
        return rules.over(spells.over(new JdbcBreedRepository(world.jdbc())));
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
    JdbcCustomCommandRepository customCommandRepository(JdbcClient jdbc) {
        return new JdbcCustomCommandRepository(jdbc);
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

    @Bean
    InMemoryGameTicketStore gameTicketStore(EmuProperties properties, Clock clock) {
        return new InMemoryGameTicketStore(clock, properties.network().ticketTimeToLive());
    }

    @Bean
    MapRepository mapRepository(WorldDatabase world, ExtensionWorld extensions) {
        return extensions.over(new JdbcMapRepository(world.jdbc(), world.transaction()));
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
    TeleporterRepository teleporterRepository(WorldDatabase world, ExtensionWorld extensions) {
        return extensions.over(new JdbcTeleporterRepository(world.jdbc()));
    }

    @Bean
    NpcRepository npcRepository(WorldDatabase world, ExtensionWorld extensions) {
        return extensions.over(new JdbcNpcRepository(world.jdbc()));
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
    JdbcClassStatueRepository classStatueRepository(WorldDatabase world) {
        return new JdbcClassStatueRepository(world.jdbc());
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
    JdbcEventRepository eventRepository(WorldDatabase world) {
        return new JdbcEventRepository(world.jdbc());
    }

    @Bean
    JdbcEventGuideSource eventGuideSource(WorldDatabase world) {
        return new JdbcEventGuideSource(world.jdbc());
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
    JdbcSoulVesselRepository soulVesselRepository(WorldDatabase world) {
        return new JdbcSoulVesselRepository(world.jdbc());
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
    ExtensionWorld extensionWorld() {
        return new ExtensionWorld();
    }

    // Tout le jeu voit les objets des modules ; la base monde, que l'authentification lit aussi, n'en sait rien.
    @Bean
    @Primary
    ItemTemplateRepository gameItemTemplates(JdbcItemTemplateRepository world, ExtensionWorld extensions) {
        return extensions.over(world);
    }

    @Bean
    ExtensionMonsters extensionMonsters() {
        return new ExtensionMonsters();
    }

    @Bean
    MonsterRepository monsterRepository(WorldDatabase world, ExtensionMonsters extensions) {
        return extensions.over(new JdbcMonsterRepository(world.jdbc(), world.transaction()));
    }

    @Bean
    CombatDataRepository combatDataRepository(ServerRules rules, WorldDatabase world, ExtensionSpells spells,
                                              ExtensionMonsters monsters) {
        return spells.over(monsters.over(
                new JdbcCombatDataRepository(world.jdbc(), DropScope.of(rules.allItemsDrop()))));
    }

    @Bean
    JdbcEncyclopediaSource encyclopediaSource(ServerRules rules, WorldDatabase world) {
        return new JdbcEncyclopediaSource(world.jdbc(), DropScope.of(rules.allItemsDrop()));
    }

    @Bean
    LangEncyclopediaTexts encyclopediaTexts(EmuProperties properties) {
        return LangEncyclopediaTexts.french(Path.of(properties.lang().directory()).toAbsolutePath().normalize());
    }

    @Bean
    JdbcJobCatalog jobCatalog(WorldDatabase world) {
        return new JdbcJobCatalog(world.jdbc());
    }

    @Bean
    CharacterJobRepository characterJobRepository(JdbcClient jdbc, BotRoster bots) {
        return new BotAwareCharacterJobRepository(new JdbcCharacterJobRepository(jdbc), bots);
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
    JdbcHouseChestRepository houseChestRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        return new JdbcHouseChestRepository(jdbc, templates);
    }

    @Bean
    JdbcJackpotRepository jackpotRepository(JdbcClient jdbc) {
        return new JdbcJackpotRepository(jdbc);
    }

    @Bean
    JdbcTaxCollectorRepository taxCollectorRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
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
    JdbcCommunitySource communitySource(JdbcClient jdbc) {
        return new JdbcCommunitySource(jdbc);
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
    CharacterQuestRepository characterQuestRepository(JdbcClient jdbc) {
        return new BotAwareCharacterQuestRepository(new JdbcCharacterQuestRepository(jdbc),
                JdbcCharacterQuestRepository.ofBots(jdbc));
    }

    @Bean
    QuestRepository questRepository(WorldDatabase world, ExtensionWorld extensions) {
        return extensions.over(new JdbcQuestRepository(world.jdbc()));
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
    InventoryRepository inventoryRepository(JdbcClient jdbc, ItemTemplateRepository templates, BotRoster bots) {
        return new BotAwareInventoryRepository(new JdbcInventoryRepository(jdbc, templates), bots);
    }

    @Bean
    JdbcBankRepository bankRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        return new JdbcBankRepository(jdbc, templates);
    }

    @Bean
    JdbcAuctionHouseRepository auctionHouseRepository(WorldDatabase world) {
        return new JdbcAuctionHouseRepository(world.jdbc());
    }

    @Bean
    JdbcAuctionRepository auctionRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        return new JdbcAuctionRepository(jdbc, templates);
    }

    @Bean
    JdbcMountBagRepository mountBagRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        return new JdbcMountBagRepository(jdbc, templates);
    }

    @Bean
    BotAwareMerchantRepository merchantRepository(JdbcClient jdbc, ItemTemplateRepository templates, Clock clock,
                                                  BotRoster bots) {
        return new BotAwareMerchantRepository(new JdbcMerchantRepository(jdbc, templates, clock), bots);
    }

    @Bean
    SwfClientMapLibrary clientMapLibrary(EmuProperties properties) {
        return SwfClientMapLibrary.configured(properties.world().clientMaps());
    }

    @Bean
    InMemoryPresenceRegistry presenceRegistry() {
        return new InMemoryPresenceRegistry();
    }
}
