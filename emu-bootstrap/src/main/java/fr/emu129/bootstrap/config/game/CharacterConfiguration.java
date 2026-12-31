package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.AccountConnectionStore;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.CharacterCountStore;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ClassStatueRepository;
import fr.emu129.application.port.out.DeletedCharacterStore;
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
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.service.account.RecordConnectionService;
import fr.emu129.application.service.account.RedeemGameTicketService;
import fr.emu129.application.service.account.VipMemberships;
import fr.emu129.application.service.character.AdministerCharactersService;
import fr.emu129.application.service.character.AfterlifeService;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.CharacterCounts;
import fr.emu129.application.service.character.ClassPlaces;
import fr.emu129.application.service.character.CreateCharacterService;
import fr.emu129.application.service.character.DeleteCharacterService;
import fr.emu129.application.service.character.DeletedCharacters;
import fr.emu129.application.service.character.ListCharactersService;
import fr.emu129.application.service.character.ProgressCharacterService;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.SelectCharacterService;
import fr.emu129.application.service.character.SpellBars;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.SuggestCharacterNameService;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.event.MonsterCurses;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.ExtensionSpells;
import fr.emu129.application.service.game.LeaveGameService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.house.HouseRest;
import fr.emu129.application.service.inventory.Incarnations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.application.service.shop.CharacterSlots;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.DutyFreeAccess;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.RandomSource;
import fr.emu129.domain.character.CharacterNameGenerator;
import fr.emu129.domain.character.Title;
import fr.emu129.infrastructure.persistence.JdbcDeletedCharacterStore;

/** Les personnages : création, entrée en jeu, progression, vie et énergie. */
@Configuration(proxyBeanMethods = false)
class CharacterConfiguration {

    /** « VIP », dans lang/text/titles_fr.txt. */
    private static final int VIP_TITLE = 903;

    private final RandomSource randoms;

    CharacterConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    RecordConnectionService recordConnectionService(AccountConnectionStore connections, Clock clock) {
        return new RecordConnectionService(connections, clock);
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
    CharacterCounts characterCounts(EmuProperties properties, CharacterRepository characters,
                                    CharacterCountStore counts) {
        return new CharacterCounts(properties.login().serverId(), characters, counts);
    }

    @Bean
    CreateCharacterService createCharacterService(CharacterRepository characters, DomainEventPublisher events,
                                                  ServerRules rules, ClassPlaces places,
                                                  ExperienceRepository experience, CharacterCounts counts,
                                                  CharacterSlots slots) {
        return new CreateCharacterService(characters, events, rules.characters(), places::start, experience, counts,
                slots::of);
    }

    @Bean
    DeleteCharacterService deleteCharacterService(CharacterRepository characters, DomainEventPublisher events,
                                                  CharacterCounts counts, DeletedCharacters deleted) {
        return new DeleteCharacterService(characters, events, counts, deleted::delete);
    }

    @Bean
    JdbcDeletedCharacterStore deletedCharacterStore(JdbcClient jdbc) {
        return new JdbcDeletedCharacterStore(jdbc);
    }

    @Bean
    DeletedCharacters deletedCharacters(DeletedCharacterStore store, UnitOfWork unitOfWork, Clock clock,
                                        EmuProperties properties) {
        return new DeletedCharacters(store, unitOfWork, clock,
                Duration.ofDays(properties.ogrines().services().restorableDays()));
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
    Spellbooks spellbooks(SpellbookRepository spellbooks, BreedRepository breeds, ExtensionSpells extensions) {
        return new Spellbooks(spellbooks, breeds, extensions);
    }

    @Bean
    SpellBars spellBars(PresenceRegistry presence, Spellbooks spellbooks) {
        return new SpellBars(presence, spellbooks);
    }

    @Bean
    Progressions progressions(CharacterRepository characters, PresenceRegistry presence,
                              ExperienceRepository experience, Spellbooks spellbooks, Inventories inventories,
                              ServerRules rules) {
        return new Progressions(characters, presence, experience, spellbooks, inventories,
                rules.characters().levelGains());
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
                                      CharacterRepository characters, ClassPlaces places,
                                      Titles titles, GuildService guilds,
                                      IntroductionRepository introductions, Incarnations incarnations,
                                      MonsterCurses curses, DutyFreeAccess dutyFree, SavePoints savePoints) {
        EnterGameService service = new EnterGameService(maps, inventories, presence, events, characters,
                places::start, titles::shown, guilds::identityOf,
                introductions);
        service.showLooksWith(id -> curses.appearanceOf(id, incarnations.appearanceOf(id)));
        service.closeMaps(dutyFree::closes, savePoints::of);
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
                  PresenceRegistry presence, GearExpressionRepository gear, Inventories inventories,
                  VipMemberships vips) {
        Titles created = new Titles(catalog, titles, characters, presence);
        Map<Integer, Integer> titlesByTemplate = gear.titlesByTemplate();
        created.showGearWith(characterId -> inventories.of(characterId).wornTemplateIds().stream()
                .filter(titlesByTemplate::containsKey).map(titlesByTemplate::get).sorted().findFirst().map(Title::new));
        created.reserveForVip(new Title(VIP_TITLE), characterId -> characters.findById(characterId)
                .filter(character -> vips.membershipOf(character.accountId()).isActive()).isPresent());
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
    ClassPlaces classPlaces(ClassStatueRepository statues, ServerRules rules) {
        return new ClassPlaces(statues.findAll(), rules.characters().sameStart(), rules.sameIncarnam());
    }

    @Bean
    SavePoints savePoints(CharacterRepository characters, ClassPlaces places, DutyFreeAccess dutyFree) {
        return new SavePoints(characters, places::start, dutyFree::closes);
    }

    @Bean
    Lives lives(CharacterRepository characters, PresenceRegistry presence, Clock clock) {
        return new Lives(characters, presence, clock);
    }
}
