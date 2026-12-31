package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AuctionHouseRepository;
import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.application.port.out.MountBagRepository;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.exchange.AuctionService;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.MerchantService;
import fr.emu129.application.service.exchange.MountBagService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.exchange.OgrineSales;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.inventory.Consumables;
import fr.emu129.application.service.inventory.PartyRallies;
import fr.emu129.application.service.inventory.Wearers;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.application.service.npc.DialogConditions;
import fr.emu129.application.service.social.PartyService;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.bootstrap.config.RandomSource;

/** Les échanges : entre joueurs, banque, hôtels de vente et marchands. */
@Configuration(proxyBeanMethods = false)
class ExchangeConfiguration {

    private final RandomSource randoms;

    ExchangeConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    ExchangeService exchangeService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                                    ItemTemplateRepository itemTemplates, Inventories inventories,
                                    BankRepository banks, Workshops workshops, UnitOfWork unitOfWork,
                                    FightScheduler scheduler, Clock clock, Wearers wearers, Allegiances allegiances,
                                    Spellbooks spellbooks, OgrineSales ogrineSales) {
        ExchangeService created = new ExchangeService(presence, maps, populations, itemTemplates, inventories, banks,
                randoms.forUser(ExchangeService.class), Optional.of(workshops), unitOfWork, scheduler);
        created.keepTimeWith(clock);
        created.checkConditionsWith(new DialogConditions(inventories, wearers, allegiances, spellbooks)::areMetBy);
        created.sellForOgrinesWith(ogrineSales);
        return created;
    }

    /** Les objets qui appellent le groupe : ils ont besoin de savoir qui est occupé à un échange. */
    @Bean
    PartyRallies partyRallies(PresenceRegistry presence, MapRepository maps, TeleportService teleport, PartyService parties,
                              ExchangeService exchanges, Dungeons dungeons, Consumables consumables, Clock clock) {
        PartyRallies rallies = new PartyRallies(presence, maps, teleport, parties::partyOf, exchanges::isExchanging,
                dungeons::contains, clock);
        consumables.rallyPartiesWith(rallies);
        return rallies;
    }

    @Bean
    AuctionService auctionService(ExchangeService exchanges, PresenceRegistry presence, AuctionHouseRepository houses,
                                  AuctionRepository auctions, ItemTemplateRepository itemTemplates,
                                  Inventories inventories, Clock clock) {
        return new AuctionService(exchanges, presence, houses, auctions, itemTemplates, inventories,
                clock);
    }

    @Bean
    MountBagService mountBagService(ExchangeService exchanges, PresenceRegistry presence, MountRepository mounts,
                                    MountBagRepository mountBags, Inventories inventories) {
        return new MountBagService(exchanges, presence, mounts, mountBags, inventories);
    }

    @Bean
    MerchantService merchantService(ExchangeService exchanges, PresenceRegistry presence,
                                    MerchantRepository merchants, CharacterRepository characters,
                                    Inventories inventories, MapRepository maps, MapPopulations populations) {
        return new MerchantService(exchanges, presence, merchants, characters, inventories, maps, populations,
                randoms.forUser(MerchantService.class));
    }
}
