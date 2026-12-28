package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/** Un raccourci d'objet tient dans la barre, et suit l'objet qu'il désigne. */
class ItemShortcutTest {

    private static final ItemTemplate BREAD = new ItemTemplate(2025, "Pain", 33, ItemSuperType.FOOD, 1, 1, 10,
            List.of());

    @Test
    void theBarHasTwentyEightPlaces() {
        assertThat(ItemShortcut.isPosition(1)).isTrue();
        assertThat(ItemShortcut.isPosition(28)).isTrue();
        assertThat(ItemShortcut.isPosition(0)).isFalse();
        assertThat(ItemShortcut.isPosition(29)).isFalse();
        assertThatThrownBy(() -> new ItemShortcut(0, 2025, List.of())).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("0");
        assertThatThrownBy(() -> new ItemShortcut(29, 2025, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aShortcutPointsToTheItemAndMovesAlongTheBar() {
        Item bread = new Item(new ItemId(4), BREAD, 3, Optional.empty(), List.of());

        ItemShortcut shortcut = ItemShortcut.to(bread, 5);

        assertThat(shortcut).isEqualTo(new ItemShortcut(5, 2025, bread.effects()));
        assertThat(shortcut.at(9)).isEqualTo(new ItemShortcut(9, 2025, bread.effects()));
        assertThatThrownBy(() -> shortcut.at(30)).isInstanceOf(IllegalArgumentException.class);
    }
}
