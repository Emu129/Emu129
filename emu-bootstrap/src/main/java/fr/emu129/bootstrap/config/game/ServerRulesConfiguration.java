package fr.emu129.bootstrap.config.game;

import java.time.MonthDay;
import java.util.Map;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.service.game.Archmonsters;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.EventSeason;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.character.CharacterRules;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LevelGains;
import fr.emu129.domain.fight.FightRates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.ZaapFares;

/** Seul endroit où les règles du serveur de jeu sortent de la configuration. */
@Configuration(proxyBeanMethods = false)
class ServerRulesConfiguration {

    @Bean
    ServerRules serverRules(EmuProperties properties) {
        EmuProperties.Characters characters = properties.characters();
        EmuProperties.Fights fights = properties.fights();
        EmuProperties.Jobs jobs = properties.jobs();
        return new ServerRules(
                new CharacterRules(samePlace(characters.startMapId(), characters.startCellId()),
                        new Level(characters.startLevel()),
                        new Kamas(characters.startKamas()),
                        characters.maxPerAccount(),
                        new LevelGains(LevelGains.CLASSIC.characteristicPoints(), characters.spellPointsPerLevel())),
                samePlace(characters.incarnamMapId(), characters.incarnamCellId()),
                new FightRates(fights.experienceRate(), fights.kamasRate(), fights.dropRate()),
                properties.drops().allItems(),
                new ServerRules.JobRates(jobs.experienceRate(), jobs.forgemagicRate(), jobs.crushingRate(),
                        jobs.protectorChance()),
                properties.guilds().minMembers(),
                new Archmonsters.Settings(properties.archmonsters().chance(), properties.archmonsters().respawnDelay()),
                new ZaapFares(properties.zaaps().kamasPerMap()),
                properties.zaaps().knownFromStart(),
                new ServerRules.AnywherePerks(properties.vip().bankAnywhere(), properties.vip().zaapAnywhere()),
                properties.dutyFree().enabled(),
                schedules(properties.events()));
    }

    /** Le même endroit pour toutes les classes ; vide sans carte : chacune va à sa statue. */
    private static Optional<MapPosition> samePlace(int mapId, int cellId) {
        return mapId == 0 ? Optional.empty() : Optional.of(new MapPosition(mapId, cellId));
    }

    private static Map<WorldEvent, EventSchedule> schedules(EmuProperties.Events events) {
        EmuProperties.Halloween halloween = events.halloween();
        EmuProperties.Christmas christmas = events.christmas();
        EmuProperties.Grozilla grozilla = events.grozilla();
        EmuProperties.Valentine valentine = events.valentine();
        return Map.of(WorldEvent.HALLOWEEN, schedule(halloween.mode(), halloween.from(), halloween.to()),
                WorldEvent.CHRISTMAS, schedule(christmas.mode(), christmas.from(), christmas.to()),
                WorldEvent.GROZILLA, schedule(grozilla.mode(), grozilla.from(), grozilla.to()),
                WorldEvent.VALENTINE, schedule(valentine.mode(), valentine.from(), valentine.to()));
    }

    private static EventSchedule schedule(EventSchedule.Mode mode, String from, String to) {
        return new EventSchedule(mode, new EventSeason(day(from), day(to)));
    }

    private static MonthDay day(String monthDay) {
        return MonthDay.parse("--" + monthDay);
    }
}
