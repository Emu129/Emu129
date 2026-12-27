package fr.emu129.application.service.quest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterQuestRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryQuestRepository;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.quest.CityQuest;
import fr.emu129.domain.quest.OrderQuest;
import fr.emu129.domain.quest.QuestProgress;

class CityLoyaltyTest {

    private static final int FIRST = 57;
    private static final int SECOND = 58;
    private static final int RIVAL = 375;
    private static final int JOINING = 433;
    private static final int SQUIRE = 109;
    private static final int DISCIPLE_OF_MENALT = 2;
    private static final int RIVAL_ORDER = 436;

    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final FixedExperience experience = new FixedExperience();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            experience, new Lives(characters, presence, clock));
    private final Allegiances allegiances = new Allegiances(characters, presence, new Progressions(characters,
            presence, experience, new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories),
            clock);
    private final InMemoryCharacterQuestRepository progress = new InMemoryCharacterQuestRepository();
    private final CityLoyalty loyalty = new CityLoyalty(new InMemoryQuestRepository()
            .rewardLoyalty(new CityQuest(FIRST, Alignment.BONTA, 4))
            .rewardLoyalty(new CityQuest(SECOND, Alignment.BONTA, 5))
            .rewardLoyalty(new CityQuest(RIVAL, Alignment.BRAKMAR, 2))
            .promote(new OrderQuest(JOINING, DISCIPLE_OF_MENALT))
            .promote(new OrderQuest(SQUIRE, DISCIPLE_OF_MENALT + 1))
            .promote(new OrderQuest(RIVAL_ORDER, 19)), progress, allegiances);
    private final CharacterId player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Fidele"),
            Breed.IOP, Gender.MALE, new Level(50), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
            new MapPosition(7411, 311))).id();

    @BeforeEach
    void enlist() {
        allegiances.onChange(loyalty::changed);
        allegiances.join(player, Alignment.BONTA);
    }

    @Test
    void aFinishedQuestRaisesTheLevelInItsOwnCityOnly() {
        finish(RIVAL);
        assertThat(level()).isEqualTo(1);

        finish(FIRST);
        assertThat(level()).isEqualTo(4);
    }

    @Test
    void whoeverComesBackFindsTheLevelOfTheQuestsDoneThere() {
        finish(FIRST);
        finish(SECOND);

        allegiances.join(player, Alignment.NEUTRAL);
        allegiances.join(player, Alignment.BRAKMAR);
        assertThat(level()).as("nothing was done for the other city").isEqualTo(1);

        allegiances.join(player, Alignment.BONTA);
        assertThat(level()).isEqualTo(5);
    }

    @Test
    void theTrialsOfAnOrderGiveItsRanksOneByOne() {
        finish(RIVAL_ORDER);
        assertThat(specialization()).as("an order of the other city").isEqualTo(1);
        finish(SQUIRE);
        assertThat(specialization()).as("a squire is first a disciple").isEqualTo(1);

        finish(JOINING);
        assertThat(specialization()).isEqualTo(DISCIPLE_OF_MENALT);
        finish(SQUIRE);
        assertThat(specialization()).isEqualTo(DISCIPLE_OF_MENALT + 1);
        finish(JOINING);
        assertThat(specialization()).as("nobody goes down").isEqualTo(DISCIPLE_OF_MENALT + 1);
    }

    @Test
    void whoeverLeavesAnOrderMayTakeItsTrialsAgain() {
        finish(FIRST);
        finish(JOINING);

        allegiances.change(player, Allegiance::leavingOrder);

        assertThat(specialization()).isEqualTo(1);
        assertThat(level()).isEqualTo(4);
        assertThat(progress.load(player)).extracting(QuestProgress::questId).containsExactly(FIRST);
    }

    private int specialization() {
        return allegiances.of(player).specialization();
    }

    private void finish(int quest) {
        progress.save(player, new QuestProgress(quest, quest, Set.of(), true));
        loyalty.witness(player, new Deed.QuestFinished(quest));
    }

    private int level() {
        return allegiances.of(player).level();
    }
}
