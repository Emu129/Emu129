package fr.emu129.application.service.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBots;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.SpellBarRule;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.ExtensionWorld;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotProfile;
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
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Un bot de niveau 20 dont la barre n'a que quatorze cases, comme en Parchomancie. */
class BotStudiesTest {

    private static final int BAR = 14;
    private static final int FIRST_SCROLL = 20600;
    private static final int FIRST_SPELL = 2001;
    private static final ItemTemplate PAGE = consumable(20500, 1);
    private static final ItemTemplate HARD_SCROLL = consumable(20700, 30);
    private static final ItemTemplate HARDEST_SCROLL = consumable(20701, 31);
    private static final ItemTemplate LEGENDARY = consumable(20702, 1);
    private static final ItemTemplate GAME_SCROLL = consumable(9200, 1);

    private final InMemoryPresence presence = new InMemoryPresence();
    private final BotRoster roster = new BotRoster(new InMemoryBots());
    private final BotAwareCharacterRepository characters = new BotAwareCharacterRepository(
            new InMemoryCharacterRepository(), roster);
    private final BotAwareInventoryRepository items = new BotAwareInventoryRepository(new InMemoryInventoryRepository(),
            roster);
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(),
            new Lives(characters, presence, new TestClock()));
    private final FixedBreeds breeds = new FixedBreeds();
    private final Spellbooks spellbooks = new Spellbooks(
            new BotAwareSpellbookRepository(new InMemorySpellbookRepository(), roster), breeds,
            new SpellBarRule() {
                @Override
                public Spellbook arrange(Spellbook known) {
                    return known.keptInBar(BAR, Set.of());
                }

                @Override
                public Spellbook fighting(Spellbook known) {
                    return known;
                }
            });
    private final ExtensionWorld season = new ExtensionWorld();
    private final BotStudies studies = new BotStudies(season.over(new InMemoryItemTemplates().save(GAME_SCROLL)
            .useActions(GAME_SCROLL.id(), new UseAction.LearnSpell(900))), season, inventories, spellbooks, presence,
            new SplittableRandom(11));
    private final CharacterId bot = newBot();

    private static ItemTemplate consumable(int id, int level) {
        return new ItemTemplate(id, "Objet " + id, 75, ItemSuperType.CONSUMABLE, level, 0, 0, List.of());
    }

    private CharacterId newBot() {
        CharacterId id = roster.newCharacterId();
        PlayerCharacter character = new CharacterDraft(new AccountId(id.value()), new CharacterName("Lectrice"), Breed.IOP,
                Gender.FEMALE, new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(0),
                new MapPosition(7413, 100)).withId(id);
        roster.add(new BotProfile(character, Inventory.EMPTY, Spellbook.EMPTY));
        presence.place(new OnlinePlayer(character, Orientation.DEFAULT, new RecordingConnection(), false));
        spellbooks.of(character);
        return id;
    }

    private void give(ItemTemplate template, int quantity) {
        items.add(bot, new ItemDraft(template, quantity, Optional.empty(), List.of()));
    }

    private ItemTemplate scroll(int number) {
        ItemTemplate scroll = consumable(FIRST_SCROLL + number, 1);
        season.addItem(scroll, List.of(new UseAction.LearnSpell(FIRST_SPELL + number, 3)));
        return scroll;
    }

    private int rankOf(int spell) {
        return spellbooks.load(bot).find(spell).map(SpellSlot::level).orElse(0);
    }

    @Test
    void itIdentifiesMostOfItsPagesAndLearnsWhatTheyHide() {
        ItemTemplate scroll = scroll(0);
        season.addItem(PAGE, List.of(new UseAction.GiveOneOf(Map.of(scroll.id(), 1))));
        give(PAGE, 50);
        studies.study(bot);
        int left = items.load(bot).owned(PAGE.id());
        int found = items.load(bot).owned(scroll.id());
        assertThat(left).as("at most ten readings a visit").isBetween(40, 46);
        assertThat(rankOf(FIRST_SPELL)).isEqualTo(3);
        assertThat(50 - left).as("one scroll a page, three of them read").isEqualTo(found + 3);
        assertThat(studies.keeps(bot, scroll)).as("nothing more to learn from it").isFalse();
    }

    @Test
    void eachCopyRaisesTheSpellUpToItsLastRank() {
        ItemTemplate scroll = scroll(0);
        season.addItem(LEGENDARY, List.of(new UseAction.LearnSpell(3000, 1)));
        give(scroll, 1);
        give(LEGENDARY, 2);
        studies.study(bot);
        assertThat(rankOf(FIRST_SPELL)).isEqualTo(1);
        assertThat(rankOf(3000)).isEqualTo(1);
        assertThat(items.load(bot).owned(LEGENDARY.id())).isEqualTo(1);
        assertThat(studies.keeps(bot, scroll)).isTrue();
    }

    @Test
    void itKeepsTheScrollItWillSoonBeAbleToRead() {
        season.addItem(HARD_SCROLL, List.of(new UseAction.LearnSpell(3001, 3)));
        season.addItem(HARDEST_SCROLL, List.of(new UseAction.LearnSpell(3002, 3)));
        give(HARD_SCROLL, 1);
        studies.study(bot);
        assertThat(items.load(bot).owned(HARD_SCROLL.id())).isEqualTo(1);
        assertThat(studies.canLearn(bot, HARD_SCROLL)).isFalse();
        assertThat(studies.keeps(bot, HARD_SCROLL)).isTrue();
        assertThat(studies.keeps(bot, HARDEST_SCROLL)).isFalse();
    }

    @Test
    void aNewSpellTakesTheCellOfAnotherButNeverThatOfAClassSpell() {
        for (int number = 0; number < 16; number++) {
            give(scroll(number), 1);
        }
        studies.study(bot);
        List<Integer> inBar = spellbooks.load(bot).slots().stream()
                .filter(slot -> slot.position() != SpellSlot.NOT_IN_BAR).map(SpellSlot::spellId).toList();
        assertThat(inBar).hasSize(BAR).contains(FixedBreeds.PRESSION, FixedBreeds.BOND, FixedBreeds.CONCENTRATION,
                FixedBreeds.EPEE_DIVINE).anyMatch(spell -> spell >= FIRST_SPELL + BAR - 4);
        assertThat(spellbooks.load(bot).slots()).as("it forgets nothing").hasSize(4 + 16);
    }

    @Test
    void itLeavesTheItemsOfTheGameAlone() {
        give(GAME_SCROLL, 1);
        studies.study(bot);
        assertThat(items.load(bot).owned(GAME_SCROLL.id())).isEqualTo(1);
        assertThat(rankOf(900)).isZero();
    }
}
