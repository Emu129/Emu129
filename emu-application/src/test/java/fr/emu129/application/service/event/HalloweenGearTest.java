package fr.emu129.application.service.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.MonthDay;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryEvents;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.item.Boosts;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.EventSeason;
import fr.emu129.domain.calendar.LuckyMask;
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
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.ItemUse;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Les malédictions et les masques d'Halouine. */
class HalloweenGearTest {

    private static final int CURSED_GOBBALL = 793;
    private static final int GOBBALL_GFX = 1566;
    private static final int VALENTINE_GOBBALL = 1232;
    private static final int BLUSH_FIGHTS = 15;
    private static final ItemTemplate CURSE = new ItemTemplate(8169, "Transformation Bouftou", 27,
            ItemSuperType.MUTATION, 1, 0, 1, List.of(ItemEffect.fixed(ItemUse.REMAINING_FIGHTS, 3)));
    private static final ItemTemplate ROSINESS = new ItemTemplate(MonsterCurses.ROSINESS, "Malédiction du Ballotin", 27,
            ItemSuperType.MUTATION, 1, 0, 1, List.of(ItemEffect.fixed(ItemUse.REMAINING_FIGHTS, BLUSH_FIGHTS),
            ItemEffect.fixed(176, 40)));
    private static final ItemTemplate PUMPKIN = new ItemTemplate(MonsterCurses.PROTECTIVE_HAT, "Tête de Citwouille", 16,
            ItemSuperType.HAT, 1, 1, 1, List.of());
    private static final ItemTemplate MASK = new ItemTemplate(13106, "Masque de Bouftou", 16, ItemSuperType.HAT, 1, 0,
            1000, List.of());
    private static final ItemTemplate GIFT = new ItemTemplate(8168, "Cadeau d'Halouine", 89, ItemSuperType.CONSUMABLE,
            1, 1, 1, List.of());

    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(CURSE, ROSINESS, PUMPKIN, MASK, GIFT);
    private final InMemoryEvents repository = new InMemoryEvents().curse(CURSED_GOBBALL, CURSE.id())
            .curse(VALENTINE_GOBBALL, ROSINESS.id())
            .mask(new LuckyMask(MASK.id(), WorldEvent.HALLOWEEN, GIFT.id(), 1));
    private final WorldEvents events = new WorldEvents(Map.of(WorldEvent.HALLOWEEN, new EventSchedule(
            EventSchedule.Mode.ON, new EventSeason(MonthDay.of(10, 20), MonthDay.of(11, 3)))), clock,
            new ManualFightScheduler());
    private final Boosts boosts = new Boosts(inventories);
    private final LuckyMasks masks = new LuckyMasks(events, repository, inventories,
            new Gifts(templates, inventories, new SplittableRandom(1)), presence, new SplittableRandom(1));
    private final MonsterCurses curses;
    private final RecordingConnection connection = new RecordingConnection();
    private final CharacterId player;

    HalloweenGearTest() {
        InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
        monsters.saveMonsters(List.of(new MonsterTemplate(CURSED_GOBBALL, "Bouftou d'Halouine", GOBBALL_GFX,
                MonsterTemplate.DEFAULT_COLORS, List.of(5)), new MonsterTemplate(VALENTINE_GOBBALL,
                "Ballotin le Bouftou", 1663, MonsterTemplate.DEFAULT_COLORS, List.of(5))));
        curses = new MonsterCurses(repository, monsters, inventories, templates, presence);
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Maudit"),
                Breed.IOP, Gender.MALE, new Level(30), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100)));
        player = character.id();
        presence.place(new OnlinePlayer(character, Orientation.DEFAULT, connection));
    }

    /** Un combat gagné, dans l'ordre où le serveur prévient chacun. */
    private void win(int monsterId) {
        curses.defeated(player, Map.of(monsterId, 1));
        masks.defeated(player, Map.of(monsterId, 1));
        boosts.fightFought(player);
        masks.fightFought(player);
        curses.backFromFight(player);
    }

    private void wear(ItemTemplate template, ItemEffect... effects) {
        inventories.give(player, template, 1, List.of(effects));
        Item item = owned(template).orElseThrow();
        inventories.apply(player, inventories.of(player),
                List.of(new InventoryChange.Moved(item.id(), Optional.of(EquipmentSlot.HAT))));
    }

    private Optional<Item> owned(ItemTemplate template) {
        return inventories.of(player).items().stream().filter(item -> item.template().id() == template.id()).findFirst();
    }

    private Appearance look() {
        return presence.find(player).orElseThrow().appearance();
    }

    private List<String> told() {
        return connection.received().stream().filter(ChatNotification.Information.class::isInstance)
                .map(ChatNotification.Information.class::cast).map(ChatNotification.Information::text).toList();
    }

    @Test
    void theVictorOfACursedMonsterTakesItsLookForThreeFights() {
        win(CURSED_GOBBALL);

        assertThat(look().morph()).hasValue(GOBBALL_GFX);
        assertThat(curses.isCursed(player)).isTrue();
        assertThat(owned(CURSE).orElseThrow().effects())
                .as("the fight that gave it does not count").isEqualTo(CURSE.effects());
        assertThat(curses.appearanceOf(player, Appearance.NORMAL)).as("back in the game").isEqualTo(look());

        win(CURSED_GOBBALL);
        win(1);
        assertThat(look().morph()).hasValue(GOBBALL_GFX);
        win(1);
        assertThat(look()).isEqualTo(Appearance.NORMAL);
        assertThat(curses.isCursed(player)).isFalse();
        assertThat(curses.appearanceOf(player, Appearance.NORMAL)).isEqualTo(Appearance.NORMAL);
    }

    @Test
    void thePumpkinHeadProtects() {
        wear(PUMPKIN);
        win(CURSED_GOBBALL);

        assertThat(curses.isCursed(player)).isFalse();
        assertThat(look()).isEqualTo(Appearance.NORMAL);
    }

    @Test
    void beatingAnotherPlayerLiftsTheCurse() {
        win(CURSED_GOBBALL);
        curses.duelWon(player);
        curses.backFromFight(player);

        assertThat(look()).isEqualTo(Appearance.NORMAL);
        assertThat(owned(CURSE)).isEmpty();
    }

    /** EMU129-355 : la rosissure de la Sain Ballotin. */
    @Test
    void theRosinessOfValentineLastsItsFights() {
        wear(PUMPKIN);
        win(VALENTINE_GOBBALL);

        Appearance pink = look();
        assertThat(pink.morph()).as("keeps its own look").isEmpty();
        assertThat(pink.isBlushing()).isTrue();
        assertThat(curses.appearanceOf(player, Appearance.NORMAL)).as("back in game").isEqualTo(pink);
        assertThat(inventories.of(player).equipmentStats().get(Stat.PROSPECTION)).isEqualTo(40);
        assertThat(curses.mayAttack(player, MonsterCurses.JACK_O_LANTERN)).as("no curse of Halloween").isFalse();

        curses.duelWon(player);
        for (int fight = 1; fight < BLUSH_FIGHTS; fight++) {
            win(1);
            assertThat(look()).as("after fight " + fight).isEqualTo(pink);
        }
        win(1);
        assertThat(look()).isEqualTo(Appearance.NORMAL);
        assertThat(owned(ROSINESS)).isEmpty();
    }

    @Test
    void jackOnlyFacesTheCursed() {
        assertThat(curses.mayAttack(player, CURSED_GOBBALL)).isTrue();
        assertThat(curses.mayAttack(player, MonsterCurses.JACK_O_LANTERN)).isFalse();
        curses.ignored(player, CURSED_GOBBALL);
        assertThat(told()).isEmpty();
        curses.ignored(player, MonsterCurses.JACK_O_LANTERN);
        assertThat(told()).singleElement().asString().contains("même pas un regard");

        win(CURSED_GOBBALL);
        assertThat(curses.mayAttack(player, MonsterCurses.JACK_O_LANTERN)).isTrue();
    }

    @Test
    void aMaskAttractsAGiftAndWearsOut() {
        wear(PUMPKIN, ItemEffect.fixed(Item.APPEARANCE_EFFECT, MASK.id()),
                new ItemEffect(Item.COSMETIC_RESISTANCE_EFFECT, 2, 30));

        win(1);
        assertThat(owned(GIFT)).isPresent();
        assertThat(owned(PUMPKIN).orElseThrow().cosmeticResistance())
                .contains(new ItemEffect(Item.COSMETIC_RESISTANCE_EFFECT, 1, 30));
        assertThat(told()).containsExactly("Votre masque a attiré un présent : Cadeau d'Halouine.");

        win(1);
        assertThat(owned(PUMPKIN).orElseThrow().effects()).isEmpty();
        assertThat(told()).last().isEqualTo("Trop usé, votre masque se désagrège.");
        win(1);
        assertThat(owned(GIFT).orElseThrow().quantity()).as("without mask, no gift").isEqualTo(2);
    }

    @Test
    void aMaskAttractsNothingOutsideItsEvent() {
        wear(PUMPKIN, ItemEffect.fixed(Item.APPEARANCE_EFFECT, MASK.id()));
        events.choose(WorldEvent.HALLOWEEN, EventSchedule.Mode.OFF);
        win(1);

        assertThat(owned(GIFT)).isEmpty();
    }
}
