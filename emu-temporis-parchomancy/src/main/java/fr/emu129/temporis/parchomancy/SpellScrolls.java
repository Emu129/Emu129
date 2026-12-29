package fr.emu129.temporis.parchomancy;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.spell.Spell;
import fr.emu129.plugin.api.PluginContext;
import fr.emu129.temporis.common.SeasonProgress;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Les sorts que des parchemins apprennent, quelle que soit la classe. Le premier apprend le sort, chaque doublon le monte
 * d'un rang : le livre de sorts du personnage est sa collection, déjà dans la sauvegarde.
 */
final class SpellScrolls {

    /** Le parchemin d'un sort porte le numéro du sort plus celui-ci : 20600 à 20657. */
    static final int SCROLL_OFFSET = 400;
    /** Le type « Parchemin de sort » du jeu. */
    private static final int SCROLL_TYPE = 75;
    /** Le dessin de chaque rareté : quatre parchemins du client que le jeu n'utilise pas. */
    private static final Map<String, Integer> DRAWINGS = Map.of("common", 26, "rare", 27, "epic", 28,
            "legendary", 29);
    private static final Map<String, Integer> CATEGORIES = Map.of("common", 11, "rare", 12, "epic", 13,
            "legendary", 14);
    private static final Map<String, Integer> TYPES = Map.of("water", 1, "air", 2, "fire", 3, "earth", 4, "neutral", 5,
            "multi", 6, "boost", 7);
    private static final int FROM_MONSTERS = 1;
    private static final int FROM_ELSEWHERE = 3;
    private static final String LEGENDARY = "legendary";
    private static final String PAGE = "page";
    /** Les pages le donnent aussi, mais la collection avoue ne pas savoir d'où il vient. */
    private static final String UNKNOWN = "unknown";

    private final SpellSheets sheets = new SpellSheets();
    private final List<Scroll> scrolls;

    private SpellScrolls() {
        List<Map<String, String>> ranks = SeasonTable.read(SpellScrolls.class, "spell_ranks.csv");
        int highestRank = copies(ranks, "copies");
        int highestLegendaryRank = copies(ranks, "copies_legendary");
        scrolls = SeasonTable.read(SpellScrolls.class, "learnable_spells.csv").stream().map(row -> new Scroll(
                sheets.spell(row, Collections.nCopies(
                        row.get("rarity").equals(LEGENDARY) ? highestLegendaryRank : highestRank,
                        Integer.parseInt(row.get("level")))),
                Integer.parseInt(row.get("level")), row.get("rarity"), row.get("element"), row.get("origin")))
                .toList();
    }

    static SpellScrolls read() {
        return new SpellScrolls();
    }

    /**
     * Le plus haut rang que donnent les exemplaires lus. Chacun en donne un : le rang dit combien ont été lus, sans rien
     * d'autre à enregistrer.
     */
    private static int copies(List<Map<String, String>> ranks, String column) {
        List<Map<String, String>> given = ranks.stream().filter(row -> !row.get(column).isEmpty()).toList();
        if (given.stream().anyMatch(row -> !row.get(column).equals(row.get("rank")))) {
            throw new IllegalArgumentException("Each scroll must give one rank: " + given);
        }
        return given.size();
    }

    List<Spell> spells() {
        return scrolls.stream().map(Scroll::spell).toList();
    }

    /** La collection du joueur. */
    SeasonProgress.Gauge progress(Spellbook spellbook) {
        return new SeasonProgress.Gauge("TR2_PROGRESS_SPELLS",
                (int) spells().stream().filter(spell -> spellbook.find(spell.id()).isPresent()).count(), scrolls.size());
    }

    /** Les parchemins de cette rareté qui viennent des pages ; ceux des événements n'y sont pas. */
    List<Integer> hiddenInPages(String rarity) {
        return scrolls.stream().filter(scroll -> scroll.rarity().equals(rarity) && scroll.fromPages())
                .map(Scroll::itemId).toList();
    }

    /** Tous les parchemins de cette rareté, d'où qu'ils viennent. */
    List<Integer> ofRarity(String rarity) {
        return scrolls.stream().filter(scroll -> scroll.rarity().equals(rarity)).map(Scroll::itemId).toList();
    }

    void install(PluginContext context) {
        spells().forEach(context.spells()::add);
        scrolls.forEach(scroll -> context.world().addItem(scroll.item(),
                List.of(new UseAction.LearnSpell(scroll.spell().id(), scroll.spell().maxLevel()))));
    }

    /** Les textes des sorts ou des parchemins, au format de ceux du jeu ; vide pour un autre fichier. */
    String texts(String file) {
        return switch (file) {
            case "spells" -> scrolls.stream().map(scroll -> sheets.text(scroll.spell(), scroll.traits()))
                    .collect(Collectors.joining());
            case "items" -> scrolls.stream().map(Scroll::text).collect(Collectors.joining());
            default -> "";
        };
    }

    private record Scroll(Spell spell, int level, String rarity, String element, String origin) {

        /** Sa rareté, son élément et son origine, avec les numéros de la fenêtre de collection du client. */
        private Map<String, Object> traits() {
            return Map.of("c", CATEGORIES.get(rarity), "t", TYPES.get(element), "o",
                    origin.equals(PAGE) ? FROM_MONSTERS : FROM_ELSEWHERE);
        }

        private boolean fromPages() {
            return origin.equals(PAGE) || origin.equals(UNKNOWN);
        }

        private int itemId() {
            return spell.id() + SCROLL_OFFSET;
        }

        private String itemName() {
            return "Parchemin de sort : " + spell.name();
        }

        /** Illisible avant d'avoir le niveau du sort et fini la première quête de Lazarus. */
        private ItemTemplate item() {
            return new ItemTemplate(itemId(), itemName(), SCROLL_TYPE, ItemSuperType.CONSUMABLE, level, 1, 0, List.of(),
                    ItemConditions.parse("PL>" + (level - 1) + "&Qf=" + ChallengeTower.INTRODUCTION));
        }

        private String text() {
            String copies = spell.maxLevel() == 1 ? "Un seul suffit."
                    : "Chaque doublon monte le sort d'un rang, jusqu'au rang " + spell.maxLevel() + ".";
            return ("I.u[%d] = {n: \"%s\", t: %d, d: \"(Double-clic pour apprendre le sort) %s Il se lit après la première "
                    + "quête de Lazarus, à la Tour des défis.\", ep: 0, g: %d, l: %d, wd: true, fm: true, w: 1, u: true, "
                    + "p: 0};%n").formatted(itemId(), itemName(), SCROLL_TYPE, copies, DRAWINGS.get(rarity), level);
        }
    }
}
