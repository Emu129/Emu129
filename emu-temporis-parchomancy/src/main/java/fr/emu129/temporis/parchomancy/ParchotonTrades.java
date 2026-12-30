package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcTokenSale;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Les Parchotons : le Parcheminier en donne contre des parchemins, à sa table de troc, et les marchands de la tour en
 * demandent. Le serveur règle chaque nombre.
 */
final class ParchotonTrades {

    static final int PARCHOTON = 20504;
    private static final int RECYCLER = 20507;
    /** Les marchands, par leur nom dans parchotons.csv. */
    private static final Map<String, Integer> SELLERS = Map.of("cleo", 20508, "ellie", 20509, "olli", 20510);

    private final SpellScrolls scrolls;
    private final Map<String, List<Map<String, String>>> rows = SeasonTable.read(ParchotonTrades.class, "parchotons.csv")
            .stream().collect(Collectors.groupingBy(row -> row.get("kind")));

    ParchotonTrades(SpellScrolls scrolls) {
        this.scrolls = scrolls;
    }

    void install(PluginWorld world, PluginSettings settings) {
        world.addBarters(RECYCLER, rows.get("recycle").stream().filter(row -> parchotons(row, settings) > 0)
                .flatMap(row -> scrolls.ofRarity(row.get("subject")).stream()
                        .map(scroll -> new NpcBarter(PARCHOTON, parchotons(row, settings), Map.of(scroll, 1)))).toList());
        SELLERS.forEach((name, npc) -> world.addTokenSales(npc, rows.get(name).stream()
                .map(row -> new NpcTokenSale(Integer.parseInt(row.get("subject")), PARCHOTON,
                        Math.max(1, parchotons(row, settings)), after(row.get("after")))).toList()));
    }

    /** Certains objets n'arrivent à l'étal qu'une fois un étage fini. */
    private static ItemConditions after(String floor) {
        return floor.isEmpty() ? ItemConditions.NONE
                : ItemConditions.parse("Qf=" + TowerFloor.idOf(Integer.parseInt(floor)));
    }

    private static int parchotons(Map<String, String> row, PluginSettings settings) {
        return Math.max(0, settings.integer(row.get("setting"), Integer.parseInt(row.get("parchotons"))));
    }
}
