package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.Collectors;

import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Les pages cryptées de Parchomancie : tous les monstres en laissent, d'une des quatre raretés. Lue dans la tour, ou
 * confiée à Mord, une page donne la page d'un sort de la même rareté. La table spell_pages.csv donne les taux de chute ;
 * le serveur peut les changer.
 */
final class LostPages {

    /** Réglage du serveur : {@code page-drop-common}, {@code page-drop-legendary}… en pour cent par monstre. */
    private static final String DROP_SETTING = "page-drop-";
    /** {@code page-worth-common}… en kamas. */
    private static final String WORTH_SETTING = "page-worth-";
    /** On sait quel sort elle donne. */
    private static final int IDENTIFIED = 2;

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

    /** Ce que valent les pages et les parchemins qu'elles cachent, selon leur rareté. */
    void price(PluginWorld world, PluginSettings settings) {
        pages.forEach(page -> {
            String rarity = page.get("rarity");
            int worth = Math.max(1, settings.integer(WORTH_SETTING + rarity, Integer.parseInt(page.get("worth"))));
            world.addWorth(itemOf(page), worth);
            scrolls.ofRarity(rarity).forEach(scroll -> world.addWorth(scroll, (long) worth * IDENTIFIED));
        });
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

    /** Ce que donne cette page à qui la lit dans la tour : un des parchemins qu'elle peut cacher, à chances égales. */
    UseAction read(int itemId) {
        String rarity = pages.stream().filter(page -> itemOf(page) == itemId).map(page -> page.get("rarity")).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Not a page: " + itemId));
        return new UseAction.GiveOneOf(scrolls.hiddenInPages(rarity).stream()
                .collect(Collectors.toMap(scroll -> scroll, scroll -> 1)));
    }

    void explain(PluginWorld world) {
        pages.forEach(page -> world.addUseRule(itemOf(page), new UseRule(ChallengeTower.ROOMS, "Impossible de lire cette "
                + "page ici. Double-clique dessus dans la Tour des défis pour découvrir le sort qu'elle cache.", "")));
    }

    private static int itemOf(Map<String, String> page) {
        return Integer.parseInt(page.get("item"));
    }
}
