package fr.emu129.application.service.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.MonthDay;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterQuestRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryEvents;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryQuestRepository;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.EventSeason;
import fr.emu129.domain.calendar.GiftMission;
import fr.emu129.domain.calendar.StolenCrate;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestProgress;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Les missions de Félix Nowel : un voleur au hasard, une caisse à rapporter, et de la patience entre deux ordres. */
class GiftMissionsTest {

    private static final int FIRST_QUEST = 495;
    private static final int SECOND_QUEST = 496;
    private static final int THIRD_QUEST = 497;
    private static final int HIGH_QUEST = 520;

    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final Spellbooks spellbooks = new Spellbooks(new InMemorySpellbookRepository(),
            new FixedBreeds());
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates();
    private final Gifts gifts = new Gifts(templates, inventories, new SplittableRandom(1));
    private final InMemoryQuestRepository questData = new InMemoryQuestRepository();
    private final Quests quests = new Quests(questData, new InMemoryCharacterQuestRepository(), presence,
            new Progressions(characters, presence, new FixedExperience(), spellbooks, inventories), gifts, inventories,
            spellbooks, clock);
    private final WorldEvents events = new WorldEvents(Map.of(WorldEvent.CHRISTMAS, new EventSchedule(
            EventSchedule.Mode.ON, new EventSeason(MonthDay.of(12, 1), MonthDay.of(1, 6)))), clock,
            new ManualFightScheduler());
    private final GiftMissions missions;

    GiftMissionsTest() {
        for (int id : new int[] {GiftMissions.MISSION_ORDER, GiftMissions.CONGRATULATIONS, 10912, 10913, 10914, 10917,
            10918, 10919}) {
            templates.save(new ItemTemplate(id, "Objet " + id, 24, ItemSuperType.QUEST, 1, 0, 1, List.of()));
        }
        InMemoryEvents repository = new InMemoryEvents();
        for (int quest : new int[] {FIRST_QUEST, SECOND_QUEST, THIRD_QUEST, HIGH_QUEST}) {
            questData.save(new Quest(quest, List.of(new QuestStep(quest, List.of(
                    QuestObjective.defeat(thiefOf(quest), thiefOf(quest), 1),
                    QuestObjective.talkTo(returnOf(quest), GiftMissions.FELIX)), QuestReward.NONE))))
                    .completeThroughDialog(returnOf(quest));
            repository.assign(new GiftMission(quest, thiefOf(quest), quest == HIGH_QUEST ? 100 : 20,
                    quest == HIGH_QUEST ? 200 : 50));
        }
        missions = new GiftMissions(events, repository, quests, inventories, gifts, templates, presence, clock,
                new SplittableRandom(3));
    }

    private static int thiefOf(int quest) {
        return quest * 10;
    }

    private static int returnOf(int quest) {
        return quest * 10 + 1;
    }

    private OnlinePlayer player(int level) {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Lutin"),
                Breed.IOP, Gender.MALE, new Level(level), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(6, 100)));
        OnlinePlayer player = new OnlinePlayer(character, Orientation.DEFAULT, new RecordingConnection());
        presence.place(player);
        return player;
    }

    private int ongoing(CharacterId id) {
        return quests.progressOf(id).stream().filter(QuestProgress::ongoing).mapToInt(QuestProgress::questId)
                .reduce((first, second) -> {
                    throw new AssertionError("two missions at once: " + first + ", " + second);
                }).orElse(0);
    }

    private int carried(CharacterId id, int template) {
        return inventories.of(id).carried(template);
    }

    private void punishThief(CharacterId id) {
        Map<Integer, Integer> species = Map.of(thiefOf(ongoing(id)), 1);
        quests.monstersDefeated(id, species);
        missions.defeated(id, species);
    }

    @Test
    void felixSendsOutAfterAThiefOfTheRightLevel() {
        OnlinePlayer player = player(30);
        CharacterId id = player.character().id();
        assertThat(missions.greetingFor(player, 1233)).as("only Félix").isEmpty();
        assertThat(missions.greetingFor(player, GiftMissions.FELIX))
                .isEqualTo(OptionalInt.of(GiftMissions.PLEA_QUESTION));

        missions.assign(id);
        assertThat(ongoing(id)).isIn(FIRST_QUEST, SECOND_QUEST, THIRD_QUEST);
        assertThat(carried(id, GiftMissions.MISSION_ORDER)).isOne();
        assertThat(missions.greetingFor(player, GiftMissions.FELIX))
                .isEqualTo(OptionalInt.of(GiftMissions.ONGOING_QUESTION));
    }

    @Test
    void felixHasNothingForBeginners() {
        OnlinePlayer player = player(19);

        assertThat(missions.greetingFor(player, GiftMissions.FELIX))
                .isEqualTo(OptionalInt.of(GiftMissions.LATER_QUESTION));
        missions.assign(player.character().id());
        assertThat(ongoing(player.character().id())).isZero();
    }

    @Test
    void anotherOrderTakesTwoHours() {
        CharacterId id = player(30).character().id();
        missions.assign(id);
        int first = ongoing(id);
        clock.advance(GiftMissions.BEFORE_ANOTHER_ORDER.minusMinutes(1));
        assertThat(missions.mayAssign(id)).isFalse();
        missions.assign(id);
        assertThat(ongoing(id)).isEqualTo(first);

        clock.advance(Duration.ofMinutes(1));
        assertThat(missions.mayAssign(id)).isTrue();
        missions.assign(id);
        assertThat(ongoing(id)).isNotZero().isNotEqualTo(first);
        assertThat(carried(id, GiftMissions.MISSION_ORDER)).isOne();
        assertThat(missions.mayAssign(id)).isFalse();
    }

    @Test
    void aLostOrderIsReplacedAtOnce() {
        CharacterId id = player(30).character().id();
        missions.assign(id);
        inventories.take(id, GiftMissions.MISSION_ORDER, 1);

        assertThat(missions.mayAssign(id)).isTrue();
    }

    @Test
    void theThiefGivesBackOneCrate() {
        CharacterId id = player(30).character().id();
        missions.assign(id);
        missions.defeated(id, Map.of(1, 1));
        assertThat(carried(id, StolenCrate.SMALL.templateId())).as("not the thief").isZero();
        assertThat(missions.bringsCrate(id)).isFalse();

        punishThief(id);
        punishThief(id);
        assertThat(carried(id, StolenCrate.SMALL.templateId())).isOne();
        assertThat(missions.bringsCrate(id)).isTrue();
    }

    @Test
    void aCrateFromSomeoneElseIsNotEnough() {
        CharacterId id = player(30).character().id();
        missions.assign(id);
        gifts.giveItem(id, StolenCrate.LARGE.templateId(), 1, false);

        assertThat(missions.bringsCrate(id)).isFalse();
    }

    @Test
    void theThievesKeepTheirCratesOutOfSeason() {
        CharacterId id = player(30).character().id();
        missions.assign(id);
        events.choose(WorldEvent.CHRISTMAS, EventSchedule.Mode.OFF);
        punishThief(id);

        assertThat(carried(id, StolenCrate.SMALL.templateId())).isZero();
    }

    @Test
    void aCrateIsWorthAGiftAndADayOfRest() {
        OnlinePlayer player = player(30);
        CharacterId id = player.character().id();
        missions.assign(id);
        int done = ongoing(id);
        punishThief(id);
        quests.completeObjective(id, returnOf(done));
        missions.returnCrate(id);

        assertThat(carried(id, StolenCrate.SMALL.templateId())).isZero();
        assertThat(carried(id, StolenCrate.SMALL.giftTemplateId())).isOne();
        assertThat(carried(id, GiftMissions.MISSION_ORDER)).isZero();
        assertThat(carried(id, GiftMissions.CONGRATULATIONS)).isOne();
        assertThat(ongoing(id)).isZero();
        clock.advance(GiftMissions.BEFORE_ANOTHER_MISSION.minusMinutes(1));
        assertThat(missions.greetingFor(player, GiftMissions.FELIX))
                .isEqualTo(OptionalInt.of(GiftMissions.LATER_QUESTION));

        clock.advance(Duration.ofMinutes(1));
        assertThat(missions.greetingFor(player, GiftMissions.FELIX))
                .isEqualTo(OptionalInt.of(GiftMissions.PLEA_QUESTION));
        for (int day = 0; day < 5; day++) {
            missions.assign(id);
            assertThat(ongoing(id)).as("even the same thief again").isNotZero();
            punishThief(id);
            quests.completeObjective(id, returnOf(ongoing(id)));
            missions.returnCrate(id);
            clock.advance(GiftMissions.BEFORE_ANOTHER_MISSION);
        }
        assertThat(carried(id, StolenCrate.SMALL.giftTemplateId())).isEqualTo(6);
        assertThat(carried(id, GiftMissions.CONGRATULATIONS)).isOne();
    }
}
