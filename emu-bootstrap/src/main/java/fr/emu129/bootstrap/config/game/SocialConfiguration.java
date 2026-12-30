package fr.emu129.bootstrap.config.game;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ContactRepository;
import fr.emu129.application.port.out.CustomCommandRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.EmoteRepository;
import fr.emu129.application.port.out.GearExpressionRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MarriageRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.account.VipMemberships;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.chat.ChatCommandService;
import fr.emu129.application.service.chat.CustomChatCommands;
import fr.emu129.application.service.chat.ModeratorMessages;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.ChatAudience;
import fr.emu129.application.service.game.FloodGuard;
import fr.emu129.application.service.game.RollDiceService;
import fr.emu129.application.service.game.SpeakService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.inventory.Wearers;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.npc.DialogConditions;
import fr.emu129.application.service.social.AvailabilityService;
import fr.emu129.application.service.social.ExpressService;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.social.ManageContactsService;
import fr.emu129.application.service.social.MarriageService;
import fr.emu129.application.service.social.PartyService;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.DutyFreeAccess;
import fr.emu129.bootstrap.config.RandomSource;
import fr.emu129.domain.achievement.Deed;

/** Ce que les joueurs font ensemble : discussion, groupes, amis, attitudes, mariages. */
@Configuration(proxyBeanMethods = false)
class SocialConfiguration {

    private final RandomSource randoms;

    SocialConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    ChatAudience chatAudience(PresenceRegistry presence, PartyService parties, FightService fights,
                              VipMemberships vips) {
        return new ChatAudience(presence, parties::partyOf, fights::teammatesOf,
                player -> vips.membershipOf(player.character().accountId()).isActive());
    }

    @Bean
    SpeakService speakService(PresenceRegistry presence, DomainEventPublisher events, ChatAudience audience,
                              AvailabilityService availability, Clock clock) {
        return new SpeakService(presence, events, audience, availability::reaches, new FloodGuard(clock));
    }

    @Bean
    AvailabilityService availabilityService(PresenceRegistry presence, AccountRepository accounts,
                                            ContactRepository contacts, MapRepository maps) {
        return new AvailabilityService(presence, accounts, contacts, maps);
    }

    @Bean
    RollDiceService rollDiceService(PresenceRegistry presence, ChatAudience audience, Clock clock) {
        return new RollDiceService(presence, audience, randoms.forUser(RollDiceService.class), clock);
    }

    @Bean
    PartyService partyService(PresenceRegistry presence, Inventories inventories, MapRepository maps) {
        return new PartyService(presence, inventories, maps);
    }

    @Bean
    ChatCommandService chatCommandService(PresenceRegistry presence, CustomChatCommands custom) {
        ChatCommandService commands = new ChatCommandService(presence);
        commands.register(new ModeratorMessages(presence).command());
        commands.extendWith(custom);
        return commands;
    }

    @Bean
    CustomChatCommands customChatCommands(CustomCommandRepository commands, TeleportService teleport,
                                          MapRepository maps, Inventories inventories, Wearers wearers,
                                          Allegiances allegiances, Spellbooks spellbooks,
                                          ExchangeService exchanges, DutyFreeAccess dutyFree) {
        return new CustomChatCommands(commands, teleport, maps, inventories,
                new DialogConditions(inventories, wearers, allegiances, spellbooks)::areMetBy,
                exchanges::isExchanging, dutyFree::closes);
    }

    @Bean
    MarriageService marriageService(PresenceRegistry presence, CharacterRepository characters,
                                    MarriageRepository marriages, Inventories inventories, MapRepository maps,
                                    TeleportService teleport) {
        return new MarriageService(presence, characters, marriages, inventories, maps, teleport);
    }

    @Bean
    ManageContactsService manageContactsService(PresenceRegistry presence, AccountRepository accounts,
                                                CharacterRepository characters, ContactRepository contacts,
                                                AvailabilityService availability) {
        return new ManageContactsService(presence, accounts, characters, contacts, availability::seenBy);
    }

    @Bean
    KnownEmotes knownEmotes(PresenceRegistry presence, EmoteRepository emotes, Inventories inventories,
                            GearExpressionRepository gear, Progressions progressions) {
        KnownEmotes created = new KnownEmotes(presence, emotes, inventories, gear.emotes());
        inventories.onGearChanged(created::gearChanged);
        progressions.onDeed((characterId, deed) -> {
            if (deed instanceof Deed.LevelReached reached) {
                created.levelReached(characterId, reached.level());
            }
        });
        return created;
    }

    @Bean
    ExpressService expressService(PresenceRegistry presence, Lives lives, KnownEmotes emotes) {
        return new ExpressService(presence, lives, emotes);
    }
}
