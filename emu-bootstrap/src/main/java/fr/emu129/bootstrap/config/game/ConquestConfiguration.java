package fr.emu129.bootstrap.config.game;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.HuntRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.PrismRepository;
import fr.emu129.application.port.out.PrisonRepository;
import fr.emu129.application.port.out.PrisonerRepository;
import fr.emu129.application.port.out.TerritoryRepository;
import fr.emu129.application.port.out.VillageOwnerRepository;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.conquest.ConquestService;
import fr.emu129.application.service.conquest.Dominion;
import fr.emu129.application.service.conquest.FortuneTelling;
import fr.emu129.application.service.conquest.VillageGates;
import fr.emu129.application.service.conquest.VillageGuards;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.MoveService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.hunt.HuntService;
import fr.emu129.application.service.inventory.Consumables;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.npc.TalkToNpcService;
import fr.emu129.application.service.prison.Prisons;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.world.UseInteractiveObjectService;
import fr.emu129.bootstrap.config.RandomSource;

/** Les alignements : conquête de territoire, traques et prisons. */
@Configuration(proxyBeanMethods = false)
class ConquestConfiguration {

    private final RandomSource randoms;

    ConquestConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    Allegiances allegiances(CharacterRepository characters, PresenceRegistry presence, Progressions progressions,
                            Clock clock) {
        return new Allegiances(characters, presence, progressions, clock);
    }

    @Bean
    Dominion dominion(PrismRepository prisms, VillageOwnerRepository villages, TerritoryRepository territories,
                      Clock clock) {
        return new Dominion(prisms, villages, territories, clock);
    }

    /** Les traques : contrats, parchemins de recherche, et ce que rapporte l'agression qui les règle. */
    @Bean
    HuntService huntService(PresenceRegistry presence, MapRepository maps, Allegiances allegiances, HuntRepository hunts,
                            ItemTemplateRepository templates, Inventories inventories, Gifts gifts,
                            Progressions progressions, FightScheduler scheduler, FightService fights,
                            Consumables consumables, TalkToNpcService dialogs, Clock clock) {
        HuntService created = new HuntService(presence, maps, allegiances, hunts, templates, inventories, gifts,
                progressions, scheduler, clock, randoms.forUser(HuntService.class));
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
                                    UseInteractiveObjectService interactiveObjects, TalkToNpcService dialogs,
                                    Clock clock) {
        VillageGates gates = new VillageGates(dominion, clock);
        ConquestService created = new ConquestService(presence, maps, dominion,
                gates, allegiances, fights.prismSieges(), inventories,
                teleport, scheduler, clock, exchanges::isExchanging);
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
                    TalkToNpcService dialogs, Clock clock) {
        Prisons created = new Prisons(repository, prisoners, presence, characters, maps, allegiances, dominion,
                energies, savePoints, gifts, clock);
        fights.holdLosersWith(created);
        moves.guardPassagesWith(created);
        dialogs.guardPrisonsWith(created);
        return created;
    }
}
