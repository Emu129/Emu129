package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.util.Optional;
import java.util.OptionalInt;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.EquipmentSetRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.IncarnationRepository;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.port.out.ItemShortcutRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MarriageRepository;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.service.character.AfterlifeService;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.fight.SoulArena;
import fr.emu129.application.service.game.ExtensionRules;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.house.Homes;
import fr.emu129.application.service.inventory.Consumables;
import fr.emu129.application.service.inventory.EquipmentSetsService;
import fr.emu129.application.service.inventory.Incarnations;
import fr.emu129.application.service.inventory.LivingItemsService;
import fr.emu129.application.service.inventory.ManageInventoryService;
import fr.emu129.application.service.inventory.PetCare;
import fr.emu129.application.service.inventory.Wearers;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.item.ItemShortcutsService;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.SharedCraftPositions;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.social.MarriageService;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.bootstrap.config.RandomSource;

/** Les objets : inventaire, équipement, consommables, familiers et objets vivants. */
@Configuration(proxyBeanMethods = false)
class ItemConfiguration {

    private final RandomSource randoms;

    ItemConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    /** Les Tourmenteurs et les armes de bandit transforment leur porteur. */
    @Bean
    Incarnations incarnations(IncarnationRepository repository, Inventories inventories, PresenceRegistry presence,
                              SpellbookRepository spellbookRepository, Spellbooks spellbooks, Clock clock) {
        Incarnations created = new Incarnations(repository, inventories, presence, spellbookRepository,
                clock);
        spellbooks.incarnateWith(created::spellbookOf);
        inventories.onGearChanged(created::gearChanged);
        return created;
    }

    @Bean
    Wearers wearers(CharacterQuestRepository quests, Jobs jobs, MarriageRepository marriages, MapRepository maps,
                    MountRepository mounts) {
        return new Wearers(quests, Optional.of(jobs), Optional.of(marriages), mapId -> maps.findById(mapId)
                .map(map -> OptionalInt.of(map.coordinates().subAreaId())).orElse(OptionalInt.empty()),
                id -> mounts.findEquipped(id).isPresent());
    }

    @Bean
    Inventories inventories(InventoryRepository inventories, CharacterRepository characters,
                            PresenceRegistry presence, ExperienceRepository experience, Lives lives,
                            MountRepository mounts, CharacterJobRepository jobs, ExtensionRules rules) {
        Inventories service = new Inventories(inventories, characters, presence, experience, lives, mounts, jobs);
        service.addPodsWith(rules::podsAt);
        return service;
    }

    @Bean
    Gifts gifts(ItemTemplateRepository itemTemplates, Inventories inventories) {
        return new Gifts(itemTemplates, inventories, randoms.forUser(Gifts.class));
    }

    @Bean
    Consumables consumables(PresenceRegistry presence, Lives lives, Energies energies,
                            Progressions progressions, Spellbooks spellbooks, Jobs jobs, Inventories inventories,
                            Gifts gifts, SavePoints savePoints, HouseRepository houses,
                            OwnedHouseRepository ownedHouses, TeleportService teleport, MapRepository maps,
                            SoulArena souls, MountService mounts, MarriageService marriages, AfterlifeService afterlife,
                            KnownEmotes emotes, FightService fights, SharedCraftPositions craftPositions) {
        Consumables created = new Consumables(presence, lives, energies, progressions, spellbooks, jobs, inventories, gifts,
                savePoints, new Homes(houses, ownedHouses), teleport, maps, randoms.forUser(Consumables.class));
        created.releaseSoulsWith(souls::release);
        created.changeLooksWith(new Disguises(presence)::change);
        created.camouflageWith(new Disguises(presence));
        created.standGuardWith(fights.sentries());
        created.shareCraftPositionsWith(craftPositions);
        created.teachEmotesWith(emotes);
        created.callMountsWith(mounts::toggleRide);
        created.changeMountsWith(mounts::canBecomeChameleon, mounts::makeChameleon);
        created.divorceWith(marriages::isMarried, marriages::divorce);
        created.freeSoulsWith(id -> afterlife.releaseSoul(id).ifPresent(map -> presence.find(id).ifPresent(
                soul -> soul.connection().notify(new MapNotification.TeleportedAway(id, map)))));
        return created;
    }

    @Bean
    ManageInventoryService manageInventoryService(PresenceRegistry presence, Inventories inventories,
                                                  ItemTemplateRepository itemTemplates, Consumables consumables,
                                                  Wearers wearers, PetCare pets,
                                                  Allegiances allegiances) {
        ManageInventoryService service = new ManageInventoryService(presence, inventories, itemTemplates, consumables,
                wearers, pets);
        allegiances.onChange(service::takeOffUnmet);
        return service;
    }

    @Bean
    EquipmentSetsService equipmentSetsService(EquipmentSetRepository sets, Inventories inventories,
                                              PresenceRegistry presence, Wearers wearers) {
        return new EquipmentSetsService(sets, inventories, presence, wearers);
    }

    @Bean
    ItemShortcutsService itemShortcutsService(ItemShortcutRepository shortcuts, Inventories inventories) {
        return new ItemShortcutsService(shortcuts, inventories);
    }

    /** Les familiers dévorent l'âme des monstres vaincus, et souffrent des défaites. */
    @Bean
    PetCare petCare(Inventories inventories, ItemTemplateRepository itemTemplates, PresenceRegistry presence,
                    FightService fights, Clock clock) {
        PetCare pets = new PetCare(inventories, itemTemplates, presence, clock);
        fights.onMonstersDefeated(pets::monstersDefeated);
        fights.onFightLost(pets::fightLost);
        return pets;
    }

    @Bean
    LivingItemsService livingItemsService(PresenceRegistry presence, Inventories inventories,
                                          ItemTemplateRepository itemTemplates, Clock clock) {
        return new LivingItemsService(presence, inventories, itemTemplates, clock);
    }
}
