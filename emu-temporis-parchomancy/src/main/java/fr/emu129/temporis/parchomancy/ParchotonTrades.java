package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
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
 * Les Parchotons : le Parcheminier en donne contre des parchemins, à sa table de troc, et le Marchand de Dofus et
 * Ellie Nyage en demandent.
 * Le serveur règle chaque nombre ; le client reçoit le prix avec la question.
 */
final class ParchotonTrades {

    /** Ceux qui vendent contre des Parchotons, et ce qu'ils disent une fois l'affaire faite, refusée ou reportée. */
    enum Seller {
        DOFUS(205082, 205083, 205172),
        FOOD(205095, 205096, 205194);

        private final int done;
        private final int tooPoor;
        private final int anotherChoice;

        Seller(int done, int tooPoor, int anotherChoice) {
            this.done = done;
            this.tooPoor = tooPoor;
            this.anotherChoice = anotherChoice;
        }

        private static Set<String> kinds() {
            return Arrays.stream(values()).map(Seller::kind).collect(Collectors.toSet());
        }

        private static Seller of(Map<String, String> row) {
            return Arrays.stream(values()).filter(seller -> seller.kind().equals(row.get("kind"))).findFirst().orElseThrow();
        }

        private String kind() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    static final int PARCHOTON = 20504;
    private static final int RECYCLER = 20507;
    /** Pour chaque achat : la réponse qui le choisit, la question qui dit son prix, la réponse qui l'accepte. */
    private static final int CHOOSE = 205700;
    private static final int PRICE = 205750;
    private static final int ACCEPT = 205800;

    private final SpellScrolls scrolls;
    private final List<Map<String, String>> recycled = rows(Set.of("recycle"));
    private final List<Map<String, String>> sold = rows(Seller.kinds());

    ParchotonTrades(SpellScrolls scrolls) {
        this.scrolls = scrolls;
    }

    private static List<Map<String, String>> rows(Set<String> kinds) {
        return SeasonTable.read(ParchotonTrades.class, "parchotons.csv").stream()
                .filter(row -> kinds.contains(row.get("kind"))).toList();
    }

    void install(PluginWorld world, PluginSettings settings) {
        world.addBarters(RECYCLER, recycled.stream().filter(row -> parchotons(row, settings) > 0)
                .flatMap(row -> scrolls.ofRarity(row.get("subject")).stream()
                        .map(scroll -> new NpcBarter(PARCHOTON, parchotons(row, settings), Map.of(scroll, 1)))).toList());
        IntStream.range(0, sold.size()).forEach(rank -> {
            int item = Integer.parseInt(sold.get(rank).get("subject"));
            int price = parchotons(sold.get(rank), settings);
            Seller seller = Seller.of(sold.get(rank));
            world.addAnswer(new NpcAnswer(CHOOSE + rank, List.of(new AnswerAction.AskQuestion(PRICE + rank))));
            world.addQuestion(new NpcQuestion(PRICE + rank, List.of(), List.of(ACCEPT + rank, seller.anotherChoice), Map.of(),
                    List.of(), List.of(), List.of(String.valueOf(price))));
            world.addAnswer(new NpcAnswer(ACCEPT + rank, List.of(new AnswerAction.Pay(0,
                    price > 0 ? List.of(new DialogPassage.RequiredItem(PARCHOTON, price, true)) : List.of(),
                    OptionalInt.empty(), OptionalInt.of(seller.tooPoor)),
                    new AnswerAction.GiveItem(item, Integer.parseInt(sold.get(rank).get("quantity"))),
                    new AnswerAction.AskQuestion(seller.done))));
        });
    }

    private static int parchotons(Map<String, String> row, PluginSettings settings) {
        return Math.max(0, settings.integer(row.get("setting"), Integer.parseInt(row.get("parchotons"))));
    }

    /** Ce que ce vendeur propose, et à qui : les plus belles pièces attendent qu'un étage soit vaincu. */
    Map<Integer, ItemConditions> offers(Seller seller) {
        Map<Integer, ItemConditions> offers = new LinkedHashMap<>();
        IntStream.range(0, sold.size()).filter(rank -> Seller.of(sold.get(rank)) == seller).forEach(rank -> {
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
