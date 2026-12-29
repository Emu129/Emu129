package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Les pages de parchomancie : tous les monstres en laissent, d'une des quatre raretés, et Mord en tire un parchemin de sort
 * de la même rareté. La table spell_pages.csv donne les taux de chute ; le serveur peut les changer.
 */
final class LostPages {

    /** Réglage du serveur : {@code page-drop-common}, {@code page-drop-legendary}… en pour cent par monstre. */
    private static final String DROP_SETTING = "page-drop-";

    private final List<Map<String, String>> pages = SeasonTable.read(LostPages.class, "spell_pages.csv");
    private final SpellScrolls scrolls;

    LostPages(SpellScrolls scrolls) {
        this.scrolls = scrolls;
    }

    void install(PluginMonsters monsters, PluginSettings settings) {
        pages.forEach(page -> monsters.addDropToAll(new MonsterLoot.Drop(itemOf(page),
                settings.decimal(DROP_SETTING + page.get("rarity"),
                        Double.parseDouble(page.get("drop_percent"))), 0, 0)));
    }

    /** Mord prend une page de cette rareté et donne au hasard un des parchemins qu'elle peut cacher, à chances égales. */
    List<AnswerAction> identify(String rarity) {
        Map<String, String> page = pages.stream().filter(row -> row.get("rarity").equals(rarity)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No page is " + rarity));
        return List.of(new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(itemOf(page), 1, true)),
                        OptionalInt.empty(), OptionalInt.empty()),
                new AnswerAction.GiveOneOf(scrolls.hiddenInPages(rarity).stream()
                        .map(scroll -> new AnswerAction.GiveItem(scroll, 1)).toList()));
    }

    private static int itemOf(Map<String, String> page) {
        return Integer.parseInt(page.get("item"));
    }
}
