package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import fr.emu129.domain.npc.NpcTemplate;

/** Un habitant de la Tour des défis, tel que tower_npcs.csv le décrit. */
final class TowerInhabitant {

    static final String KIRDOR = "Kirdor";
    static final int KIRDOR_GFX = 9090;
    private static final int KIRDOR_ARTWORK = 1076;
    private static final List<Integer> KIRDOR_COLORS = List.of(0x88B8A8, NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR);
    private static final List<Integer> OWN_COLORS =
            List.of(NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR);
    private static final int OWN_ARTWORK = 0;

    private TowerInhabitant() {
    }

    static NpcTemplate of(Map<String, String> row) {
        List<Integer> colors = row.get("colors").isEmpty() ? OWN_COLORS
                : Stream.of(row.get("colors").split(",")).map(Integer::valueOf).toList();
        return npc(number(row, "id"), row.get("name"), number(row, "gfx"), colors,
                row.get("artwork").isEmpty() ? OWN_ARTWORK : number(row, "artwork"), number(row, "question"));
    }

    /** Le gobelin de Mord, qui attend à chaque étage avec d'autres mots. */
    static NpcTemplate kirdor(int id, int question) {
        return npc(id, KIRDOR, KIRDOR_GFX, KIRDOR_COLORS, KIRDOR_ARTWORK, question);
    }

    private static NpcTemplate npc(int id, String name, int gfx, List<Integer> colors, int artwork, int question) {
        return new NpcTemplate(id, name, gfx, 100, 100, 0, colors.get(0), colors.get(1), colors.get(2), "",
                NpcTemplate.NO_EXTRA_CLIP, artwork, question);
    }

    private static int number(Map<String, String> row, String column) {
        return Integer.parseInt(row.get(column));
    }
}
