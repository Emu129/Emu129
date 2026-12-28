package fr.emu129.application.service.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Incarnation;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Un Tourmenteur prête son allure et ses sorts à celui qui le porte. */
class IncarnationsTest {

    private static final ItemTemplate CLOUD = weapon(9548);
    private static final ItemTemplate FLAME = weapon(9545);
    private static final int CLOUD_GFX = 1701;
    private static final Spellbook OWN_SPELLS = new Spellbook(List.of(new SpellSlot(141, 3, 1)));

    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final InMemoryInventoryRepository repository = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(repository, characters, presence, new FixedExperience(),
            new Lives(characters, presence, clock));
    private final InMemorySpellbookRepository spellbooks = new InMemorySpellbookRepository();
    private final ExperienceTable experience = ExperienceTable.of(Map.of(1, 0L, 2, 100L));
    private final Incarnations incarnations = new Incarnations(() -> List.of(
            new Incarnation(CLOUD.id(), CLOUD_GFX, List.of(1288), experience),
            new Incarnation(FLAME.id(), 1704, List.of(1292), experience)), inventories, presence, spellbooks, clock);
    private final RecordingConnection connection = new RecordingConnection();
    private final List<CharacterId> dismounted = new ArrayList<>();
    private final CharacterId player;

    IncarnationsTest() {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Porteur"),
                Breed.IOP, Gender.MALE, new Level(30), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100)));
        player = character.id();
        presence.place(new OnlinePlayer(character, Orientation.DEFAULT, connection));
        spellbooks.save(player, OWN_SPELLS);
        inventories.onGearChanged(incarnations::gearChanged);
        incarnations.dismountWith(dismounted::add);
        inventories.give(player, CLOUD, 1, List.of(ItemEffect.fixed(125, 30)));
        inventories.give(player, FLAME, 1, List.of(ItemEffect.fixed(125, 30)));
        connection.received().clear();
    }

    private static ItemTemplate weapon(int id) {
        return new ItemTemplate(id, "Tourmenteur", 114, ItemSuperType.WEAPON, 30, 10, 1,
                List.of(new ItemEffect(125, 1, 50)));
    }

    private Item owned(ItemTemplate template) {
        return inventories.of(player).items().stream().filter(item -> item.template().id() == template.id())
                .findFirst().orElseThrow();
    }

    private void move(ItemTemplate template, Optional<EquipmentSlot> slot) {
        ItemId id = owned(template).id();
        inventories.apply(player, inventories.of(player), List.of(new InventoryChange.Moved(id, slot)));
    }

    private Appearance look() {
        return presence.find(player).orElseThrow().appearance();
    }

    private List<Spellbook> shownSpells() {
        return connection.received().stream().filter(CharacterNotification.SpellsChanged.class::isInstance)
                .map(CharacterNotification.SpellsChanged.class::cast).map(CharacterNotification.SpellsChanged::spellbook)
                .toList();
    }

    @Test
    void wearingTheWeaponGivesItsLookAndItsSpellsUntilItIsTakenOff() {
        move(CLOUD, Optional.of(EquipmentSlot.WEAPON));

        assertThat(look().morph()).hasValue(CLOUD_GFX);
        assertThat(look()).isEqualTo(incarnations.appearanceOf(player));
        assertThat(look().morphedInto(9_900, Appearance.End.STEP)).as("a potion changes nothing").isEqualTo(look());
        assertThat(look().afterFight()).as("a fight changes nothing").isEqualTo(look());
        assertThat(dismounted).containsExactly(player);
        assertThat(incarnations.isIncarnated(player)).isTrue();
        assertThat(incarnations.fightingSpellbooks().load(player).slots())
                .containsExactly(new SpellSlot(1288, 1, 1));
        assertThat(owned(CLOUD).effects()).contains(ItemEffect.fixed(125, 1),
                ItemEffect.fixed(Incarnation.LEVEL_EFFECT, 1));

        move(CLOUD, Optional.empty());

        assertThat(look()).isEqualTo(Appearance.NORMAL).isEqualTo(incarnations.appearanceOf(player));
        assertThat(incarnations.fightingSpellbooks().load(player)).isEqualTo(OWN_SPELLS);
        assertThat(shownSpells()).containsExactly(new Spellbook(List.of(new SpellSlot(1288, 1, 1))), OWN_SPELLS);
    }

    @Test
    void aMinuteOfRestSeparatesTwoIncarnations() {
        move(CLOUD, Optional.of(EquipmentSlot.WEAPON));
        move(CLOUD, Optional.empty());

        move(FLAME, Optional.of(EquipmentSlot.WEAPON));

        assertThat(connection.received()).hasAtLeastOneElementOfType(CharacterNotification.IncarnationTooSoon.class);
        assertThat(owned(FLAME).isEquipped()).isFalse();
        assertThat(look()).isEqualTo(Appearance.NORMAL);

        clock.advance(Incarnations.REST);
        move(FLAME, Optional.of(EquipmentSlot.WEAPON));

        assertThat(look().morph()).hasValue(1704);
    }

    @Test
    void theWeaponTakesTheExperienceOfTheFights() {
        assertThat(incarnations.absorb(player, 100)).as("not incarnated").isFalse();
        move(CLOUD, Optional.of(EquipmentSlot.WEAPON));

        assertThat(incarnations.absorb(player, 100)).isTrue();

        assertThat(Incarnation.experienceOf(owned(CLOUD))).isEqualTo(100);
        assertThat(owned(CLOUD).effects()).contains(ItemEffect.fixed(Incarnation.LEVEL_EFFECT, 2));
        assertThat(presence.find(player).orElseThrow().character().progress().experience()).isZero();
    }
}
