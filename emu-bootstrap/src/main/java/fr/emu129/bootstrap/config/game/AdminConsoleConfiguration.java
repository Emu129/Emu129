package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.CombatDataRepository;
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
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Energies;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.conquest.ConquestService;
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
import fr.emu129.application.service.mount.MountService;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.bootstrap.config.RandomSource;

/** La console des maîtres du jeu. */
@Configuration(proxyBeanMethods = false)
class AdminConsoleConfiguration {

    private final RandomSource randoms;

    AdminConsoleConfiguration(RandomSource randoms) {
        this.randoms = randoms;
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
                                            KnownEmotes emotes, Clock clock) {
        AdminConsoleService console = new AdminConsoleService(presence, maps, teleport, gifts,
                new MapCommands(presence, maps, populations, npcs, monsters, randoms.forUser(MapCommands.class)), progressions,
                new CombatCommands(combat, monsters, progressions, inventories, lives, energies), Optional.of(fights),
                Optional.of(dungeons), Optional.of(new PlayerCommands(presence, teleport)),
                Optional.of(new CharacterCommands(progressions, spellbooks, combat, presence)),
                Optional.of(new WorldEditCommands(maps, teleporters)),
                Optional.of(new IdentityCommands(titles, progressions, emotes)),
                Optional.of(new MountCommands(mounts, progressions, clock)),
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
}
