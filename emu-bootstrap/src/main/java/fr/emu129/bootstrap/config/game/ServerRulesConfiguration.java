package fr.emu129.bootstrap.config.game;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.service.game.Archmonsters;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.domain.character.CharacterRules;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.StartingConditions;
import fr.emu129.domain.fight.FightRates;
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
                new CharacterRules(new StartingConditions(
                        new MapPosition(characters.startMapId(), characters.startCellId()),
                        new Level(characters.startLevel()),
                        new Kamas(characters.startKamas())),
                        characters.maxPerAccount()),
                new MapPosition(characters.incarnamMapId(), characters.incarnamCellId()),
                new FightRates(fights.experienceRate(), fights.kamasRate(), fights.dropRate()),
                properties.drops().allItems(),
                new ServerRules.JobRates(jobs.experienceRate(), jobs.forgemagicRate(), jobs.protectorChance()),
                properties.guilds().minMembers(),
                new Archmonsters.Settings(properties.archmonsters().chance(), properties.archmonsters().respawnDelay()),
                new ZaapFares(properties.zaaps().kamasPerMap()),
                properties.zaaps().knownFromStart());
    }
}
