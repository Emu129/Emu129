package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.LivingItem;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.world.ReadableDocument;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/** Les objets de la saison déjà en jeu : ceux qui ont un dessin dans item_looks.csv, et les clés des étages ouverts. */
final class SeasonItems {

    /** Ce que rapporte chaque étage fini. */
    static final int TEMPOTON = 20505;
    /** Les gains de la tour se comptent par milliers : un seul pod chacun, et plus personne ne marche. */
    private static final int WEIGHT = 0;
    private static final int KEY_TYPE = 84;
    private static final int DOFUS_TYPE = 23;
    private static final int KEY_GFX = 226;
    /** La date des livres de la saison, dans data/docs du client. */
    private static final String DOCUMENTS_VERSION = "2612300000";
    private static final int RALLY_DISTANCE = 50;
    /** En secondes. */
    private static final int RALLY_DELAY = 300;

    private final List<Look> looks;

    private SeasonItems(List<Look> looks) {
        this.looks = List.copyOf(looks);
    }

    static SeasonItems read(List<TowerFloor> floors) {
        Map<String, Map<String, String>> known = SeasonTable.read(SeasonItems.class, "season_items.csv").stream()
                .collect(Collectors.toMap(row -> row.get("id"), row -> row));
        LostPages pages = new LostPages(SpellScrolls.read());
        Stream<Look> written = SeasonTable.read(SeasonItems.class, "item_looks.csv").stream().map(row -> {
            Map<String, String> item = known.get(row.get("item"));
            return new Look(Integer.parseInt(row.get("item")), item.get("name"), Integer.parseInt(row.get("type")),
                    Integer.parseInt(row.get("gfx")), row.get("description"),
                    effects(row.get("effects")), uses(item, pages), Drop.parse(row.get("drop")));
        });
        Stream<Look> keys = floors.stream().map(floor -> new Look(floor.id(), "Clé de l'étage " + floor.number(), KEY_TYPE,
                KEY_GFX, "Kirdor, dans le hall de la Tour des Défis, l'échange contre l'accès à l'étage « "
                + floor.name() + " ».", List.of(), List.of(), Optional.empty()));
        return new SeasonItems(Stream.concat(written, keys).toList());
    }

    private static List<ItemEffect> effects(String written) {
        return pairs(written).map(pair -> {
            String[] range = pair[1].split("-");
            return new ItemEffect(Integer.parseInt(pair[0]), Integer.parseInt(range[0]),
                    Integer.parseInt(range[range.length - 1]), "");
        }).toList();
    }

    private static List<UseAction> uses(Map<String, String> item, LostPages pages) {
        return switch (item.get("kind")) {
            case "page" -> List.of(pages.read(Integer.parseInt(item.get("id"))));
            case "teleport" -> List.of(new UseAction.Teleport(ChallengeTower.ENTRANCE.mapId(),
                    ChallengeTower.ENTRANCE.cellId(),
                    true));
            case "purse" -> TowerFloor.pairs(item.get("effects")).<UseAction>map(gift ->
                    new UseAction.GiveItem(gift[0], gift[1])).toList();
            case "document" -> List.of(new UseAction.ReadDocument(new ReadableDocument(Integer.parseInt(item.get("id")),
                    DOCUMENTS_VERSION, OptionalInt.empty())));
            case "rally" -> List.of(new UseAction.RallyParty(RALLY_DISTANCE, RALLY_DELAY));
            default -> List.of();
        };
    }

    private static Stream<String[]> pairs(String written) {
        return Arrays.stream(written.split(",")).filter(pair -> !pair.isEmpty()).map(pair -> pair.split(":"));
    }

    /** Ceux que tous les monstres peuvent laisser, au taux du serveur. */
    void drop(PluginMonsters monsters, PluginSettings settings) {
        looks.forEach(look -> look.drop().ifPresent(drop -> monsters.addDropToAll(new MonsterLoot.Drop(look.id(),
                settings.decimal(drop.setting() + "-drop", drop.percent()), 0, 0, drop.condition(), Set.of()))));
    }

    void install(PluginWorld world) {
        looks.forEach(look -> world.addItem(new ItemTemplate(look.id(), look.name(), look.type(),
                look.superType(), 1, WEIGHT, 0, look.effects()),
                look.uses()));
    }

    /** Leurs textes, au format de ceux du jeu. */
    String texts() {
        return looks.stream().filter(look -> !look.description().isEmpty())
                .map(look -> ("I.u[%d] = {n: \"%s\", t: %d, d: \"%s\", ep: 0, g: %d, l: 1, wd: true, "
                + "fm: true, w: %d%s, p: 0};%n")
                .formatted(look.id(), look.name(), look.type(), look.description(), look.gfx(), WEIGHT,
                        look.usable() ? ", u: true" : "")).collect(Collectors.joining());
    }

    private record Look(int id, String name, int type, int gfx, String description, List<ItemEffect> effects,
                        List<UseAction> uses, Optional<Drop> drop) {

        /** Une friandise n'a que des effets : le jeu sait déjà la manger. */
        private boolean usable() {
            return type != DOFUS_TYPE && !living() && (!uses.isEmpty() || !effects.isEmpty());
        }

        /** Un vestige : il s'associe à un équipement et s'en nourrit. */
        private boolean living() {
            return type == LivingItem.LIVING_ITEM_TYPE;
        }

        private ItemSuperType superType() {
            if (living()) {
                return ItemSuperType.LIVING_ITEM;
            }
            return type == DOFUS_TYPE ? ItemSuperType.DOFUS : usable() ? ItemSuperType.CONSUMABLE : ItemSuperType.RESOURCE;
        }
    }

    private record Drop(String setting, double percent, DropCondition condition) {

        private static Optional<Drop> parse(String written) {
            return pairs(written).findFirst().map(pair -> new Drop(pair[0], Double.parseDouble(pair[1]),
                    pair.length > 2 ? new DropCondition.FirstCopy() : new DropCondition.None()));
        }
    }
}
