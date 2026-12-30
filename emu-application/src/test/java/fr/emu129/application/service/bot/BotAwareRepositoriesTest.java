package fr.emu129.application.service.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryBots;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemorySpellbookRepository;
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
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.world.MapPosition;

/** Un bot se lit comme un joueur, et sa sauvegarde reste à part de la leur. */
class BotAwareRepositoriesTest {

    private static final MapPosition HOME = new MapPosition(7411, 311);

    private final InMemoryBots saved = new InMemoryBots();
    private final BotRoster roster = new BotRoster(saved);
    private final InMemoryCharacterRepository players = new InMemoryCharacterRepository();
    private final BotAwareCharacterRepository characters = new BotAwareCharacterRepository(players, roster);
    private final InMemoryInventoryRepository playerItems = new InMemoryInventoryRepository();
    private final BotAwareInventoryRepository inventories = new BotAwareInventoryRepository(playerItems, roster);
    private final BotAwareSpellbookRepository spellbooks = new BotAwareSpellbookRepository(
            new InMemorySpellbookRepository(), roster);
    private final PlayerCharacter player = characters.add(draft("Vivant", 1));
    private final CharacterId bot = roster.newCharacterId();

    BotAwareRepositoriesTest() {
        roster.add(new BotProfile(draft("Automate", bot.value()).withId(bot), Inventory.EMPTY, Spellbook.EMPTY));
    }

    private static CharacterDraft draft(String name, long account) {
        return new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP, Gender.MALE, new Level(3),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, HOME);
    }

    @Test
    void botsAreFoundAmongThePlayers() {
        assertThat(characters.findByName("automate").map(PlayerCharacter::id)).contains(bot);
        assertThat(characters.existsByName(new CharacterName("Automate"))).isTrue();
        assertThat(characters.findByAccount(new AccountId(bot.value()))).as("no client can choose one").isEmpty();
        assertThat(players.findByName("Automate")).isEmpty();
        roster.forgetEveryone();
        assertThat(characters.findById(bot)).isEmpty();
    }

    @Test
    void whatTheyGainIsSavedAtOnceButTheirStepsAreNot() {
        characters.updateKamas(bot, new Kamas(50));
        characters.updateLifeLost(bot, 4);
        characters.updatePosition(bot, new MapPosition(1, 2));
        PlayerCharacter changed = characters.findById(bot).orElseThrow();
        assertThat(changed.kamas().amount()).isEqualTo(50);
        assertThat(changed.lifeLost()).isEqualTo(4);
        assertThat(changed.position()).isEqualTo(new MapPosition(1, 2));

        PlayerCharacter kept = saved.findAll().getFirst().character();
        assertThat(kept.kamas().amount()).isEqualTo(50);
        assertThat(kept.position()).isEqualTo(HOME);
        roster.save(bot);
        assertThat(saved.findAll().getFirst().character()).isEqualTo(changed);

        characters.updateKamas(player.id(), new Kamas(7));
        assertThat(players.findById(player.id()).orElseThrow().kamas().amount()).isEqualTo(7);

        spellbooks.save(bot, new Spellbook(List.of(new SpellSlot(1, 1, 1))));
        assertThat(spellbooks.load(bot).slots()).hasSize(1);
        assertThat(spellbooks.load(player.id()).slots()).isEmpty();
    }

    @Test
    void theirBagIsTheirOwn() {
        ItemDraft hat = new ItemDraft(new ItemTemplate(10, "Coiffe", 16, ItemSuperType.HAT, 1, 1, 1, List.of()), 1,
                Optional.empty(), List.of());
        Item worn = inventories.add(bot, hat);
        Item real = inventories.add(player.id(), hat);
        inventories.move(worn.id(), Optional.of(EquipmentSlot.HAT));
        assertThat(inventories.load(bot).equippedIn(EquipmentSlot.HAT)).isPresent();
        inventories.move(worn.id(), Optional.empty());
        inventories.updateQuantity(worn.id(), 3);
        assertThat(inventories.load(bot).items().getFirst().quantity()).isEqualTo(3);
        assertThat(new BotRoster(saved).find(bot).orElseThrow().inventory().items()).as("after a restart")
                .isEqualTo(inventories.load(bot).items());
        assertThat(new BotRoster(saved).newItemId().value()).isGreaterThan(worn.id().value());
        inventories.delete(worn.id());
        assertThat(saved.findAll().getFirst().inventory().items()).isEmpty();
        assertThat(inventories.load(bot).items()).isEmpty();
        assertThat(playerItems.load(bot).items()).isEmpty();
        assertThat(playerItems.load(player.id()).find(real.id())).isPresent();
    }
}
