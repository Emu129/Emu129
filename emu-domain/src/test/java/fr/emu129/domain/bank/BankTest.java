package fr.emu129.domain.bank;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

class BankTest {

    private static final ItemTemplate BREAD = new ItemTemplate(468, "Pain", 33, ItemSuperType.FOOD, 1, 1, 15,
            List.of());
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe", 16, ItemSuperType.HAT, 1, 5, 1000,
            List.of());

    @Test
    void eachDifferentStoredItemCostsOneKama() {
        assertThat(Bank.EMPTY.openingCost()).isZero();
        Bank bank = new Bank(new Inventory(List.of(
                new Item(new ItemId(1), BREAD, 250, Optional.empty(), List.of()),
                new Item(new ItemId(2), HAT, 1, Optional.empty(), List.of()))), new Kamas(10_000));

        assertThat(bank.openingCost()).isEqualTo(2);
    }

    @Test
    void nothingIsWornInABank() {
        Inventory worn = new Inventory(List.of(new Item(new ItemId(1), HAT, 1, Optional.of(EquipmentSlot.HAT),
                List.of())));

        assertThatThrownBy(() -> new Bank(worn, Kamas.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }
}
