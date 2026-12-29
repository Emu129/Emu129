package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/** Les objets de la saison déjà en jeu : ceux qui ont un dessin dans item_looks.csv, et les clés des étages ouverts. */
final class SeasonItems {

    private static final int KEY_TYPE = 84;
    private static final int KEY_GFX = 226;

    private final List<Look> looks;

    private SeasonItems(List<Look> looks) {
        this.looks = List.copyOf(looks);
    }

    static SeasonItems read(List<TowerFloor> floors) {
        Map<String, Map<String, String>> known = SeasonTable.read(SeasonItems.class, "season_items.csv").stream()
                .collect(Collectors.toMap(row -> row.get("id"), row -> row));
        Stream<Look> written = SeasonTable.read(SeasonItems.class, "item_looks.csv").stream().map(row -> {
            Map<String, String> item = known.get(row.get("item"));
            return new Look(Integer.parseInt(row.get("item")), item.get("name"), Integer.parseInt(row.get("type")),
                    Integer.parseInt(row.get("gfx")), row.get("description"),
                    item.get("kind").equals("teleport") ? List.of(new UseAction.Teleport(
                            ChallengeTower.HALL.mapId(), ChallengeTower.HALL.cellId(), true)) : List.of());
        });
        Stream<Look> keys = floors.stream().map(floor -> new Look(floor.id(), "Clé de l'étage " + floor.number(), KEY_TYPE,
                KEY_GFX, "Le Maître des Clés de la Tour des défis l'échange contre l'accès à l'étage « "
                + floor.name() + " ».", List.of()));
        return new SeasonItems(Stream.concat(written, keys).toList());
    }

    void install(PluginWorld world) {
        looks.forEach(look -> world.addItem(new ItemTemplate(look.id(), look.name(), look.type(),
                look.uses().isEmpty() ? ItemSuperType.RESOURCE : ItemSuperType.CONSUMABLE, 1, 1, 0, List.of()),
                look.uses()));
    }

    /** Leurs textes, au format de ceux du jeu. */
    String texts() {
        return looks.stream().map(look -> ("I.u[%d] = {n: \"%s\", t: %d, d: \"%s\", ep: 0, g: %d, l: 1, wd: true, "
                + "fm: true, w: 1%s, p: 0};%n")
                .formatted(look.id(), look.name(), look.type(), look.description(), look.gfx(),
                        look.uses().isEmpty() ? "" : ", u: true")).collect(Collectors.joining());
    }

    private record Look(int id, String name, int type, int gfx, String description, List<UseAction> uses) {
    }
}
