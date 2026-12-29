package fr.emu129.temporis.parchomancy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Les Parchotons : le Parcheminier en donne contre des parchemins, à sa table de troc, et le Marchand de Dofus en demande.
 * Le serveur règle chaque nombre ; le client reçoit le prix avec la question.
 */
final class ParchotonTrades {

    static final int PARCHOTON = 20504;
    private static final int RECYCLER = 20507;
    private static final int DONE = 205082;
    private static final int TOO_POOR = 205083;
    private static final int ANOTHER_CHOICE = 205172;
    /** Pour chaque achat : la réponse qui le choisit, la question qui dit son prix, la réponse qui l'accepte. */
    private static final int CHOOSE = 205700;
    private static final int PRICE = 205750;
    private static final int ACCEPT = 205800;

    private final SpellScrolls scrolls;
    private final List<Map<String, String>> recycled = rows("recycle");
    private final List<Map<String, String>> sold = rows("buy");

    ParchotonTrades(SpellScrolls scrolls) {
        this.scrolls = scrolls;
    }

    private static List<Map<String, String>> rows(String kind) {
        return SeasonTable.read(ParchotonTrades.class, "parchotons.csv").stream()
                .filter(row -> row.get("kind").equals(kind)).toList();
    }

    void install(PluginWorld world, PluginSettings settings) {
        world.addBarters(RECYCLER, recycled.stream().filter(row -> parchotons(row, settings) > 0)
                .flatMap(row -> scrolls.ofRarity(row.get("subject")).stream()
                        .map(scroll -> new NpcBarter(PARCHOTON, parchotons(row, settings), Map.of(scroll, 1)))).toList());
        IntStream.range(0, sold.size()).forEach(rank -> {
            int item = Integer.parseInt(sold.get(rank).get("subject"));
            int price = parchotons(sold.get(rank), settings);
            world.addAnswer(new NpcAnswer(CHOOSE + rank, List.of(new AnswerAction.AskQuestion(PRICE + rank))));
            world.addQuestion(new NpcQuestion(PRICE + rank, List.of(), List.of(ACCEPT + rank, ANOTHER_CHOICE), Map.of(),
                    List.of(), List.of(), List.of(String.valueOf(price))));
            world.addAnswer(new NpcAnswer(ACCEPT + rank, List.of(new AnswerAction.Pay(0,
                    price > 0 ? List.of(new DialogPassage.RequiredItem(PARCHOTON, price, true)) : List.of(),
                    OptionalInt.empty(), OptionalInt.of(TOO_POOR)), new AnswerAction.GiveItem(item, 1),
                    new AnswerAction.AskQuestion(DONE))));
        });
    }

    private static int parchotons(Map<String, String> row, PluginSettings settings) {
        return Math.max(0, settings.integer(row.get("setting"), Integer.parseInt(row.get("parchotons"))));
    }

    /** Ce que le marchand propose, et à qui : ses plus belles pièces attendent qu'un étage soit vaincu. */
    Map<Integer, ItemConditions> offers() {
        Map<Integer, ItemConditions> offers = new LinkedHashMap<>();
        IntStream.range(0, sold.size()).forEach(rank -> {
            String floor = sold.get(rank).get("floor");
            offers.put(CHOOSE + rank, floor.isEmpty() ? ItemConditions.NONE
                    : ItemConditions.parse("Qf=" + TowerFloor.idOf(Integer.parseInt(floor))));
        });
        return offers;
    }

    String dialogTexts() {
        return IntStream.range(0, sold.size()).mapToObj(rank -> {
            String name = sold.get(rank).get("name");
            return """
                    D.a[%d] = "Montre-moi %s.";
                    D.q[%d] = "Pour %s, il me faut %%1 Parchotons. Marché conclu ?";
                    D.a[%d] = "Marché conclu !";
                    """.formatted(CHOOSE + rank, name, PRICE + rank, name, ACCEPT + rank);
        }).collect(Collectors.joining());
    }
}
