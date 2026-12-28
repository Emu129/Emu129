package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.util.Map;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.GameTicketRedeemer;
import fr.emu129.application.port.out.GearExpressionRepository;
import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.IntroductionRepository;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.application.port.out.PhoenixStatueRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.RestPlaceRepository;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.port.out.TitleCatalog;
import fr.emu129.application.port.out.TitleRepository;
import fr.emu129.application.service.account.RedeemGameTicketService;
import fr.emu129.application.service.character.AdministerCharactersService;
import fr.emu129.application.service.character.AfterlifeService;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.CreateCharacterService;
import fr.emu129.application.service.character.DeleteCharacterService;
import fr.emu129.application.service.character.Energies;
import fr.emu129.application.service.character.ListCharactersService;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.ProgressCharacterService;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.SelectCharacterService;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.SuggestCharacterNameService;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.LeaveGameService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.house.HouseRest;
import fr.emu129.application.service.item.Incarnations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.RandomSource;
import fr.emu129.domain.character.CharacterNameGenerator;
import fr.emu129.domain.character.CharacterRules;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.StartingConditions;
import fr.emu129.domain.character.Title;

/** Les personnages : création, entrée en jeu, progression, vie et énergie. */
@Configuration(proxyBeanMethods = false)
class CharacterConfiguration {

    private final RandomSource randoms;

    CharacterConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    CharacterRules characterRules(EmuProperties properties) {
        EmuProperties.Characters characters = properties.characters();
        return new CharacterRules(new StartingConditions(
                new MapPosition(characters.startMapId(), characters.startCellId()),
                new Level(characters.startLevel()),
                new Kamas(characters.startKamas())),
                characters.maxPerAccount());
    }

    @Bean
    RedeemGameTicketService redeemGameTicketService(GameTicketRedeemer tickets, AccountRepository accounts) {
        return new RedeemGameTicketService(tickets, accounts);
    }

    @Bean
    ListCharactersService listCharactersService(CharacterRepository characters, InventoryRepository inventories,
                                                MerchantRepository merchants) {
        return new ListCharactersService(characters, inventories, merchants);
    }

    @Bean
    CreateCharacterService createCharacterService(CharacterRepository characters, DomainEventPublisher events,
                                                  CharacterRules rules, ExperienceRepository experience) {
        return new CreateCharacterService(characters, events, rules, experience);
    }

    @Bean
    DeleteCharacterService deleteCharacterService(CharacterRepository characters, DomainEventPublisher events) {
        return new DeleteCharacterService(characters, events);
    }

    @Bean
    SelectCharacterService selectCharacterService(CharacterRepository characters, InventoryRepository inventories,
                                                  Inventories bonuses, DomainEventPublisher events,
                                                  Spellbooks spellbooks, Jobs jobs,
                                                  RestPlaceRepository restPlaces, HouseRepository houses,
                                                  OwnedHouseRepository ownedHouses, GuildDirectory guilds,
                                                  Clock clock) {
        return new SelectCharacterService(characters, inventories, bonuses, events, spellbooks, Optional.of(jobs),
                clock, new HouseRest(restPlaces, houses, ownedHouses, guilds)::isComfortableFor);
    }

    @Bean
    Spellbooks spellbooks(SpellbookRepository spellbooks, BreedRepository breeds) {
        return new Spellbooks(spellbooks, breeds);
    }

    @Bean
    Progressions progressions(CharacterRepository characters, PresenceRegistry presence,
                              ExperienceRepository experience, Spellbooks spellbooks, Inventories inventories) {
        return new Progressions(characters, presence, experience, spellbooks, inventories);
    }

    @Bean
    ProgressCharacterService progressCharacterService(PresenceRegistry presence, Spellbooks spellbooks,
                                                      Progressions progressions) {
        return new ProgressCharacterService(presence, spellbooks, progressions);
    }

    @Bean
    SuggestCharacterNameService suggestCharacterNameService(CharacterRepository characters) {
        return new SuggestCharacterNameService(
                new CharacterNameGenerator(randoms.forUser(CharacterNameGenerator.class)), characters);
    }

    @Bean
    EnterGameService enterGameService(MapRepository maps, Inventories inventories,
                                      PresenceRegistry presence, DomainEventPublisher events,
                                      CharacterRepository characters, CharacterRules rules,
                                      Titles titles, GuildService guilds,
                                      IntroductionRepository introductions, Incarnations incarnations) {
        EnterGameService service = new EnterGameService(maps, inventories, presence, events, characters,
                rules.startingConditions().position(), titles::shown, guilds::identityOf,
                introductions);
        service.showLooksWith(incarnations::appearanceOf);
        return service;
    }

    @Bean
    LeaveGameService leaveGameService(PresenceRegistry presence, DomainEventPublisher events, Lives lives) {
        return new LeaveGameService(presence, events, lives);
    }

    @Bean
    AdministerCharactersService administerCharactersService(AccountRepository accounts, CharacterRepository characters,
                                                            PresenceRegistry presence, Progressions progressions,
                                                            Allegiances allegiances, GuildService guilds) {
        return new AdministerCharactersService(accounts, characters, presence, progressions, allegiances,
                guilds::identityOf);
    }

    @Bean
    Titles titles(TitleCatalog catalog, TitleRepository titles, CharacterRepository characters,
                  PresenceRegistry presence, GearExpressionRepository gear, Inventories inventories) {
        Titles created = new Titles(catalog, titles, characters, presence);
        Map<Integer, Integer> titlesByTemplate = gear.titlesByTemplate();
        created.showGearWith(characterId -> inventories.of(characterId).wornTemplateIds().stream()
                .filter(titlesByTemplate::containsKey).map(titlesByTemplate::get).sorted().findFirst().map(Title::new));
        inventories.onGearChanged((characterId, before, after) -> created.gearChanged(characterId));
        return created;
    }

    @Bean
    Energies energies(CharacterRepository characters, PresenceRegistry presence) {
        return new Energies(characters, presence);
    }

    @Bean
    AfterlifeService afterlifeService(PresenceRegistry presence, MapRepository maps, PhoenixStatueRepository statues,
                                      Energies energies, Inventories inventories, TeleportService teleport) {
        return new AfterlifeService(presence, maps, statues, energies, inventories, teleport);
    }

    @Bean
    SavePoints savePoints(CharacterRepository characters, CharacterRules rules) {
        return new SavePoints(characters, rules.startingConditions().position());
    }

    @Bean
    Lives lives(CharacterRepository characters, PresenceRegistry presence, Clock clock) {
        return new Lives(characters, presence, clock);
    }
}
