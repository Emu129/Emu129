package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.util.List;

import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.in.account.ogrine.AdministerOgrinesUseCase;
import fr.emu129.application.port.in.bot.ManageBotsUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.service.achievement.Achievements;
import fr.emu129.application.service.admin.AchievementCommands;
import fr.emu129.application.service.admin.AdminConsoleService;
import fr.emu129.application.service.admin.AllegianceCommands;
import fr.emu129.application.service.admin.BotCommands;
import fr.emu129.application.service.admin.CharacterCommands;
import fr.emu129.application.service.admin.CombatCommands;
import fr.emu129.application.service.admin.ConquestCommands;
import fr.emu129.application.service.admin.ConsoleCommandRegistry;
import fr.emu129.application.service.admin.DungeonCommands;
import fr.emu129.application.service.admin.EventCommands;
import fr.emu129.application.service.admin.FightCommands;
import fr.emu129.application.service.admin.ForgeCommands;
import fr.emu129.application.service.admin.GiftCommands;
import fr.emu129.application.service.admin.GuildCommands;
import fr.emu129.application.service.admin.HuntCommands;
import fr.emu129.application.service.admin.IdentityCommands;
import fr.emu129.application.service.admin.JobCommands;
import fr.emu129.application.service.admin.LevelCommands;
import fr.emu129.application.service.admin.MapCommands;
import fr.emu129.application.service.admin.MerchantCommands;
import fr.emu129.application.service.admin.ModerationCommands;
import fr.emu129.application.service.admin.MountCommands;
import fr.emu129.application.service.admin.OgrineCommands;
import fr.emu129.application.service.admin.PlayerCommands;
import fr.emu129.application.service.admin.QuestCommands;
import fr.emu129.application.service.admin.SeasonResets;
import fr.emu129.application.service.admin.ServerCommands;
import fr.emu129.application.service.admin.SoulStoneCommands;
import fr.emu129.application.service.admin.TravelCommands;
import fr.emu129.application.service.admin.WorldEditCommands;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.conquest.ConquestService;
import fr.emu129.application.service.event.EggHunts;
import fr.emu129.application.service.event.EventWanderers;
import fr.emu129.application.service.event.WorldEvents;
import fr.emu129.application.service.exchange.MerchantService;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.fight.SoulArena;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildAdministration;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.hunt.HuntService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.maintenance.RestartCountdown;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.LoginDatabase;
import fr.emu129.bootstrap.config.RandomSource;
import fr.emu129.bootstrap.config.SaveSettings;
import fr.emu129.infrastructure.persistence.JdbcSeasonResetStore;
import fr.emu129.network.account.ConnectionRegistry;

/** La console des maîtres du jeu. */
@Configuration(proxyBeanMethods = false)
class AdminConsoleConfiguration {

    private final RandomSource randoms;

    AdminConsoleConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    TravelCommands travelCommands(TeleportService teleport, MapRepository maps) {
        return new TravelCommands(teleport, maps);
    }

    @Bean
    AdminConsoleService adminConsoleService(PresenceRegistry presence, TravelCommands travel,
                                            ConsoleCommandRegistry commands) {
        return new AdminConsoleService(presence, travel, commands);
    }

    @Bean
    ModerationCommands moderationCommands(PresenceRegistry presence, CharacterRepository characters,
                                          AccountRepository accounts, ConnectionRegistry gameConnections,
                                          TeleportService teleport, SavePoints savePoints) {
        return new ModerationCommands(presence, characters, accounts, gameConnections::disconnect, teleport,
                savePoints);
    }

    @Bean
    RestartCountdown restartCountdown(PresenceRegistry presence, FightScheduler scheduler,
                                      ConfigurableApplicationContext application) {
        // Sur son propre fil : l'arrêt attend la fin des minuteurs, d'où vient cet appel.
        return new RestartCountdown(presence, scheduler, () -> Thread.ofPlatform().name("restart")
                .start(() -> System.exit(SpringApplication.exit(application))));
    }

    @Bean
    SeasonResets seasonResets(EmuProperties properties, LoginDatabase login, SaveSettings save) {
        return new SeasonResets(properties.login().serverId(), properties.server().name(), save.hasOwnSchema(),
                new JdbcSeasonResetStore(login.jdbc()));
    }

    /** L'ordre des groupes est celui de HELP. */
    @Bean
    ConsoleCommandRegistry consoleCommandRegistry(TravelCommands travel, PresenceRegistry presence,
                                                  MapRepository maps, TeleportService teleport, Gifts gifts,
                                                  MapPopulations populations, NpcRepository npcs,
                                                  MonsterRepository monsters, Progressions progressions,
                                                  CombatDataRepository combat, Inventories inventories, Lives lives,
                                                  Energies energies, FightService fights, Dungeons dungeons,
                                                  Spellbooks spellbooks, TeleporterRepository teleporters,
                                                  Titles titles, MountService mounts, Jobs jobs, Quests quests,
                                                  GuildService guilds, GuildAdministration guildAdministration,
                                                  Allegiances allegiances, Achievements achievements,
                                                  MerchantService merchants, MerchantRepository stands,
                                                  SoulArena souls, ConquestService conquest, HuntService hunts,
                                                  KnownEmotes emotes, WorldEvents events,
                                                  EventWanderers wanderers, EggHunts eggs, Clock clock,
                                                  ModerationCommands moderation, RestartCountdown restart,
                                                  SeasonResets seasons, ManageBotsUseCase bots,
                                                  AdministerOgrinesUseCase ogrines) {
        MapCommands mapCommands = new MapCommands(presence, maps, populations, npcs, monsters,
                randoms.forUser(MapCommands.class));
        return new ConsoleCommandRegistry(List.of(
                travel,
                new GiftCommands(gifts, progressions),
                new OgrineCommands(ogrines, progressions),
                new LevelCommands(progressions),
                new CombatCommands(combat, monsters, progressions, inventories, lives, energies),
                mapCommands,
                new FightCommands(fights::winFight),
                new DungeonCommands(dungeons, teleport, maps),
                new PlayerCommands(presence, teleport),
                moderation,
                new ServerCommands(restart, seasons),
                new CharacterCommands(progressions, spellbooks, combat, presence),
                new WorldEditCommands(maps, teleporters),
                new IdentityCommands(titles, progressions, emotes),
                new MountCommands(mounts, progressions, clock),
                new JobCommands(jobs, progressions),
                new QuestCommands(quests, progressions),
                new ForgeCommands(inventories, progressions),
                new AllegianceCommands(allegiances, progressions),
                new GuildCommands(guilds, guildAdministration, progressions),
                new AchievementCommands(achievements, progressions),
                new ConquestCommands(conquest),
                new HuntCommands(hunts, progressions),
                new EventCommands(events, wanderers, eggs),
                new SoulStoneCommands(mapCommands, souls),
                new MerchantCommands(merchants, stands, progressions),
                new BotCommands(bots)));
    }
}
