package fr.emu129.domain.item;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KeyringTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 24);
    private static final int GOBBALL_KEY = 1568;
    private static final int SMITH_KEY = 1569;
    private static final ItemTemplate KEYRING = new ItemTemplate(Keyring.TEMPLATE_ID, "Trousseau de clefs", 24,
            ItemSuperType.QUEST, 1, 0, 0, List.of(ItemEffect.fixed(Keyring.KEY_EFFECT, GOBBALL_KEY),
            ItemEffect.fixed(Keyring.KEY_EFFECT, SMITH_KEY)));

    @Test
    void aUsedKeyLeavesTheKeyringUntilTheNextDay() {
        Inventory inventory = holding(KEYRING.effects());

        InventoryChange.EffectsChanged used =
                (InventoryChange.EffectsChanged) Keyring.use(inventory, GOBBALL_KEY, TODAY).orElseThrow();
        Inventory after = holding(used.effects());

        assertThat(Keyring.holds(after, GOBBALL_KEY, TODAY)).isFalse();
        assertThat(Keyring.use(after, GOBBALL_KEY, TODAY)).isEmpty();
        assertThat(Keyring.holds(after, SMITH_KEY, TODAY)).isTrue();
        assertThat(Keyring.recharge(after, TODAY)).isEmpty();

        assertThat(Keyring.holds(after, GOBBALL_KEY, TODAY.plusDays(1))).isTrue();
        assertThat(Keyring.recharge(after, TODAY.plusDays(1)))
                .containsExactly(new InventoryChange.EffectsChanged(new ItemId(1), KEYRING.effects()));
    }

    @Test
    void aSecondKeyOfTheSameDayDoesNotBringTheFirstBack() {
        Inventory once = holding(((InventoryChange.EffectsChanged) Keyring.use(holding(KEYRING.effects()),
                GOBBALL_KEY, TODAY).orElseThrow()).effects());
        Inventory twice = holding(((InventoryChange.EffectsChanged) Keyring.use(once, SMITH_KEY, TODAY)
                .orElseThrow()).effects());

        assertThat(Keyring.holds(twice, GOBBALL_KEY, TODAY)).isFalse();
        assertThat(Keyring.holds(twice, SMITH_KEY, TODAY)).isFalse();
    }

    @Test
    void aBagWithoutKeyringHoldsNoKey() {
        assertThat(Keyring.holds(Inventory.EMPTY, GOBBALL_KEY, TODAY)).isFalse();
    }

    private static Inventory holding(List<ItemEffect> effects) {
        return new Inventory(List.of(new Item(new ItemId(1), KEYRING, 1, Optional.empty(), effects)));
    }
}
