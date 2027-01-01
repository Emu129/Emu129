package fr.emu129.bootstrap.config.game;

import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.AchievementRepository;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.JackpotRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.application.port.out.SoulVesselRepository;
import fr.emu129.application.service.achievement.Achievements;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.ClassPlaces;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.fight.DropConditions;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.DescribeMapService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.inventory.ManageInventoryService;
import fr.emu129.application.service.inventory.Wearers;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.application.service.npc.DialogConditions;
import fr.emu129.application.service.npc.Minigames;
import fr.emu129.application.service.npc.Passages;
import fr.emu129.application.service.npc.SpellForgetting;
import fr.emu129.application.service.npc.TalkToNpcService;
import fr.emu129.application.service.quest.CityLoyalty;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.quest.SoulVessels;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.social.MarriageService;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.bootstrap.config.RandomSource;

/** Les dialogues des PNJ, les quêtes et les succès. */
@Configuration(proxyBeanMethods = false)
class QuestConfiguration {

    private final RandomSource randoms;

    QuestConfiguration(RandomSource randoms) {
        this.randoms = randoms;
    }

    @Bean
    TalkToNpcService talkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                                      NpcRepository npcs, TeleportService teleport, Gifts gifts,
                                      BankRepository banks, Jobs jobs, Quests quests, Inventories inventories,
                                      Wearers wearers, Allegiances allegiances,
                                      Spellbooks spellbooks, Progressions progressions, MarriageService marriages,
                                      JackpotRepository jackpots, ManageInventoryService equipment,
                                      KnownEmotes emotes, Clock clock, ClassPlaces places) {
        Passages passages = new Passages(npcs, inventories, clock);
        TalkToNpcService talk = new TalkToNpcService(presence, maps, populations, npcs, teleport, gifts, banks,
                Optional.of(jobs), Optional.of(quests), Optional.of(passages),
                Optional.of(new DialogConditions(inventories, wearers, allegiances, spellbooks)),
                Optional.of(allegiances));
        talk.resetWith(progressions::reset, new SpellForgetting(presence, progressions, passages));
        talk.marryWith(marriages);
        talk.changeLooksWith(new Disguises(presence)::change);
        talk.dressWith(equipment::wear);
        talk.teachEmotesWith(emotes);
        talk.playWith(new Minigames(presence, teleport, gifts, jackpots));
        talk.tellHourWith(() -> LocalTime.now(clock.withZone(ZoneId.systemDefault())).getHour());
        talk.leadToClassStatuesWith(places);
        talk.gambleWith(randoms.forUser(TalkToNpcService.class)::nextInt);
        return talk;
    }

    /** Les quêtes avancent aussi en découvrant une carte et en gagnant un combat contre des monstres. */
    @Bean
    Quests quests(QuestRepository quests, CharacterQuestRepository progress, PresenceRegistry presence,
                  Progressions progressions, Gifts gifts, Inventories inventories, Spellbooks spellbooks,
                  FightService fights, DescribeMapService maps, Jobs jobs, CharacterJobRepository practices,
                  Allegiances allegiances, Wearers wearers, Clock clock) {
        Quests created = new Quests(quests, progress, presence, progressions, gifts, inventories, spellbooks,
                clock);
        fights.onMonstersDefeatedByAnyone(created::monstersDefeated);
        fights.onDefeat(created::lostAgainst);
        fights.onDuelWon(created::duelWon);
        fights.checkDropsWith(new DropConditions(jobs, created, inventories));
        created.checkConditionsWith(new DialogConditions(inventories, wearers, allegiances,
                spellbooks)::areMetBy);
        created.checkJobsWith((characterId, jobId) -> practices.load(characterId).stream()
                .anyMatch(practised -> practised.jobId() == jobId));
        CityLoyalty loyalty = new CityLoyalty(quests, progress, allegiances);
        created.onDeed(loyalty::witness);
        allegiances.onChange(loyalty::changed);
        maps.onMapDescribed(created::mapEntered);
        return created;
    }

    /** Les fragments de Dofus se chargent à chaque victoire, et se remettent à Jack Kitshan. */
    @Bean
    SoulVessels soulVessels(SoulVesselRepository vessels, Inventories inventories, Quests quests, FightService fights,
                            TalkToNpcService dialogs) {
        SoulVessels created = new SoulVessels(vessels, inventories, quests);
        fights.onSoulsFreed(created::absorb);
        dialogs.handOverSoulVesselsWith(created::handOver);
        return created;
    }

    /** Tout ce que fait un personnage peut remplir un objectif de succès. */
    @Bean
    Achievements achievements(AchievementCatalog catalog, AchievementRepository repository, PresenceRegistry presence,
                              Progressions progressions, Titles titles, Gifts gifts, Jobs jobs,
                              CharacterQuestRepository quests,
                              MapRepository maps, FightService fights, DescribeMapService mapDescriptions,
                              Quests questLog, Workshops workshops, ManageInventoryService inventory,
                              MountService mounts, Clock clock) {
        Achievements created = new Achievements(catalog, repository, presence, progressions, titles, gifts,
                jobs, quests, maps, clock);
        fights.onDeed(created::witness);
        fights.onGuardianFought(created::trialsAgainst);
        progressions.onDeed(created::witness);
        jobs.onDeed(created::witness);
        questLog.onDeed(created::witness);
        workshops.onDeed(created::witness);
        inventory.onDeed(created::witness);
        mounts.onDeed(created::witness);
        mapDescriptions.onMapDescribed(created::mapDiscovered);
        return created;
    }
}
