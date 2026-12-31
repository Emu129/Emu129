package fr.emu129.bootstrap.config.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.MonthDay;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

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

class ServerRulesConfigurationTest {

    @EnableConfigurationProperties(EmuProperties.class)
    static class Settings {
    }

    private final ApplicationContextRunner server = new ApplicationContextRunner()
            .withUserConfiguration(Settings.class, ServerRulesConfiguration.class);

    @Test
    void aServerWithoutSettingsPlaysLikeTheOriginal() {
        server.run(context -> assertThat(context.getBean(ServerRules.class)).isEqualTo(new ServerRules(
                new CharacterRules(Optional.empty(), new Level(1), new Kamas(0), 5, LevelGains.CLASSIC),
                Optional.empty(), FightRates.CLASSIC, false, new ServerRules.JobRates(1, 1, 1, 1), 10,
                new Archmonsters.Settings(2, Duration.ofHours(2)), new ZaapFares(10), false,
                new ServerRules.AnywherePerks(true, true), true,
                events(EventSchedule.Mode.AUTO, new EventSeason(MonthDay.of(10, 20), MonthDay.of(11, 3)),
                        EventSchedule.Mode.AUTO, new EventSeason(MonthDay.of(12, 1), MonthDay.of(1, 6)),
                        EventSchedule.Mode.AUTO, new EventSeason(MonthDay.of(8, 1), MonthDay.of(8, 31))))));
    }

    @Test
    void everyRuleOfAServerCanBeChanged() {
        server.withPropertyValues("emu.characters.max-per-account=2", "emu.characters.start-map-id=7411",
                "emu.characters.start-cell-id=311", "emu.characters.start-level=50", "emu.characters.start-kamas=99",
                "emu.characters.spell-points-per-level=0",
                "emu.characters.incarnam-map-id=8", "emu.characters.incarnam-cell-id=9",
                "emu.fights.experience-rate=3", "emu.fights.kamas-rate=4", "emu.fights.drop-rate=5",
                "emu.drops.all-items=true", "emu.jobs.experience-rate=6", "emu.jobs.forgemagic-rate=7",
                "emu.jobs.crushing-rate=3",
                "emu.jobs.protector-chance=8", "emu.guilds.min-members=1", "emu.archmonsters.chance=9",
                "emu.archmonsters.respawn-delay=1h", "emu.zaaps.kamas-per-map=0", "emu.zaaps.known-from-start=true",
                "emu.vip.bank-anywhere=false", "emu.vip.zaap-anywhere=false", "emu.duty-free.enabled=false",
                "emu.events.halloween.mode=on", "emu.events.halloween.from=10-01", "emu.events.halloween.to=01-05",
                "emu.events.christmas.mode=off", "emu.events.christmas.from=12-05", "emu.events.christmas.to=12-31",
                "emu.events.grozilla.mode=on", "emu.events.grozilla.from=07-01", "emu.events.grozilla.to=07-15")
                .run(context -> assertThat(context.getBean(ServerRules.class)).isEqualTo(new ServerRules(
                        new CharacterRules(Optional.of(new MapPosition(7411, 311)), new Level(50),
                                new Kamas(99), 2, new LevelGains(5, 0)),
                        Optional.of(new MapPosition(8, 9)), new FightRates(3, 4, 5), true,
                        new ServerRules.JobRates(6, 7, 3, 8), 1,
                        new Archmonsters.Settings(9, Duration.ofHours(1)), ZaapFares.FREE, true,
                        new ServerRules.AnywherePerks(false, false), false,
                        events(EventSchedule.Mode.ON, new EventSeason(MonthDay.of(10, 1), MonthDay.of(1, 5)),
                                EventSchedule.Mode.OFF, new EventSeason(MonthDay.of(12, 5), MonthDay.of(12, 31)),
                                EventSchedule.Mode.ON, new EventSeason(MonthDay.of(7, 1), MonthDay.of(7, 15))))));
    }

    @Test
    void aDateThatIsNotOneIsRefused() {
        server.withPropertyValues("emu.events.halloween.from=31-10")
                .run(context -> assertThat(context).hasFailed());
    }

    private static Map<WorldEvent, EventSchedule> events(EventSchedule.Mode halloween, EventSeason autumn,
                                                          EventSchedule.Mode christmas, EventSeason winter,
                                                          EventSchedule.Mode grozilla, EventSeason summer) {
        return Map.of(WorldEvent.HALLOWEEN, new EventSchedule(halloween, autumn),
                WorldEvent.CHRISTMAS, new EventSchedule(christmas, winter),
                WorldEvent.GROZILLA, new EventSchedule(grozilla, summer), WorldEvent.VALENTINE, new EventSchedule(
                        EventSchedule.Mode.AUTO, new EventSeason(MonthDay.of(2, 14), MonthDay.of(2, 21))));
    }
}
