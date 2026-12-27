package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

class ItemStatisticsTextTest {

    @Test
    void writesTheEffectRangesOfEachTemplate() {
        ItemTemplate amulet = new ItemTemplate(39, "Petite Amulette du Hibou", 1, ItemSuperType.AMULET, 1, 4, 100,
                List.of(ItemEffect.fixed(126, 2), new ItemEffect(125, 1, 10)));
        ItemTemplate plain = new ItemTemplate(40, "Laine", 1, ItemSuperType.AMULET, 1, 1, 1, List.of());

        assertThat(ItemStatisticsText.write(List.of(amulet, plain)))
                .isEqualTo("ISTA = new Object();\nISTA[39] = \"7e#2#0#0#0d0+2,7d#1#a#0#1d10+0\";\nISTB = new Object();\n");
    }

    @Test
    void writesTheBonusesOfEachSetOnce() {
        ItemSet set = new ItemSet(5, "Panoplie", List.of(39, 40), Map.of(2, List.of(ItemEffect.fixed(126, 5)),
                3, List.of(ItemEffect.fixed(126, 10))));
        ItemTemplate amulet = new ItemTemplate(39, "Amulette", 1, ItemSuperType.AMULET, 1, 4, 100, List.of())
                .inSet(set);
        ItemTemplate ring = new ItemTemplate(40, "Autre", 1, ItemSuperType.AMULET, 1, 4, 100, List.of()).inSet(set);

        assertThat(ItemStatisticsText.write(List.of(amulet, ring))).isEqualTo("ISTA = new Object();\n"
                + "ISTB = new Object();\nISTB[5] = {e2: \"7e#5#0#0#0d0+5\", e3: \"7e#a#0#0#0d0+10\"};\n");
    }
}
