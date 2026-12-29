package fr.emu129.bootstrap.config.game;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase;
import fr.emu129.application.port.out.EventGuideSource;
import fr.emu129.application.port.out.EventRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.event.EggHunts;
import fr.emu129.application.service.event.EventCalendarService;
import fr.emu129.application.service.event.EventMonsters;
import fr.emu129.application.service.event.EventNpcs;
import fr.emu129.application.service.event.EventWanderers;
import fr.emu129.application.service.event.GiftMissions;
import fr.emu129.application.service.event.LuckyMasks;
import fr.emu129.application.service.event.MonsterCurses;
import fr.emu129.application.service.event.WorldEvents;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.npc.TalkToNpcService;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.bootstrap.config.RandomSource;

/** Les événements de l'année et ce qu'ils changent. */
@Configuration(proxyBeanMethods = false)
class EventConfiguration {

    private final RandomSource randoms;

    EventConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    WorldEvents worldEvents(ServerRules rules, Clock clock, FightScheduler scheduler) {
        WorldEvents events = new WorldEvents(rules.events(), clock, scheduler);
        events.watch();
        return events;
    }

    @Bean
    EventCalendarService eventCalendarService(WorldEvents events, EventGuideSource source,
                                              BrowseEncyclopediaUseCase encyclopedia) {
        return new EventCalendarService(events, source, encyclopedia);
    }

    @Bean
    EventMonsters eventMonsters(WorldEvents events, EventRepository repository, MapPopulations populations,
                                MapRepository maps, PresenceRegistry presence) {
        EventMonsters created = new EventMonsters(events, repository, populations, maps, presence);
        populations.replaceMonstersWith(created::monsterOn);
        events.onChange(created::changed);
        return created;
    }

    @Bean
    EventNpcs eventNpcs(WorldEvents events, EventRepository repository, MapPopulations populations, MapRepository maps,
                        PresenceRegistry presence) {
        EventNpcs created = new EventNpcs(events, repository, populations, maps, presence);
        populations.welcomeNpcsWith(created::on);
        events.onChange(created::changed);
        return created;
    }

    @Bean
    GiftMissions giftMissions(WorldEvents events, EventRepository repository, Quests quests, Inventories inventories,
                              Gifts gifts, ItemTemplateRepository templates, PresenceRegistry presence, Clock clock,
                              FightService fights, TalkToNpcService dialogs) {
        GiftMissions created = new GiftMissions(events, repository, quests, inventories, gifts, templates, presence,
                clock, randoms.forUser(GiftMissions.class));
        fights.onMonstersDefeated(created::defeated);
        dialogs.assignGiftMissionsWith(created);
        return created;
    }

    /** Placés après les autres habitants de l'événement, qui renouvellent les cartes où ils vont se tenir. */
    @Bean
    EventWanderers eventWanderers(WorldEvents events, EventRepository repository, EventMonsters residents,
                                  EventNpcs visitors, MapPopulations populations, MapRepository maps,
                                  PresenceRegistry presence,
                                  FightScheduler scheduler, FightService fights) {
        EventWanderers created = new EventWanderers(events, repository, populations, maps, presence, scheduler,
                randoms.forUser(EventWanderers.class));
        fights.onMonstersDefeated(created::defeated);
        events.onChange(created::changed);
        created.release();
        return created;
    }

    @Bean
    EggHunts eggHunts(WorldEvents events, EventRepository repository, EventMonsters residents, EventNpcs visitors,
                      MapPopulations populations, MapRepository maps, PresenceRegistry presence,
                      FightScheduler scheduler, FightService fights) {
        EggHunts created = new EggHunts(events, repository, populations, maps, presence, scheduler,
                randoms.forUser(EggHunts.class));
        fights.onMonstersDefeated(created::defeated);
        events.onChange(created::changed);
        created.release();
        return created;
    }

    @Bean
    MonsterCurses monsterCurses(EventRepository repository, MonsterRepository monsters, Inventories inventories,
                                ItemTemplateRepository templates, PresenceRegistry presence, FightService fights) {
        MonsterCurses curses = new MonsterCurses(repository, monsters, inventories, templates, presence);
        fights.onMonstersDefeated(curses::defeated);
        fights.onDuelWon(curses::duelWon);
        fights.onBackOnMap(curses::backFromFight);
        fights.shieldMonstersWith(curses::mayAttack);
        fights.onShielded(curses::ignored);
        return curses;
    }

    @Bean
    LuckyMasks luckyMasks(WorldEvents events, EventRepository repository, Inventories inventories, Gifts gifts,
                          PresenceRegistry presence, FightService fights) {
        LuckyMasks masks = new LuckyMasks(events, repository, inventories, gifts, presence,
                randoms.forUser(LuckyMasks.class));
        fights.onMonstersDefeated(masks::defeated);
        fights.onFightFought(masks::fightFought);
        return masks;
    }
}
