package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ClientMapLibrary;
import fr.emu129.application.port.out.DocumentRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.DungeonRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GateRepository;
import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.KnownZaapRepository;
import fr.emu129.application.port.out.LaidObjectRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MazeRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.SceneryTouchRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.application.port.out.ZaapiRepository;
import fr.emu129.application.service.account.VipMemberships;
import fr.emu129.application.service.account.VipPerks;
import fr.emu129.application.service.admin.ModerationCommands;
import fr.emu129.application.service.character.ClassPlaces;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.TrashBins;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.Archmonsters;
import fr.emu129.application.service.game.DescribeMapService;
import fr.emu129.application.service.game.ExtensionRules;
import fr.emu129.application.service.game.ExtensionWorld;
import fr.emu129.application.service.game.GuardedExits;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MoveService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.inventory.ManageInventoryService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.GroundItemsService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.ResourceProtectors;
import fr.emu129.application.service.prison.Prisons;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.application.service.world.DutyFreeAccess;
import fr.emu129.application.service.world.Gates;
import fr.emu129.application.service.world.MovingMaze;
import fr.emu129.application.service.world.ReadDocumentService;
import fr.emu129.application.service.world.RelicGuardians;
import fr.emu129.application.service.world.Shrines;
import fr.emu129.application.service.world.SynchronizeClientMapsService;
import fr.emu129.application.service.world.TouchableScenery;
import fr.emu129.application.service.world.UseInteractiveObjectService;
import fr.emu129.application.service.world.UseZaapService;
import fr.emu129.application.service.world.UseZaapiService;
import fr.emu129.application.service.world.WanderMonstersService;
import fr.emu129.application.service.world.ZaapDiscoveries;
import fr.emu129.bootstrap.config.RandomSource;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.scene.MapPopulator;

/** Le monde : cartes, déplacements, décor, zaaps et monstres qui s'y promènent. */
@Configuration(proxyBeanMethods = false)
class WorldConfiguration {

    private final RandomSource randoms;

    WorldConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    SynchronizeClientMapsService synchronizeClientMapsService(ClientMapLibrary client, MapRepository maps) {
        return new SynchronizeClientMapsService(client, maps);
    }

    @Bean
    MoveService moveService(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                            CharacterRepository characters, DomainEventPublisher events, Lives lives,
                            Inventories inventories, Gates gates, MovingMaze maze,
                            ExtensionWorld extensions) {
        MoveService move = new MoveService(presence, maps, teleporters, characters, events, lives, inventories);
        move.readLayoutsWith(map -> maze.withDoors(map.id(), gates.layoutOf(map)));
        move.onDeparture(maze::leftThrough);
        move.onArrival(gates::steppedOn);
        move.guardPassagesWith(new GuardedExits(extensions, presence));
        move.watchStepsWith(extensions::watcherOf);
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
    DescribeMapService describeMapService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                                          ExtensionWorld extensions) {
        DescribeMapService service = new DescribeMapService(presence, maps, populations);
        service.hideNpcsWith(extensions::hidesNpc);
        return service;
    }

    @Bean
    MapPopulations mapPopulations(NpcRepository npcs, MonsterRepository monsters, TeleporterRepository teleporters,
                                  ServerRules rules, Clock clock) {
        return new MapPopulations(npcs, monsters, teleporters, new MapPopulator(randoms.forUser(MapPopulator.class)),
                clock, new Archmonsters(monsters, randoms.forUser(Archmonsters.class), clock,
                        rules.archmonsters()));
    }

    @Bean
    TeleportService teleportService(PresenceRegistry presence, MapRepository maps, CharacterRepository characters,
                                    DomainEventPublisher events) {
        return new TeleportService(presence, maps, characters, events);
    }

    @Bean
    Dungeons dungeons(DungeonRepository dungeons, CharacterRepository characters) {
        return new Dungeons(dungeons, characters, randoms.forUser(Dungeons.class));
    }

    @Bean
    ReadDocumentService readDocumentService(PresenceRegistry presence, MapRepository maps,
                                            DocumentRepository documents, Quests quests) {
        return new ReadDocumentService(presence, maps, documents, quests);
    }

    @Bean
    GroundItemsService groundItemsService(PresenceRegistry presence, Inventories inventories, MapRepository maps,
                                          TeleporterRepository teleporters, LaidObjectRepository laidObjects,
                                          HouseRepository houses, FightScheduler scheduler) {
        return new GroundItemsService(presence, inventories, maps, teleporters, laidObjects, houses, scheduler);
    }

    /** La banque et les zaaps depuis n'importe où, pour les VIP. */
    @Bean
    VipPerks vipPerks(PresenceRegistry presence, MapRepository maps, VipMemberships memberships, Dungeons dungeons,
                      Prisons prisons, ExchangeService exchanges, ServerRules rules) {
        return new VipPerks(presence, maps, memberships, dungeons::contains,
                player -> player.mapId() == ModerationCommands.JAIL_MAP || prisons.holds(player),
                exchanges::isExchanging, rules.vipAnywhere());
    }

    @Bean
    UseZaapService useZaapService(PresenceRegistry presence, MapRepository maps, ZaapRepository zaaps,
                                  TeleportService teleport, SavePoints savePoints, ZaapDiscoveries discoveries,
                                  Inventories inventories, ServerRules rules, VipPerks perks) {
        return new UseZaapService(presence, maps, zaaps, teleport, savePoints, discoveries, inventories,
                rules.zaapFares(), perks);
    }

    @Bean
    DutyFreeAccess dutyFreeAccess(ServerRules rules, MapRepository maps, ExtensionRules extensions) {
        return new DutyFreeAccess(rules.dutyFreeOpen(), maps, extensions::opensDutyFreeMap);
    }

    @Bean
    ZaapDiscoveries zaapDiscoveries(KnownZaapRepository known, ZaapRepository zaaps, PresenceRegistry presence,
                                    DescribeMapService mapDescriptions, ServerRules rules) {
        ZaapDiscoveries created = new ZaapDiscoveries(known, zaaps, presence, rules.zaapsKnownFromStart());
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
                                                            FightScheduler scheduler, ServerRules rules,
                                                            Jobs jobs, ExchangeService exchanges,
                                                            FightService fights, Gates gates, MovingMaze maze,
                                                            SceneryTouchRepository touches, SavePoints savePoints,
                                                            Inventories inventories, KnownEmotes emotes,
                                                            Shrines shrines, ClassPlaces places,
                                                            ExtensionWorld extensions) {
        UseInteractiveObjectService service = new UseInteractiveObjectService(presence, maps, objects, teleport, gifts,
                lives, scheduler,
                randoms.forUser(UseInteractiveObjectService.class),
                places::incarnam,
                Optional.of(jobs), Optional.of(exchanges),
                Optional.of(new ResourceProtectors(jobs.catalog(),
                        (harvester, protector) -> fights.fightMonsters(harvester, List.of(protector)),
                        randoms.forUser(ResourceProtectors.class), rules.jobs().protectorChance())));
        service.fitWith(gates, maze,
                new TouchableScenery(touches, teleport, savePoints, inventories, emotes, gifts, shrines),
                new TrashBins(exchanges), inventories);
        service.watchTouchesWith(extensions::touchWatcherOf);
        return service;
    }

    /** La Source : ses quêtes, ses dons de deux heures, et ce qu'on ne porte que là où elle le permet. */
    @Bean
    Shrines shrines(PresenceRegistry presence, Inventories inventories, ItemTemplateRepository itemTemplates,
                    FightScheduler scheduler, Lives lives, Clock clock, Quests quests, FightService fights,
                    DescribeMapService mapDescriptions,
                    ManageInventoryService equipment) {
        Shrines created = new Shrines(presence, inventories, itemTemplates, scheduler, lives, clock,
                randoms.forUser(Shrines.class));
        created.completeObjectivesWith(quests::completeObjective);
        fights.onBackOnMap(created::backFromFight);
        mapDescriptions.onMapDescribed((characterId, mapId) -> {
            created.refresh(characterId);
            equipment.takeOffUnmet(characterId);
        });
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
