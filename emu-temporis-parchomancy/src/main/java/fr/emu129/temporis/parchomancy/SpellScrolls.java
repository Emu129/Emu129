package fr.emu129.temporis.parchomancy;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.spell.Spell;
import fr.emu129.plugin.api.PluginContext;
import fr.emu129.temporis.common.SeasonProgress;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Les sorts que des parchemins apprennent, quelle que soit la classe. Le premier apprend le sort, chaque doublon le monte
 * d'un rang : le livre de sorts du personnage est sa collection, déjà dans la sauvegarde.
 */
final class SpellScrolls {

    /** Le parchemin d'un sort porte le numéro du sort plus celui-ci : 20600 à 20686. */
    static final int SCROLL_OFFSET = 400;
    /** Le parchemin du sort caché, qu'aucune page ne donne. */
    static final int HIDDEN_SPELL = 20258;
    static final int HIDDEN_SCROLL = HIDDEN_SPELL + SCROLL_OFFSET;
    /** Le type « Parchemin de sort » du jeu. */
    private static final int SCROLL_TYPE = 75;
    /** « Apprend le sort : … », un texte de la saison : le nom du sort est son quatrième paramètre. */
    private static final int TEACHES = 3042;
    private static final Map<String, Integer> CATEGORIES = Map.of("common", 11, "rare", 12, "epic", 13,
            "legendary", 14);
    private static final Map<String, Integer> TYPES = Map.of("water", 1, "air", 2, "fire", 3, "earth", 4, "neutral", 5,
            "multi", 6, "boost", 7, "summon", 8, "heal", 9);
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
                known(spellbook), scrolls.size());
    }

    /** Combien de sorts de la saison ce grimoire contient. */
    int known(Spellbook spellbook) {
        return (int) spells().stream().filter(spell -> spellbook.find(spell.id()).isPresent()).count();
    }

    /** Les parchemins de cette rareté qui viennent des pages ; ceux des événements n'y sont pas. */
    List<Integer> hiddenInPages(String rarity) {
        return scrolls.stream().filter(scroll -> scroll.rarity().equals(rarity) && scroll.fromPages())
                .map(Scroll::itemId).toList();
    }

    /** Tous les parchemins de cette rareté qu'on peut avoir en double, d'où qu'ils viennent : pas celui du sort caché. */
    List<Integer> ofRarity(String rarity) {
        return scrolls.stream().filter(scroll -> scroll.rarity().equals(rarity) && scroll.itemId() != HIDDEN_SCROLL)
                .map(Scroll::itemId).toList();
    }

    void install(PluginContext context) {
        spells().forEach(context.spells()::add);
        scrolls.forEach(scroll -> {
            context.world().addItem(scroll.item(),
                    List.of(new UseAction.LearnSpell(scroll.spell().id(), scroll.spell().maxLevel())));
            context.world().addUseRule(scroll.itemId(), scroll.rule());
        });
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
            return "Page de Parchomancie : " + spell.name();
        }

        /** Illisible avant d'avoir le niveau du sort. */
        private ItemTemplate item() {
            return new ItemTemplate(itemId(), itemName(), SCROLL_TYPE, ItemSuperType.CONSUMABLE, level, 1, 0,
                    List.of(new ItemEffect(TEACHES, 0, 0, spell.name())), ItemConditions.parse(conditions()));
        }

        private String conditions() {
            return level > 1 ? "PL>" + (level - 1) : "";
        }

        private UseRule rule() {
            return new UseRule(Set.of(), "Pour apprendre « " + spell.name() + " », il faut être niveau " + level + ".",
                    "Tu connais déjà « " + spell.name() + " » à son plus haut rang. Le Parcheminier de la Tour des "
                    + "défis reprend cette page contre des Parchotons.");
        }

        /** Le client a un dessin au numéro de chaque page. */
        private String text() {
            String copies = spell.maxLevel() == 1 ? "Un seul exemplaire suffit."
                    : "Chaque exemplaire de plus monte le sort d'un rang, jusqu'au rang " + spell.maxLevel() + ".";
            return ("I.u[%d] = {n: \"%s\", t: %d, d: \"(Double-clic pour apprendre le sort) %s\", ep: 0, g: %d, l: %d, "
                    + "wd: true, fm: true, w: 1, u: true, c: \"%s\", p: 0};%n")
                    .formatted(itemId(), itemName(), SCROLL_TYPE, copies, itemId(), level, conditions());
        }
    }
}
