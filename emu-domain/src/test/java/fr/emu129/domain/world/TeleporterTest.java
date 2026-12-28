package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

/** Un passage qui demande parfois des objets pour s'ouvrir. */
class TeleporterTest {

    private static final MapPosition HERE = new MapPosition(7411, 300);
    private static final MapPosition THERE = new MapPosition(7412, 20);
    private static final ItemTemplate KEY = new ItemTemplate(1568, "Clef", 84, ItemSuperType.RESOURCE, 1, 1, 1,
            List.of());
    private static final ItemTemplate WOOD = new ItemTemplate(303, "Bois", 38, ItemSuperType.RESOURCE, 1, 1, 1,
            List.of());

    private static Inventory carrying(ItemTemplate template, int quantity) {
        return new Inventory(List.of(new Item(new ItemId(template.id()), template, quantity, Optional.empty(),
                List.of())));
    }

    @Test
    void aFreePassageOpensToEveryone() {
        Teleporter free = new Teleporter(HERE, THERE);

        assertThat(free.tolls()).isEmpty();
        assertThat(free.opensTo(Inventory.EMPTY)).isTrue();
        assertThat(free.describeTolls()).isEmpty();
    }

    @Test
    void aTollNeedsEveryObjectInFullQuantity() {
        Teleporter guarded = new Teleporter(HERE, THERE, List.of(new Teleporter.Toll(1568, "Clef", 1, true),
                new Teleporter.Toll(303, "Bois", 2, false)));
        Inventory both = new Inventory(List.of(
                new Item(new ItemId(1), KEY, 1, Optional.empty(), List.of()),
                new Item(new ItemId(2), WOOD, 2, Optional.empty(), List.of())));
        Inventory shortOfWood = new Inventory(List.of(
                new Item(new ItemId(1), KEY, 1, Optional.empty(), List.of()),
                new Item(new ItemId(2), WOOD, 1, Optional.empty(), List.of())));

        assertThat(guarded.opensTo(both)).isTrue();
        assertThat(guarded.opensTo(shortOfWood)).isFalse();
        assertThat(guarded.opensTo(carrying(KEY, 1))).isFalse();
        assertThat(guarded.opensTo(Inventory.EMPTY)).isFalse();
        assertThat(guarded.describeTolls()).isEqualTo("1 Clef, 2 Bois");
    }

    @Test
    void aTollAsksForAtLeastOneObject() {
        assertThatThrownBy(() -> new Teleporter.Toll(1568, "Clef", 0, true))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("0");
        assertThat(new Teleporter.Toll(1568, "Clef", 1, true).quantity()).isEqualTo(1);
    }
}
