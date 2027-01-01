package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.in.game.SpeakUseCase;
import fr.emu129.application.port.in.guild.GuildUseCase;
import fr.emu129.application.port.in.npc.TalkToNpcUseCase;
import fr.emu129.application.port.in.social.PartyUseCase;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.out.AuctionHouseRepository;
import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.BotAnomalyRepository;
import fr.emu129.application.port.out.BotLog;
import fr.emu129.application.port.out.BotRepository;
import fr.emu129.application.port.out.BotSettingsRepository;
import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.BugTracker;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.DungeonRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.application.service.bot.BotAnomalies;
import fr.emu129.application.service.bot.BotArtisan;
import fr.emu129.application.service.bot.BotAwareMerchantRepository;
import fr.emu129.application.service.bot.BotBusiness;
import fr.emu129.application.service.bot.BotChatter;
import fr.emu129.application.service.bot.BotCombats;
import fr.emu129.application.service.bot.BotEngine;
import fr.emu129.application.service.bot.BotFactory;
import fr.emu129.application.service.bot.BotInspector;
import fr.emu129.application.service.bot.BotLabour;
import fr.emu129.application.service.bot.BotRelations;
import fr.emu129.application.service.bot.BotReporter;
import fr.emu129.application.service.bot.BotRoster;
import fr.emu129.application.service.bot.BotSettingsStore;
import fr.emu129.application.service.bot.BotStalls;
import fr.emu129.application.service.bot.BotStudies;
import fr.emu129.application.service.bot.BotSupplies;
import fr.emu129.application.service.bot.BotTrader;
import fr.emu129.application.service.bot.BotWatchman;
import fr.emu129.application.service.bot.BotWorld;
import fr.emu129.application.service.bot.ManageBotsService;
import fr.emu129.application.service.bot.StandingBots;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.exchange.AuctionService;
import fr.emu129.application.service.exchange.MerchantService;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.ExtensionWorld;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.RandomSource;
import fr.emu129.bootstrap.world.CuriousBots;
import fr.emu129.bootstrap.world.FightingBots;
import fr.emu129.bootstrap.world.JiraBugTracker;
import fr.emu129.domain.bot.BotStallMode;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatMessageSending;
import fr.emu129.infrastructure.bot.Slf4jBotLog;
import fr.emu129.infrastructure.persistence.JdbcBotAnomalyRepository;
import fr.emu129.infrastructure.persistence.JdbcBotRepository;
import fr.emu129.infrastructure.persistence.JdbcBotSettingsRepository;
import fr.emu129.plugin.api.EventSubscriptions;

/** Les bots, que l'administrateur règle depuis le site. */
@Configuration(proxyBeanMethods = false)
class BotConfiguration {

    /** Les heures creuses se règlent à l'heure des joueurs, comme les événements du calendrier. */
    private static final ZoneId ZONE = ZoneId.of("Europe/Paris");

    /** Un joueur garde toute l'expérience d'un combat. */
    private static final int EVERYTHING = 100;

    /** Un message qu'un plugin retient n'a été entendu par personne. */
    private static final int AFTER_PLUGINS = Integer.MAX_VALUE;

    @Bean
    BotRoster botRoster(BotRepository bots) {
        return new BotRoster(bots);
    }

    @Bean
    JdbcBotSettingsRepository botSettingsRepository(JdbcClient jdbc) {
        return new JdbcBotSettingsRepository(jdbc);
    }

    @Bean
    JdbcBotRepository botRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        return new JdbcBotRepository(jdbc, templates);
    }

    @Bean
    Slf4jBotLog botLog() {
        return new Slf4jBotLog();
    }

    @Bean
    BotSettingsStore botSettingsStore(BotSettingsRepository repository) {
        return new BotSettingsStore(repository);
    }

    @Bean
    BotFactory botFactory(BotRoster roster, CharacterRepository characters, BreedRepository breeds,
                          ExperienceRepository experience, ItemTemplateRepository templates, RandomSource randoms) {
        return new BotFactory(roster, characters, breeds, experience, templates, randoms.forUser(BotFactory.class));
    }

    /** Ils répondent comme un joueur : par le même chemin, avec les mêmes messages. */
    @Bean
    BotRelations botRelations(ExchangeUseCase exchanges, PartyUseCase parties, GuildUseCase guilds, FightUseCase fights) {
        return new BotRelations() {
            @Override
            public void refuseInvitations(CharacterId bot) {
                exchanges.leave(bot);
                parties.refuse(bot);
                guilds.refuseInvitation(bot);
            }

            @Override
            public void refuseChallenge(CharacterId bot, CharacterId challenger) {
                fights.answerChallenge(bot, challenger, false);
            }

            @Override
            public void joinParty(CharacterId bot) {
                parties.accept(bot);
            }

            @Override
            public void leaveParty(CharacterId bot) {
                parties.leave(bot);
            }

            @Override
            public boolean areTogether(CharacterId bot, CharacterId player) {
                return parties.partyOf(bot).contains(player);
            }
        };
    }

    @Bean
    BotCombats botCombats(FightService fights, PresenceRegistry presence, Inventories inventories, Lives lives,
                          MonsterRepository monsters) {
        return new FightingBots(fights, presence, inventories, lives, monsters);
    }

    @Bean
    BotArtisan botArtisan(Jobs jobs, Workshops workshops, UseInteractiveObjectUseCase scenery,
                          InteractiveObjectRepository objects, MapRepository maps, PresenceRegistry presence,
                          Inventories inventories, ItemTemplateRepository templates, RandomSource randoms) {
        return new BotArtisan(jobs, workshops, scenery, objects, maps, presence, inventories, templates,
                randoms.forUser(BotArtisan.class));
    }

    @Bean
    BotStudies botStudies(ItemTemplateRepository templates, ExtensionWorld season, Inventories inventories,
                          Spellbooks spellbooks, PresenceRegistry presence, RandomSource randoms) {
        return new BotStudies(templates, season, inventories, spellbooks, presence, randoms.forUser(BotStudies.class));
    }

    @Bean
    BotTrader botTrader(AuctionService auctions, AuctionHouseRepository houses, AuctionRepository listings,
                        Inventories inventories, PresenceRegistry presence, BotSupplies supplies,
                        BotStudies studies, Clock clock, RandomSource randoms) {
        return new BotTrader(auctions, houses, listings, inventories, presence, supplies, studies,
                clock.withZone(ZONE), randoms.forUser(BotTrader.class));
    }

    @Bean
    BotWorld botWorld(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                      ZaapRepository zaaps, DungeonRepository dungeons, MapPopulations populations,
                      CharacterRepository characters, ExtensionWorld season) {
        return new BotWorld(presence, maps, teleporters, zaaps, dungeons, populations, characters, season::botTower);
    }

    @Bean
    StandingBots standingBots(MerchantService merchants, BotAwareMerchantRepository stands, Inventories inventories,
                              BotTrader trader, BotSettingsStore settings) {
        merchants.showcaseWith(owner -> owner.isBot() && settings.current().habits().stalls() != BotStallMode.SELLING);
        return new StandingBots(merchants, stands, inventories, trader::pricesOf);
    }

    @Bean
    BotChatter botChatter(SpeakUseCase speaking, PresenceRegistry presence, BotBusiness business, RandomSource randoms) {
        return new BotChatter(speaking, presence, business, randoms.forUser(BotChatter.class));
    }

    @Bean
    BotEngine botEngine(BotSettingsStore settings, BotWorld world, BotRoster roster, BotFactory factory,
                        BotRelations relations, BotCombats combats, BotLabour labour, BotBusiness business,
                        BotStalls stalls, BotChatter chatter, BotWatchman watchman, BotLog log,
                        EventSubscriptions events, Clock clock, RandomSource randoms) {
        BotEngine engine = new BotEngine(settings, world, roster, factory, relations, combats, labour, business, stalls, chatter,
                watchman, log, clock.withZone(ZONE), randoms.forUser(BotEngine.class));
        events.subscribe(ChatMessageSending.class, AFTER_PLUGINS, message -> {
            if (!message.isVetoed() && message.channel() != ChatChannel.PRIVATE) {
                engine.hear(message.speaker().id(), message.text().value());
            }
        });
        return engine;
    }

    @Bean
    JdbcBotAnomalyRepository botAnomalyRepository(JdbcClient jdbc) {
        return new JdbcBotAnomalyRepository(jdbc);
    }

    @Bean
    BotAnomalies botAnomalies(BotAnomalyRepository repository) {
        return new BotAnomalies(repository);
    }

    @Bean
    CuriousBots botInspector(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                             ZaapRepository zaaps, TalkToNpcUseCase dialogs, UseZaapUseCase travels) {
        return new CuriousBots(presence, maps, populations, zaaps, dialogs, travels);
    }

    @Bean
    BotWatchman botWatchman(PresenceRegistry presence, BotInspector inspector, BotAnomalies anomalies, FightService fights,
                            CombatDataRepository combatData, BotSettingsStore settings, Clock clock) {
        BotWatchman watchman = new BotWatchman(presence, inspector, anomalies, combatData, clock);
        fights.paceExperienceWith(id -> id.isBot() ? settings.current().growth().experiencePercent() : EVERYTHING);
        fights.watchFailuresWith((players, step, failure) -> players.stream().filter(CharacterId::isBot).findFirst()
                .ifPresent(bot -> watchman.failed(bot, step, failure)));
        return watchman;
    }

    @Bean
    JiraBugTracker bugTracker(EmuProperties properties) {
        EmuProperties.Jira jira = properties.bots().jira();
        return new JiraBugTracker(new JiraBugTracker.Access(jira.url(), jira.email(), jira.token(), jira.project()));
    }

    @Bean
    BotReporter botReporter(BotSettingsStore settings, BotAnomalies anomalies, BotWatchman watchman, BugTracker tracker,
                            BotLog log, EmuProperties properties, Clock clock) {
        return new BotReporter(settings, anomalies, watchman, tracker, log, properties.server().name(),
                clock.withZone(ZONE));
    }

    @Bean
    ManageBotsService manageBotsService(BotSettingsStore settings, BotEngine engine) {
        return new ManageBotsService(settings, engine);
    }
}
