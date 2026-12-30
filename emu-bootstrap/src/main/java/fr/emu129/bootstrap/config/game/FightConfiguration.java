package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.SpellBars;
import fr.emu129.application.service.fight.Defeats;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.fight.FightSpectators;
import fr.emu129.application.service.fight.SoulArena;
import fr.emu129.application.service.game.ExtensionMonsters;
import fr.emu129.application.service.game.ExtensionRules;
import fr.emu129.application.service.game.ExtensionSpells;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MoveService;
import fr.emu129.application.service.inventory.Incarnations;
import fr.emu129.application.service.item.Boosts;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.item.WeaponWear;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.application.service.social.PartyService;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.bootstrap.config.RandomSource;

/** Les combats et leurs suites. */
@Configuration(proxyBeanMethods = false)
class FightConfiguration {

    private final RandomSource randoms;

    FightConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    FightService fightService(ServerRules rules, PresenceRegistry presence, MapRepository maps,
                              MapPopulations populations,
                              CombatDataRepository combat, MonsterRepository monsters, Inventories inventories,
                              Incarnations incarnations, Lives lives, Progressions progressions, Gifts gifts,
                              Defeats defeats, Allegiances allegiances, FightScheduler scheduler,
                              Dungeons dungeons, MountService mounts, SoulArena souls, MoveService moves,
                              PartyService parties, Clock clock, ExtensionSpells extensionSpells,
                              ExtensionRules extensionRules, ExtensionMonsters extensionMonsters,
                              SpellBars spellBars) {
        FightService service = new FightService(presence, maps, populations, combat, monsters, inventories,
                incarnations.fightingSpellbooks(extensionSpells::fighting), lives,
                progressions, gifts, defeats, allegiances, scheduler, Optional.of(dungeons), clock,
                randoms.forUser(FightService.class), mounts::shareFightExperience, rules.fights());
        service.captureMountsWith(mounts::capture);
        service.scriptMonstersWith(extensionMonsters::scriptOf);
        service.arrangeWith(extensionMonsters::fightOf);
        service.embodyWith(incarnations::bodyOf);
        service.absorbExperienceWith(incarnations::absorb);
        service.captureSoulsWith(souls);
        service.onRoleLeft(spellBars::restore);
        moves.limitWith((player, layout, path) -> service.sentries().stopNearSentries(player, layout,
                service.aggressions().stopNearMonsters(player, layout, path)));
        moves.onStep(new Disguises(presence)::step);
        service.limitTeamsWith(extensionRules::monsterFightTeam);
        service.recognizePartiesWith((leader, newcomer) -> parties.partyOf(leader).contains(newcomer));
        return service;
    }

    @Bean
    FightSpectators fightSpectators(FightService fights) {
        return fights.spectators();
    }

    @Bean
    Defeats defeats(Energies energies, SavePoints savePoints, CharacterRepository characters,
                    PresenceRegistry presence, Dungeons dungeons) {
        return new Defeats(energies, savePoints, characters, presence, Optional.of(dungeons));
    }

    @Bean
    SoulArena soulArena(PresenceRegistry presence, Inventories inventories, ItemTemplateRepository itemTemplates,
                        MonsterRepository monsters, MapRepository maps, MapPopulations populations) {
        return new SoulArena(presence, inventories, itemTemplates, monsters, maps, populations);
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
}
