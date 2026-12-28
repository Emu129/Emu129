package fr.emu129.bootstrap.config;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.AchievementRepository;
import fr.emu129.application.port.out.AuctionHouseRepository;
import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ClientMapLibrary;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.ContactRepository;
import fr.emu129.application.port.out.DocumentRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.DungeonRepository;
import fr.emu129.application.port.out.EmoteRepository;
import fr.emu129.application.port.out.EncyclopediaSource;
import fr.emu129.application.port.out.EncyclopediaTexts;
import fr.emu129.application.port.out.EquipmentSetRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.GameTicketIssuer;
import fr.emu129.application.port.out.GameTicketRedeemer;
import fr.emu129.application.port.out.GateRepository;
import fr.emu129.application.port.out.GearExpressionRepository;
import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.application.port.out.HouseChestRepository;
import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.HuntRepository;
import fr.emu129.application.port.out.IncarnationRepository;
import fr.emu129.application.port.out.IntroductionRepository;
import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.port.out.ItemShortcutRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.application.port.out.LaidObjectRepository;
import fr.emu129.application.port.out.LoginTokenStore;
import fr.emu129.application.port.out.JackpotRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MarriageRepository;
import fr.emu129.application.port.out.MazeRepository;
import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.MountBagRepository;
import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.application.port.out.OwnedParkRepository;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.application.port.out.PhoenixStatueRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.application.port.out.PrismRepository;
import fr.emu129.application.port.out.PrisonRepository;
import fr.emu129.application.port.out.PrisonerRepository;
import fr.emu129.application.port.out.RestPlaceRepository;
import fr.emu129.application.port.out.SceneryTouchRepository;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.port.out.TaxCollectorRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.port.out.TerritoryRepository;
import fr.emu129.application.port.out.TitleCatalog;
import fr.emu129.application.port.out.TitleRepository;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.port.out.KnownZaapRepository;
import fr.emu129.application.port.out.VillageOwnerRepository;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.application.port.out.ZaapiRepository;
import fr.emu129.application.service.account.AdministerAccountsService;
import fr.emu129.application.service.account.AuthenticateAccountService;
import fr.emu129.application.service.account.IssueGameTicketService;
import fr.emu129.application.service.account.LoginTokenService;
import fr.emu129.application.service.account.ManageOwnAccountService;
import fr.emu129.application.service.account.ProvisionDefaultAccountService;
import fr.emu129.application.service.account.RedeemGameTicketService;
import fr.emu129.application.service.account.RememberedLoginService;
import fr.emu129.application.service.achievement.Achievements;
import fr.emu129.application.service.admin.AchievementCommands;
import fr.emu129.application.service.admin.AdminConsoleService;
import fr.emu129.application.service.admin.AllegianceCommands;
import fr.emu129.application.service.admin.CharacterCommands;
import fr.emu129.application.service.admin.CombatCommands;
import fr.emu129.application.service.admin.ConquestCommands;
import fr.emu129.application.service.admin.ForgeCommands;
import fr.emu129.application.service.admin.GuildCommands;
import fr.emu129.application.service.admin.HuntCommands;
import fr.emu129.application.service.admin.IdentityCommands;
import fr.emu129.application.service.admin.JobCommands;
import fr.emu129.application.service.admin.MapCommands;
import fr.emu129.application.service.admin.MerchantCommands;
import fr.emu129.application.service.admin.MountCommands;
import fr.emu129.application.service.admin.PlayerCommands;
import fr.emu129.application.service.admin.QuestCommands;
import fr.emu129.application.service.admin.WorldEditCommands;
import fr.emu129.application.service.character.AdministerCharactersService;
import fr.emu129.application.service.character.AfterlifeService;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.CreateCharacterService;
import fr.emu129.application.service.character.Defeats;
import fr.emu129.application.service.character.DeleteCharacterService;
import fr.emu129.application.service.character.Energies;
import fr.emu129.application.service.character.ListCharactersService;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.ProgressCharacterService;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.SelectCharacterService;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.SuggestCharacterNameService;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.chat.ChatCommandService;
import fr.emu129.application.service.chat.TitleChatCommand;
import fr.emu129.application.service.encyclopedia.EncyclopediaService;
import fr.emu129.application.service.conquest.ConquestService;
import fr.emu129.application.service.conquest.Dominion;
import fr.emu129.application.service.conquest.FortuneTelling;
import fr.emu129.application.service.conquest.VillageGates;
import fr.emu129.application.service.conquest.VillageGuards;
import fr.emu129.application.service.exchange.AuctionService;
import fr.emu129.application.service.exchange.EstatePayments;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.HouseChests;
import fr.emu129.application.service.exchange.JointCraftService;
import fr.emu129.application.service.exchange.JointForgeService;
import fr.emu129.application.service.exchange.MerchantService;
import fr.emu129.application.service.exchange.MountBagService;
import fr.emu129.application.service.exchange.TaxCollectorChests;
import fr.emu129.application.service.exchange.TrashBins;
import fr.emu129.application.service.fight.DropConditions;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.fight.FightSpectators;
import fr.emu129.application.service.fight.SoulArena;
import fr.emu129.application.service.game.ChatAudience;
import fr.emu129.application.service.game.DescribeMapService;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.LeaveGameService;
import fr.emu129.application.service.game.Archmonsters;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MoveService;
import fr.emu129.application.service.game.RollDiceService;
import fr.emu129.application.service.game.SpeakService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildAdministration;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.guild.GuildTravel;
import fr.emu129.application.service.guild.TaxCollectorService;
import fr.emu129.application.service.house.GuildHouseService;
import fr.emu129.application.service.house.Homes;
import fr.emu129.application.service.house.HouseRest;
import fr.emu129.application.service.house.HouseService;
import fr.emu129.application.service.hunt.HuntService;
import fr.emu129.application.service.item.Boosts;
import fr.emu129.application.service.item.Consumables;
import fr.emu129.application.service.item.EquipmentSetsService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.GroundItemsService;
import fr.emu129.application.service.item.Incarnations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.item.ItemShortcutsService;
import fr.emu129.application.service.item.LivingItemsService;
import fr.emu129.application.service.item.ManageInventoryService;
import fr.emu129.application.service.item.PetCare;
import fr.emu129.application.service.item.WeaponWear;
import fr.emu129.application.service.item.Wearers;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.ResourceProtectors;
import fr.emu129.application.service.job.SharedCraftPositions;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.application.service.mount.GuildParkService;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.application.service.mount.Paddocks;
import fr.emu129.application.service.mount.ParkAccess;
import fr.emu129.application.service.npc.DialogConditions;
import fr.emu129.application.service.npc.Minigames;
import fr.emu129.application.service.npc.Passages;
import fr.emu129.application.service.npc.SpellForgetting;
import fr.emu129.application.service.npc.TalkToNpcService;
import fr.emu129.application.service.prison.Prisons;
import fr.emu129.application.service.quest.CityLoyalty;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.social.ExpressService;
import fr.emu129.application.service.social.AvailabilityService;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.social.ManageContactsService;
import fr.emu129.application.service.social.MarriageService;
import fr.emu129.application.service.social.PartyService;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.application.service.world.Gates;
import fr.emu129.application.service.world.MovingMaze;
import fr.emu129.application.service.world.ReadDocumentService;
import fr.emu129.application.service.world.RelicGuardians;
import fr.emu129.application.service.world.Scenery;
import fr.emu129.application.service.world.SynchronizeClientMapsService;
import fr.emu129.application.service.world.TouchableScenery;
import fr.emu129.application.service.world.UseInteractiveObjectService;
import fr.emu129.application.service.world.UseZaapService;
import fr.emu129.application.service.world.UseZaapiService;
import fr.emu129.application.service.world.ZaapDiscoveries;
import fr.emu129.application.service.world.WanderMonstersService;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterNameGenerator;
import fr.emu129.domain.character.CharacterRules;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.StartingConditions;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.ZaapFares;

/** Câblage des cas d'usage : chaque service reçoit ses ports de sortie. */
@Configuration(proxyBeanMethods = false)
class ApplicationConfiguration {

    private final RandomSource randoms;

    ApplicationConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    CharacterRules characterRules(EmuProperties properties) {
        EmuProperties.Characters characters = properties.characters();
        return new CharacterRules(new StartingConditions(
                new MapPosition(characters.startMapId(), characters.startCellId()),
                new Level(characters.startLevel()),
                new Kamas(characters.startKamas())),
                characters.maxPerAccount());
    }

    @Bean
    AuthenticateAccountService authenticateAccountService(AccountRepository accounts, PasswordHasher hasher,
                                                          DomainEventPublisher events) {
        return new AuthenticateAccountService(accounts, hasher, events);
    }

    @Bean
    ProvisionDefaultAccountService provisionDefaultAccountService(AccountRepository accounts, PasswordHasher hasher) {
        return new ProvisionDefaultAccountService(accounts, hasher);
    }

    @Bean
    ManageOwnAccountService manageOwnAccountService(AccountRepository accounts, CharacterRepository characters,
                                                    PasswordHasher hasher, RememberedLoginStore rememberedLogins) {
        return new ManageOwnAccountService(accounts, characters, hasher, rememberedLogins);
    }

    @Bean
    EncyclopediaService encyclopediaService(EncyclopediaSource source, EncyclopediaTexts texts) {
        return new EncyclopediaService(source, texts);
    }

    @Bean
    AdministerAccountsService administerAccountsService(AccountRepository accounts, CharacterRepository characters,
                                                        PasswordHasher hasher, AccountDisconnector disconnector,
                                                        RememberedLoginStore rememberedLogins) {
        return new AdministerAccountsService(accounts, characters, hasher, disconnector, rememberedLogins);
    }

    @Bean
    IssueGameTicketService issueGameTicketService(GameTicketIssuer tickets) {
        return new IssueGameTicketService(tickets);
    }

    @Bean
    LoginTokenService loginTokenService(LoginTokenStore tokens, AccountRepository accounts,
                                        DomainEventPublisher events) {
        return new LoginTokenService(tokens, accounts, events);
    }

    @Bean
    RememberedLoginService rememberedLoginService(LoginTokenService loginTokens, RememberedLoginStore logins,
                                                  AccountRepository accounts) {
        return new RememberedLoginService(loginTokens, logins, accounts, Clock.systemUTC());
    }

    @Bean
    RedeemGameTicketService redeemGameTicketService(GameTicketRedeemer tickets, AccountRepository accounts) {
        return new RedeemGameTicketService(tickets, accounts);
    }

    @Bean
    ListCharactersService listCharactersService(CharacterRepository characters, InventoryRepository inventories,
                                                MerchantRepository merchants) {
        return new ListCharactersService(characters, inventories, merchants);
    }

    @Bean
    CreateCharacterService createCharacterService(CharacterRepository characters, DomainEventPublisher events,
                                                  CharacterRules rules, ExperienceRepository experience) {
        return new CreateCharacterService(characters, events, rules, experience);
    }

    @Bean
    DeleteCharacterService deleteCharacterService(CharacterRepository characters, DomainEventPublisher events) {
        return new DeleteCharacterService(characters, events);
    }

    @Bean
    SelectCharacterService selectCharacterService(CharacterRepository characters, InventoryRepository inventories,
                                                  Inventories bonuses, DomainEventPublisher events,
                                                  Spellbooks spellbooks, Jobs jobs,
                                                  RestPlaceRepository restPlaces, HouseRepository houses,
                                                  OwnedHouseRepository ownedHouses, GuildDirectory guilds) {
        return new SelectCharacterService(characters, inventories, bonuses, events, spellbooks, Optional.of(jobs),
                Clock.systemUTC(), new HouseRest(restPlaces, houses, ownedHouses, guilds)::isComfortableFor);
    }

    @Bean
    Spellbooks spellbooks(SpellbookRepository spellbooks, BreedRepository breeds) {
        return new Spellbooks(spellbooks, breeds);
    }

    /** Les Tourmenteurs et les armes de bandit transforment leur porteur. */
    @Bean
    Incarnations incarnations(IncarnationRepository repository, Inventories inventories, PresenceRegistry presence,
                              SpellbookRepository spellbookRepository, Spellbooks spellbooks) {
        Incarnations created = new Incarnations(repository, inventories, presence, spellbookRepository,
                Clock.systemUTC());
        spellbooks.incarnateWith(created::spellbookOf);
        inventories.onGearChanged(created::gearChanged);
        return created;
    }

    @Bean
    Progressions progressions(CharacterRepository characters, PresenceRegistry presence,
                              ExperienceRepository experience, Spellbooks spellbooks, Inventories inventories) {
        return new Progressions(characters, presence, experience, spellbooks, inventories);
    }

    @Bean
    Allegiances allegiances(CharacterRepository characters, PresenceRegistry presence, Progressions progressions) {
        return new Allegiances(characters, presence, progressions, Clock.systemUTC());
    }

    @Bean
    ProgressCharacterService progressCharacterService(PresenceRegistry presence, Spellbooks spellbooks,
                                                      Progressions progressions) {
        return new ProgressCharacterService(presence, spellbooks, progressions);
    }

    @Bean
    SuggestCharacterNameService suggestCharacterNameService(CharacterRepository characters) {
        return new SuggestCharacterNameService(
                new CharacterNameGenerator(randoms.forUser(CharacterNameGenerator.class)), characters);
    }

    @Bean
    SynchronizeClientMapsService synchronizeClientMapsService(ClientMapLibrary client, MapRepository maps) {
        return new SynchronizeClientMapsService(client, maps);
    }

    @Bean
    MoveService moveService(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                            CharacterRepository characters, DomainEventPublisher events, Lives lives,
                            Inventories inventories, Gates gates, MovingMaze maze) {
        MoveService move = new MoveService(presence, maps, teleporters, characters, events, lives, inventories);
        move.readLayoutsWith(map -> maze.withDoors(map.id(), gates.layoutOf(map)));
        move.onDeparture(maze::leftThrough);
        move.onArrival(gates::steppedOn);
        return move;
    }

    @Bean
    MovingMaze movingMaze(MazeRepository doors, PresenceRegistry presence) {
        return new MovingMaze(doors, presence, randoms.forUser(MovingMaze.class));
    }

    /** Les gardiens des reliques du Minotoror se promènent dès le démarrage. */
    @Bean
    RelicGuardians relicGuardians(MapPopulations populations, MapRepository maps, PresenceRegistry presence,
                                  FightScheduler scheduler, FightService fights) {
        RelicGuardians guardians = new RelicGuardians(populations, maps, presence, scheduler,
                randoms.forUser(RelicGuardians.class));
        fights.onMonstersDefeated(guardians::defeated);
        guardians.release();
        return guardians;
    }

    /** Les portes que les joueurs ouvrent : elles regardent qui, et quoi, se trouve sur leurs dalles. */
    @Bean
    Gates gates(GateRepository gates, PresenceRegistry presence, MapRepository maps, FightScheduler scheduler,
                GroundItemsService groundItems, MapPopulations populations) {
        Gates created = new Gates(gates, presence, maps, scheduler);
        created.watch(groundItems::itemAt, mapId -> populations.ifPopulated(mapId).stream()
                .flatMap(population -> population.monsterGroups().stream()).map(MonsterGroup::cellId)
                .collect(Collectors.toSet()));
        return created;
    }

    @Bean
    EnterGameService enterGameService(MapRepository maps, Inventories inventories,
                                      PresenceRegistry presence, DomainEventPublisher events,
                                      CharacterRepository characters, CharacterRules rules,
                                      Titles titles, GuildService guilds,
                                      IntroductionRepository introductions, Incarnations incarnations) {
        EnterGameService service = new EnterGameService(maps, inventories, presence, events, characters,
                rules.startingConditions().position(), titles::shown, guilds::identityOf,
                introductions);
        service.showLooksWith(incarnations::appearanceOf);
        return service;
    }

    @Bean
    GuildDirectory guildDirectory(GuildRepository guilds, CharacterRepository characters,
                                  ExperienceRepository experience, EmuProperties properties) {
        return new GuildDirectory(guilds, characters, experience, properties.guilds().minMembers());
    }

    @Bean
    GuildTravel guildTravel(PresenceRegistry presence, MapRepository maps, Inventories inventories,
                            TeleportService teleport) {
        return new GuildTravel(presence, maps, inventories, teleport);
    }

    /** Les guildes prennent leur part de l'expérience des combats, et leur blason suit les marchands. */
    @Bean
    GuildService guildService(PresenceRegistry presence, GuildRepository guilds, CharacterRepository characters,
                              Inventories inventories, MapRepository maps, ExperienceRepository experience,
                              Achievements achievements, UnitOfWork unitOfWork, FightService fights,
                              MerchantService merchants, EmuProperties properties, GuildDirectory directory) {
        GuildService created = new GuildService(presence, guilds, characters, inventories, maps, experience,
                achievements::scoreOf, unitOfWork, Clock.systemUTC(), properties.guilds().minMembers());
        fights.shareExperienceWith(created);
        // Sans le verrou des guildes : les marchands le demandent sous celui des échanges.
        merchants.showGuildsWith(owner -> directory.guildOf(owner).flatMap(directory::find).map(Guild::identity));
        return created;
    }

    /** Les percepteurs récoltent sur les combats de leur carte, et disparaissent avec leur guilde. */
    @Bean
    TaxCollectorService taxCollectorService(PresenceRegistry presence, GuildRepository guilds,
                                            TaxCollectorRepository collectors, MapRepository maps,
                                            GuildDirectory directory, ExchangeService exchanges,
                                            ItemTemplateRepository templates, Inventories inventories,
                                            FightService fights, GuildService guildService) {
        TaxCollectorChests chests = new TaxCollectorChests(exchanges, presence, collectors, templates, inventories,
                randoms.forUser(TaxCollectorChests.class));
        TaxCollectorService created = new TaxCollectorService(presence, guilds, collectors, maps, directory, chests,
                fights.sieges(), guildService, Clock.systemUTC(), randoms.forUser(TaxCollectorService.class));
        fights.sieges().reportTo(created);
        guildService.onDisbanded(created::dismissAll);
        return created;
    }

    @Bean
    Dominion dominion(PrismRepository prisms, VillageOwnerRepository villages, TerritoryRepository territories) {
        return new Dominion(prisms, villages, territories, Clock.systemUTC());
    }

    /** Les traques : contrats, parchemins de recherche, et ce que rapporte l'agression qui les règle. */
    @Bean
    HuntService huntService(PresenceRegistry presence, MapRepository maps, Allegiances allegiances, HuntRepository hunts,
                            ItemTemplateRepository templates, Inventories inventories, Gifts gifts,
                            Progressions progressions, FightScheduler scheduler, FightService fights,
                            Consumables consumables, TalkToNpcService dialogs) {
        HuntService created = new HuntService(presence, maps, allegiances, hunts, templates, inventories, gifts,
                progressions, scheduler, Clock.systemUTC(), randoms.forUser(HuntService.class));
        fights.settleHuntsWith(created);
        consumables.huntWith(created);
        dialogs.huntWith(created::search);
        return created;
    }

    /** La conquête de territoire, et tout ce qu'elle change : combats, récoltes, passages, gardiens et objets. */
    @Bean
    ConquestService conquestService(PresenceRegistry presence, MapRepository maps, Dominion dominion,
                                    Allegiances allegiances, FightService fights, Inventories inventories,
                                    TeleportService teleport, FightScheduler scheduler, ExchangeService exchanges,
                                    MapPopulations populations, MoveService moves, Consumables consumables,
                                    UseInteractiveObjectService interactiveObjects, TalkToNpcService dialogs) {
        VillageGates gates = new VillageGates(dominion, Clock.systemUTC());
        ConquestService created = new ConquestService(presence, maps, dominion,
                gates, allegiances, fights.prismSieges(), inventories,
                teleport, scheduler, Clock.systemUTC(), exchanges::isExchanging);
        fights.prismSieges().reportTo(created);
        fights.onMonstersDefeated((winner, defeated) -> created.monstersDefeated(winner, defeated.keySet()));
        fights.shieldMonstersWith(created::mayAttack);
        fights.onBackOnMap(created::fightEnded);
        fights.enrichWith(created);
        interactiveObjects.enrichWith(created);
        moves.guardPassagesWith(created::mayPass);
        consumables.conquerWith(created);
        populations.replaceMonstersWith(created::guardOn);
        dialogs.foretellWith(new FortuneTelling(populations, dominion, gates)::sees);
        created.onVillageTaken(new VillageGuards(populations, maps, presence, dominion)::relieve);
        return created;
    }

    /** Les prisons des cités, où finissent ceux qui perdent en terre ennemie. */
    @Bean
    Prisons prisons(PrisonRepository repository, PrisonerRepository prisoners, PresenceRegistry presence,
                    CharacterRepository characters, MapRepository maps, Allegiances allegiances, Dominion dominion,
                    Energies energies, SavePoints savePoints, Gifts gifts, FightService fights, MoveService moves,
                    TalkToNpcService dialogs) {
        Prisons created = new Prisons(repository, prisoners, presence, characters, maps, allegiances, dominion,
                energies, savePoints, gifts, Clock.systemUTC());
        fights.holdLosersWith(created);
        moves.guardPassagesWith(created);
        dialogs.guardPrisonsWith(created);
        return created;
    }

    @Bean
    GuildAdministration guildAdministration(GuildService service, GuildRepository guilds,
                                            CharacterRepository characters, UnitOfWork unitOfWork) {
        return new GuildAdministration(service, guilds, characters, unitOfWork);
    }

    @Bean
    AdministerCharactersService administerCharactersService(AccountRepository accounts, CharacterRepository characters,
                                                            PresenceRegistry presence, Progressions progressions,
                                                            Allegiances allegiances, GuildService guilds) {
        return new AdministerCharactersService(accounts, characters, presence, progressions, allegiances,
                guilds::identityOf);
    }

    @Bean
    Titles titles(TitleCatalog catalog, TitleRepository titles, CharacterRepository characters,
                  PresenceRegistry presence, GearExpressionRepository gear, Inventories inventories) {
        Titles created = new Titles(catalog, titles, characters, presence);
        Map<Integer, Integer> titlesByTemplate = gear.titlesByTemplate();
        created.showGearWith(characterId -> inventories.of(characterId).wornTemplateIds().stream()
                .filter(titlesByTemplate::containsKey).map(titlesByTemplate::get).sorted().findFirst().map(Title::new));
        inventories.onGearChanged((characterId, before, after) -> created.gearChanged(characterId));
        return created;
    }

    @Bean
    DescribeMapService describeMapService(PresenceRegistry presence, MapRepository maps, MapPopulations populations) {
        return new DescribeMapService(presence, maps, populations);
    }

    @Bean
    MapPopulations mapPopulations(NpcRepository npcs, MonsterRepository monsters, TeleporterRepository teleporters,
                                  EmuProperties properties) {
        Clock clock = Clock.systemUTC();
        EmuProperties.Archmonsters settings = properties.archmonsters();
        return new MapPopulations(npcs, monsters, teleporters, new MapPopulator(randoms.forUser(MapPopulator.class)),
                clock, new Archmonsters(monsters, randoms.forUser(Archmonsters.class), clock,
                        new Archmonsters.Settings(settings.chance(), settings.respawnDelay())));
    }

    @Bean
    LeaveGameService leaveGameService(PresenceRegistry presence, DomainEventPublisher events, Lives lives) {
        return new LeaveGameService(presence, events, lives);
    }

    @Bean
    ChatAudience chatAudience(PresenceRegistry presence, PartyService parties, FightService fights) {
        return new ChatAudience(presence, parties::partyOf, fights::teammatesOf);
    }

    @Bean
    SpeakService speakService(PresenceRegistry presence, DomainEventPublisher events, ChatAudience audience,
                              AvailabilityService availability) {
        return new SpeakService(presence, events, audience, availability::reaches);
    }

    @Bean
    AvailabilityService availabilityService(PresenceRegistry presence, AccountRepository accounts,
                                            ContactRepository contacts, MapRepository maps) {
        return new AvailabilityService(presence, accounts, contacts, maps);
    }

    @Bean
    RollDiceService rollDiceService(PresenceRegistry presence, ChatAudience audience) {
        return new RollDiceService(presence, audience, randoms.forUser(RollDiceService.class), Clock.systemUTC());
    }

    @Bean
    PartyService partyService(PresenceRegistry presence, Inventories inventories, MapRepository maps) {
        return new PartyService(presence, inventories, maps);
    }

    @Bean
    TeleportService teleportService(PresenceRegistry presence, MapRepository maps, CharacterRepository characters,
                                    DomainEventPublisher events) {
        return new TeleportService(presence, maps, characters, events);
    }

    @Bean
    ChatCommandService chatCommandService(PresenceRegistry presence, Titles titles) {
        ChatCommandService commands = new ChatCommandService(presence);
        commands.register(new TitleChatCommand(titles).command(), TitleChatCommand.aliases());
        return commands;
    }

    @Bean
    AdminConsoleService adminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportService teleport,
                                            Gifts gifts, MapPopulations populations, NpcRepository npcs,
                                            MonsterRepository monsters, Progressions progressions,
                                            CombatDataRepository combat, Inventories inventories, Lives lives,
                                            Energies energies,
                                            FightService fights, Dungeons dungeons, Spellbooks spellbooks,
                                            TeleporterRepository teleporters, Titles titles,
                                            MountService mounts, Jobs jobs, Quests quests, GuildService guilds,
                                            GuildAdministration guildAdministration, Allegiances allegiances,
                                            Achievements achievements, MerchantService merchants,
                                            MerchantRepository stands, SoulArena souls, ConquestService conquest,
                                            HuntService hunts,
                                            KnownEmotes emotes) {
        AdminConsoleService console = new AdminConsoleService(presence, maps, teleport, gifts,
                new MapCommands(presence, maps, populations, npcs, monsters, randoms.forUser(MapCommands.class)), progressions,
                new CombatCommands(combat, monsters, progressions, inventories, lives, energies), Optional.of(fights),
                Optional.of(dungeons), Optional.of(new PlayerCommands(presence, teleport)),
                Optional.of(new CharacterCommands(progressions, spellbooks, combat, presence)),
                Optional.of(new WorldEditCommands(maps, teleporters)),
                Optional.of(new IdentityCommands(titles, progressions, emotes)),
                Optional.of(new MountCommands(mounts, progressions, Clock.systemUTC())),
                Optional.of(new JobCommands(jobs, progressions)),
                Optional.of(new QuestCommands(quests, progressions)),
                Optional.of(new ForgeCommands(inventories, progressions)),
                Optional.of(new AllegianceCommands(allegiances, progressions)));
        console.register(new GuildCommands(guilds, guildAdministration, progressions));
        console.register(new AchievementCommands(achievements, progressions));
        console.register(new ConquestCommands(conquest));
        console.register(new HuntCommands(hunts, progressions));
        console.register(souls);
        console.register(new MerchantCommands(merchants, stands, progressions));
        return console;
    }

    @Bean
    Dungeons dungeons(DungeonRepository dungeons, CharacterRepository characters) {
        return new Dungeons(dungeons, characters, randoms.forUser(Dungeons.class));
    }

    @Bean
    FightService fightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                              CombatDataRepository combat, MonsterRepository monsters, Inventories inventories,
                              Incarnations incarnations, Lives lives, Progressions progressions, Gifts gifts,
                              Defeats defeats, Allegiances allegiances, FightScheduler scheduler,
                              Dungeons dungeons, MountService mounts, SoulArena souls, MoveService moves,
                              PartyService parties) {
        FightService service = new FightService(presence, maps, populations, combat, monsters, inventories,
                incarnations.fightingSpellbooks(), lives,
                progressions, gifts, defeats, allegiances, scheduler, Optional.of(dungeons), Clock.systemUTC(),
                randoms.forUser(FightService.class), mounts::shareFightExperience);
        service.captureMountsWith(mounts::capture);
        service.absorbExperienceWith(incarnations::absorb);
        service.captureSoulsWith(souls);
        moves.limitWith((player, layout, path) -> service.sentries().stopNearSentries(player, layout,
                service.aggressions().stopNearMonsters(player, layout, path)));
        moves.onStep(new Disguises(presence)::step);
        service.recognizePartiesWith((leader, newcomer) -> parties.partyOf(leader).contains(newcomer));
        return service;
    }

    @Bean
    FightSpectators fightSpectators(FightService fights) {
        return fights.spectators();
    }

    @Bean
    Energies energies(CharacterRepository characters, PresenceRegistry presence) {
        return new Energies(characters, presence);
    }

    @Bean
    Defeats defeats(Energies energies, SavePoints savePoints, CharacterRepository characters,
                    PresenceRegistry presence, Dungeons dungeons) {
        return new Defeats(energies, savePoints, characters, presence, Optional.of(dungeons));
    }

    @Bean
    ReadDocumentService readDocumentService(PresenceRegistry presence, MapRepository maps,
                                            DocumentRepository documents, Quests quests) {
        return new ReadDocumentService(presence, maps, documents, quests);
    }

    @Bean
    AfterlifeService afterlifeService(PresenceRegistry presence, MapRepository maps, PhoenixStatueRepository statues,
                                      Energies energies, Inventories inventories, TeleportService teleport) {
        return new AfterlifeService(presence, maps, statues, energies, inventories, teleport);
    }

    @Bean
    SavePoints savePoints(CharacterRepository characters, CharacterRules rules) {
        return new SavePoints(characters, rules.startingConditions().position());
    }

    @Bean
    MarriageService marriageService(PresenceRegistry presence, CharacterRepository characters,
                                    MarriageRepository marriages, Inventories inventories, MapRepository maps,
                                    TeleportService teleport) {
        return new MarriageService(presence, characters, marriages, inventories, maps, teleport);
    }

    @Bean
    Wearers wearers(CharacterQuestRepository quests, Jobs jobs, MarriageRepository marriages, MapRepository maps) {
        return new Wearers(quests, Optional.of(jobs), Optional.of(marriages), mapId -> maps.findById(mapId)
                .map(map -> OptionalInt.of(map.coordinates().subAreaId())).orElse(OptionalInt.empty()));
    }

    @Bean
    TalkToNpcService talkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                                      NpcRepository npcs, TeleportService teleport, Gifts gifts,
                                      BankRepository banks, Jobs jobs, Quests quests, Inventories inventories,
                                      Wearers wearers, Allegiances allegiances,
                                      Spellbooks spellbooks, Progressions progressions, MarriageService marriages,
                                      JackpotRepository jackpots,
                                      KnownEmotes emotes) {
        Passages passages = new Passages(npcs, inventories, Clock.systemUTC());
        TalkToNpcService talk = new TalkToNpcService(presence, maps, populations, npcs, teleport, gifts, banks,
                Optional.of(jobs), Optional.of(quests), Optional.of(passages),
                Optional.of(new DialogConditions(inventories, wearers, allegiances, spellbooks)),
                Optional.of(allegiances));
        talk.resetWith(progressions::reset, new SpellForgetting(presence, progressions, passages));
        talk.marryWith(marriages);
        talk.changeLooksWith(new Disguises(presence)::change);
        talk.teachEmotesWith(emotes);
        talk.playWith(new Minigames(presence, teleport, gifts, jackpots));
        talk.gambleWith(randoms.forUser(TalkToNpcService.class)::nextInt);
        return talk;
    }

    @Bean
    SoulArena soulArena(PresenceRegistry presence, Inventories inventories, ItemTemplateRepository itemTemplates,
                        MonsterRepository monsters, MapRepository maps, MapPopulations populations) {
        return new SoulArena(presence, inventories, itemTemplates, monsters, maps, populations);
    }

    /** Les quêtes avancent aussi en découvrant une carte et en gagnant un combat contre des monstres. */
    @Bean
    Quests quests(QuestRepository quests, CharacterQuestRepository progress, PresenceRegistry presence,
                  Progressions progressions, Gifts gifts, Inventories inventories, Spellbooks spellbooks,
                  FightService fights, DescribeMapService maps, Jobs jobs, CharacterJobRepository practices,
                  Allegiances allegiances, Wearers wearers) {
        Quests created = new Quests(quests, progress, presence, progressions, gifts, inventories, spellbooks);
        fights.onMonstersDefeated(created::monstersDefeated);
        fights.onDefeat(created::lostAgainst);
        fights.onDuelWon(created::duelWon);
        fights.checkDropsWith(new DropConditions(jobs, created, inventories));
        created.checkConditionsWith(new DialogConditions(inventories, wearers, allegiances,
                spellbooks)::areMetBy);
        created.checkJobsWith((characterId, jobId) -> practices.load(characterId).stream()
                .anyMatch(practised -> practised.jobId() == jobId));
        CityLoyalty loyalty = new CityLoyalty(quests, progress, allegiances);
        created.onDeed(loyalty::witness);
        allegiances.onChange(loyalty::changed);
        maps.onMapDescribed(created::mapEntered);
        return created;
    }

    /** Tout ce que fait un personnage peut remplir un objectif de succès. */
    @Bean
    Achievements achievements(AchievementCatalog catalog, AchievementRepository repository, PresenceRegistry presence,
                              Progressions progressions, Titles titles, Gifts gifts, Jobs jobs,
                              CharacterQuestRepository quests,
                              MapRepository maps, FightService fights, DescribeMapService mapDescriptions,
                              Quests questLog, Workshops workshops, ManageInventoryService inventory,
                              MountService mounts) {
        Achievements created = new Achievements(catalog, repository, presence, progressions, titles, gifts,
                jobs, quests, maps, Clock.systemUTC());
        fights.onDeed(created::witness);
        fights.onGuardianFought(created::trialsAgainst);
        progressions.onDeed(created::witness);
        jobs.onDeed(created::witness);
        questLog.onDeed(created::witness);
        workshops.onDeed(created::witness);
        inventory.onDeed(created::witness);
        mounts.onDeed(created::witness);
        mapDescriptions.onMapDescribed(created::mapDiscovered);
        return created;
    }

    @Bean
    Inventories inventories(InventoryRepository inventories, CharacterRepository characters,
                            PresenceRegistry presence, ExperienceRepository experience, Lives lives,
                            MountRepository mounts, CharacterJobRepository jobs) {
        return new Inventories(inventories, characters, presence, experience, lives, mounts, jobs);
    }

    @Bean
    Jobs jobs(JobCatalog catalog, CharacterJobRepository jobs, PresenceRegistry presence, Inventories inventories,
              EmuProperties properties) {
        return new Jobs(catalog, jobs, presence, inventories, properties.jobs().experienceRate());
    }

    @Bean
    Paddocks paddocks(PresenceRegistry presence, MapRepository maps, CharacterRepository characters,
                      MountRepository mounts, MountCatalog catalog, LaidObjectRepository laidObjects) {
        return new Paddocks(presence, maps, characters, mounts, catalog, laidObjects,
                randoms.forUser(Paddocks.class), Clock.systemUTC());
    }

    @Bean
    MountService mountService(PresenceRegistry presence, MountRepository mounts, MountCatalog catalog,
                              ItemTemplateRepository itemTemplates, Inventories inventories, BankRepository bank,
                              AuctionRepository auctions, MountBagRepository mountBags, Paddocks paddocks,
                              MoveService move, OwnedParkRepository ownedParks, GuildDirectory guilds,
                              Incarnations incarnations) {
        MountService service = new MountService(presence, mounts, catalog, itemTemplates, inventories, bank, auctions, mountBags,
                randoms.forUser(MountService.class), paddocks, new ParkAccess(ownedParks, guilds), Clock.systemUTC());
        move.onMapChanged(service::rideToAnotherMap);
        incarnations.dismountWith(service::dismount);
        return service;
    }

    /** Les enclos suivent la vie de leur guilde. */
    @Bean
    GuildParkService guildParkService(PresenceRegistry presence, MountCatalog catalog, OwnedParkRepository ownedParks,
                                      GuildDirectory directory, MountService mounts, ExchangeService exchanges,
                                      Inventories inventories, GuildTravel travel, GuildService guilds) {
        GuildParkService created = new GuildParkService(presence, catalog, ownedParks, directory, mounts,
                new EstatePayments(exchanges, inventories), travel);
        guilds.onDisbanded(created::release);
        guilds.onDeparture((guild, member) -> created.leaveGuild(member));
        return created;
    }

    @Bean
    Lives lives(CharacterRepository characters, PresenceRegistry presence) {
        return new Lives(characters, presence, Clock.systemUTC());
    }

    @Bean
    Gifts gifts(ItemTemplateRepository itemTemplates, Inventories inventories) {
        return new Gifts(itemTemplates, inventories, randoms.forUser(Gifts.class));
    }

    @Bean
    Consumables consumables(PresenceRegistry presence, Lives lives, Energies energies,
                            Progressions progressions, Spellbooks spellbooks, Jobs jobs, Inventories inventories,
                            Gifts gifts, SavePoints savePoints, HouseRepository houses,
                            OwnedHouseRepository ownedHouses, TeleportService teleport, MapRepository maps,
                            SoulArena souls, MountService mounts, MarriageService marriages, AfterlifeService afterlife,
                            KnownEmotes emotes, FightService fights, SharedCraftPositions craftPositions) {
        Consumables created = new Consumables(presence, lives, energies, progressions, spellbooks, jobs, inventories, gifts,
                savePoints, new Homes(houses, ownedHouses), teleport, maps, randoms.forUser(Consumables.class));
        created.releaseSoulsWith(souls::release);
        created.changeLooksWith(new Disguises(presence)::change);
        created.camouflageWith(new Disguises(presence));
        created.standGuardWith(fights.sentries());
        created.shareCraftPositionsWith(craftPositions);
        created.teachEmotesWith(emotes);
        created.callMountsWith(mounts::toggleRide);
        created.divorceWith(marriages::isMarried, marriages::divorce);
        created.freeSoulsWith(id -> afterlife.releaseSoul(id).ifPresent(map -> presence.find(id).ifPresent(
                soul -> soul.connection().notify(new GameNotification.TeleportedAway(id, map)))));
        return created;
    }

    @Bean
    ManageInventoryService manageInventoryService(PresenceRegistry presence, Inventories inventories,
                                                  ItemTemplateRepository itemTemplates, Consumables consumables,
                                                  Wearers wearers, PetCare pets,
                                                  Allegiances allegiances) {
        ManageInventoryService service = new ManageInventoryService(presence, inventories, itemTemplates, consumables,
                wearers, pets);
        allegiances.onChange(service::takeOffUnmet);
        return service;
    }

    @Bean
    EquipmentSetsService equipmentSetsService(EquipmentSetRepository sets, Inventories inventories,
                                              PresenceRegistry presence, Wearers wearers) {
        return new EquipmentSetsService(sets, inventories, presence, wearers);
    }

    @Bean
    ItemShortcutsService itemShortcutsService(ItemShortcutRepository shortcuts, Inventories inventories) {
        return new ItemShortcutsService(shortcuts, inventories);
    }

    /** Les bonus d'une friandise durent quelques combats. */
    @Bean
    Boosts boosts(Inventories inventories, FightService fights) {
        Boosts boosts = new Boosts(inventories);
        fights.onFightFought(boosts::fightFought);
        return boosts;
    }

    /** Les armes éthérées s'usent à chaque combat. */
    @Bean
    WeaponWear weaponWear(Inventories inventories, PresenceRegistry presence, FightService fights) {
        WeaponWear wear = new WeaponWear(inventories, presence);
        fights.onFightFought(wear::fightFought);
        return wear;
    }

    @Bean
    GroundItemsService groundItemsService(PresenceRegistry presence, Inventories inventories, MapRepository maps,
                                          TeleporterRepository teleporters, LaidObjectRepository laidObjects,
                                          HouseRepository houses, FightScheduler scheduler) {
        return new GroundItemsService(presence, inventories, maps, teleporters, laidObjects, houses, scheduler);
    }

    /** Les familiers dévorent l'âme des monstres vaincus, et souffrent des défaites. */
    @Bean
    PetCare petCare(Inventories inventories, ItemTemplateRepository itemTemplates, PresenceRegistry presence,
                    FightService fights) {
        PetCare pets = new PetCare(inventories, itemTemplates, presence, Clock.systemUTC());
        fights.onMonstersDefeated(pets::monstersDefeated);
        fights.onFightLost(pets::fightLost);
        return pets;
    }

    @Bean
    LivingItemsService livingItemsService(PresenceRegistry presence, Inventories inventories,
                                          ItemTemplateRepository itemTemplates) {
        return new LivingItemsService(presence, inventories, itemTemplates, Clock.systemUTC());
    }

    @Bean
    ExchangeService exchangeService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                                    ItemTemplateRepository itemTemplates, Inventories inventories,
                                    BankRepository banks, Workshops workshops, UnitOfWork unitOfWork,
                                    FightScheduler scheduler) {
        return new ExchangeService(presence, maps, populations, itemTemplates, inventories, banks,
                randoms.forUser(ExchangeService.class), Optional.of(workshops), unitOfWork, scheduler);
    }

    @Bean
    Workshops workshops(Jobs jobs, Inventories inventories, ItemTemplateRepository itemTemplates,
                        EmuProperties properties) {
        return new Workshops(jobs, inventories, itemTemplates, randoms.forUser(Workshops.class),
                properties.jobs().forgemagicRate());
    }

    @Bean
    JointCraftService jointCraftService(ExchangeService exchanges, PresenceRegistry presence, Inventories inventories,
                                        Jobs jobs, Workshops workshops, MapRepository maps,
                                        InteractiveObjectRepository objects, FightScheduler scheduler,
                                        SharedCraftPositions craftPositions) {
        JointCraftService created = new JointCraftService(exchanges, presence, inventories, jobs, workshops, maps, objects,
                scheduler);
        created.sharePositionsWith(craftPositions);
        return created;
    }

    /** Partagées entre les runes de métier et la liste des artisans. */
    @Bean
    SharedCraftPositions sharedCraftPositions() {
        return new SharedCraftPositions();
    }

    @Bean
    JointForgeService jointForgeService(ExchangeService exchanges, PresenceRegistry presence, Inventories inventories,
                                        Workshops workshops, FightScheduler scheduler) {
        return new JointForgeService(exchanges, presence, inventories, workshops, scheduler);
    }

    @Bean
    AuctionService auctionService(ExchangeService exchanges, PresenceRegistry presence, AuctionHouseRepository houses,
                                  AuctionRepository auctions, ItemTemplateRepository itemTemplates,
                                  Inventories inventories) {
        return new AuctionService(exchanges, presence, houses, auctions, itemTemplates, inventories,
                Clock.systemUTC());
    }

    @Bean
    MountBagService mountBagService(ExchangeService exchanges, PresenceRegistry presence, MountRepository mounts,
                                    MountBagRepository mountBags, Inventories inventories) {
        return new MountBagService(exchanges, presence, mounts, mountBags, inventories);
    }

    @Bean
    MerchantService merchantService(ExchangeService exchanges, PresenceRegistry presence,
                                    MerchantRepository merchants, CharacterRepository characters,
                                    Inventories inventories, MapRepository maps, MapPopulations populations) {
        return new MerchantService(exchanges, presence, merchants, characters, inventories, maps, populations,
                randoms.forUser(MerchantService.class));
    }

    @Bean
    ManageContactsService manageContactsService(PresenceRegistry presence, AccountRepository accounts,
                                                CharacterRepository characters, ContactRepository contacts,
                                                AvailabilityService availability) {
        return new ManageContactsService(presence, accounts, characters, contacts, availability::seenBy);
    }

    @Bean
    KnownEmotes knownEmotes(PresenceRegistry presence, EmoteRepository emotes, Inventories inventories,
                            GearExpressionRepository gear, Progressions progressions) {
        KnownEmotes created = new KnownEmotes(presence, emotes, inventories, gear.emotes());
        inventories.onGearChanged(created::gearChanged);
        progressions.onDeed((characterId, deed) -> {
            if (deed instanceof Deed.LevelReached reached) {
                created.levelReached(characterId, reached.level());
            }
        });
        return created;
    }

    @Bean
    ExpressService expressService(PresenceRegistry presence, Lives lives, KnownEmotes emotes) {
        return new ExpressService(presence, lives, emotes);
    }

    @Bean
    UseZaapService useZaapService(PresenceRegistry presence, MapRepository maps, ZaapRepository zaaps,
                                  TeleportService teleport, SavePoints savePoints, ZaapDiscoveries discoveries,
                                  Inventories inventories, EmuProperties properties) {
        return new UseZaapService(presence, maps, zaaps, teleport, savePoints, discoveries, inventories,
                new ZaapFares(properties.zaaps().kamasPerMap()));
    }

    @Bean
    ZaapDiscoveries zaapDiscoveries(KnownZaapRepository known, ZaapRepository zaaps, PresenceRegistry presence,
                                    DescribeMapService mapDescriptions, EmuProperties properties) {
        ZaapDiscoveries created = new ZaapDiscoveries(known, zaaps, presence, properties.zaaps().knownFromStart());
        mapDescriptions.onMapDescribed(created::mapEntered);
        return created;
    }

    @Bean
    UseZaapiService useZaapiService(PresenceRegistry presence, ZaapiRepository zaapis, MapRepository maps,
                                    TeleportService teleport, Inventories inventories) {
        return new UseZaapiService(presence, zaapis, maps, teleport, inventories);
    }

    @Bean
    UseInteractiveObjectService useInteractiveObjectService(PresenceRegistry presence, MapRepository maps,
                                                            InteractiveObjectRepository objects,
                                                            TeleportService teleport, Gifts gifts, Lives lives,
                                                            FightScheduler scheduler, EmuProperties properties,
                                                            Jobs jobs, ExchangeService exchanges,
                                                            FightService fights, Gates gates, MovingMaze maze,
                                                            SceneryTouchRepository touches, SavePoints savePoints,
                                                            Inventories inventories, KnownEmotes emotes) {
        EmuProperties.Characters characters = properties.characters();
        UseInteractiveObjectService service = new UseInteractiveObjectService(presence, maps, objects, teleport, gifts,
                lives, scheduler,
                randoms.forUser(UseInteractiveObjectService.class),
                new MapPosition(characters.incarnamMapId(), characters.incarnamCellId()),
                Optional.of(jobs), Optional.of(exchanges),
                Optional.of(new ResourceProtectors(jobs.catalog(),
                        (harvester, protector) -> fights.fightMonsters(harvester, List.of(protector)),
                        randoms.forUser(ResourceProtectors.class), properties.jobs().protectorChance())));
        service.fitWith(gates, maze, new TouchableScenery(touches, teleport, savePoints, inventories, emotes),
                new TrashBins(exchanges), inventories);
        return service;
    }

    @Bean
    HouseService houseService(PresenceRegistry presence, AccountRepository accounts, HouseRepository houses,
                              OwnedHouseRepository ownedHouses, HouseChestRepository chests, MapRepository maps,
                              InteractiveObjectRepository objects, ExchangeService exchanges, Inventories inventories,
                              TeleportService teleport, GuildDirectory guilds) {
        return new HouseService(presence, accounts, houses, ownedHouses, chests,
                new HouseChests(exchanges, chests, inventories), new Scenery(maps, objects), teleport, guilds);
    }

    /** Les maisons partagées suivent la vie de leur guilde. */
    @Bean
    GuildHouseService guildHouseService(HouseService service, HouseRepository houses, OwnedHouseRepository ownedHouses,
                                        GuildDirectory directory, GuildTravel travel, MapRepository maps,
                                        InteractiveObjectRepository objects, GuildService guilds) {
        GuildHouseService created = new GuildHouseService(service, houses, ownedHouses, directory, travel, maps,
                new Scenery(maps, objects));
        guilds.onDisbanded(created::release);
        guilds.onDeparture((guild, member) -> created.leaveGuild(guild));
        return created;
    }

    /** Chaque groupe d'une carte occupée a une chance sur cinq de bouger à chaque passage. */
    @Bean
    WanderMonstersService wanderMonstersService(PresenceRegistry presence, MapRepository maps,
                                                TeleporterRepository teleporters, MapPopulations populations) {
        return new WanderMonstersService(presence, maps, teleporters, populations,
                randoms.forUser(WanderMonstersService.class), 5);
    }
}
