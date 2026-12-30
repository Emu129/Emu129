package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * « La galère du reliquaire » : chaque gardien de donjon laisse sa relique, que le maître des clefs, au pied de la tour, échange
 * une fois contre des jetons.
 */
record RelicTrade(List<Relic> relics) {

    static final int QUEST = 20504;
    /** Dans tower_dialogs.csv : « il a au moins une relique sur lui ». */
    static final String CARRIED = "{relic}";
    private static final int STEP = 205041;
    private static final int OBJECTIVES = 205131;
    private static final int RELICS = 20800;
    private static final int RESOURCE_TYPE = 24;
    /** Les reliques du jeu ont cinq dessins, de la plus simple à la plus belle. */
    private static final int FIRST_GFX = 152;
    private static final int TOKENS_PER_GFX = 10;
    private static final int FEWEST_TOKENS = 20;
    private static final int PARCHOTON = 20504;
    private static final double ALWAYS = 100;

    RelicTrade {
        relics = List.copyOf(relics);
    }

    static RelicTrade read() {
        List<Map<String, String>> rows = SeasonTable.read(RelicTrade.class, "relics.csv");
        return new RelicTrade(IntStream.range(0, rows.size()).mapToObj(rank -> new Relic(RELICS + rank, OBJECTIVES + rank,
                rows.get(rank).get("guardian"),
                Arrays.stream(rows.get(rank).get("monsters").split(",")).map(Integer::parseInt).toList(),
                Integer.parseInt(rows.get(rank).get("tokens")))).toList());
    }

    /**
     * La relique d'un gardien.
     *
     * @param guardian son nom, précédé de « de »
     * @param tokens   les Parchotons, et autant de Tempotons, qu'elle rapporte
     */
    record Relic(int item, int objective, String guardian, List<Integer> monsters, int tokens) {

        private String name() {
            return "Relique " + guardian;
        }

        private int gfx() {
            return FIRST_GFX + (tokens - FEWEST_TOKENS) / TOKENS_PER_GFX;
        }

        /** Le maître des clefs l'attend encore. */
        private ItemConditions missing() {
            return ItemConditions.parse("Qf!%d&Qo!%d".formatted(QUEST, objective));
        }
    }

    void install(PluginWorld world) {
        relics.forEach(relic -> world.addItem(new ItemTemplate(relic.item(), relic.name(), RESOURCE_TYPE,
                ItemSuperType.RESOURCE, 1, 0, 0, List.of()), List.of()));
        world.addQuest(new Quest(QUEST, List.of(new QuestStep(STEP,
                relics.stream().map(relic -> FloorTrial.freeText(relic.objective())).toList(),
                new QuestReward(0, 0, List.of(), List.of())))));
    }

    /** Prend les reliques qu'il attend encore, et les paie. */
    AnswerAction trade(PluginPlayers players) {
        return new AnswerAction.Custom(player -> relics.stream()
                .filter(relic -> players.carried(player, relic.item()) > 0 && players.meets(player, relic.missing()))
                .forEach(relic -> trade(players, player, relic)));
    }

    private static void trade(PluginPlayers players, CharacterId player, Relic relic) {
        players.take(player, relic.item(), 1);
        players.give(player, PARCHOTON, relic.tokens());
        players.give(player, SeasonItems.TEMPOTON, relic.tokens());
        players.completeObjective(player, relic.objective());
    }

    /** Remplace {@link #CARRIED} dans une condition. */
    String conditions(String written) {
        return written.replace(CARRIED, relics.stream().map(relic -> "PO=" + relic.item()).collect(Collectors.joining("|")));
    }

    void drop(PluginMonsters monsters, PluginSettings settings, PluginPlayers players) {
        double percent = settings.decimal("relic-drop", ALWAYS);
        relics.forEach(relic -> relic.monsters().forEach(monster -> monsters.addDrop(monster, new MonsterLoot.Drop(
                relic.item(), percent, 0, 0,
                new DropCondition.Deserved(player -> players.meets(player, relic.missing())), Set.of()))));
    }

    String itemTexts() {
        return relics.stream().map(relic -> ("I.u[%d] = {n: \"%s\", t: %d, d: \"Le maître des clefs, au pied de la Tour des "
                + "Défis, l'échange contre %d Parchotons et %d Tempotons.\", ep: 0, g: %d, l: 1, wd: true, fm: true, w: 0, "
                + "p: 0};%n").formatted(relic.item(), relic.name(), RESOURCE_TYPE, relic.tokens(), relic.tokens(),
                relic.gfx())).collect(Collectors.joining());
    }

    String questTexts() {
        return """
                Q.q[%d] = "La galère du reliquaire";
                Q.s[%d] = {r: [null, null, null, null, null, null], \
                d: "Le maître des clefs, au pied de la Tour des Défis, échange des jetons contre les reliques de créatures \
                remarquables : celles qui règnent sur les donjons. Une de chaque lui suffit.", \
                n: "La galère du reliquaire"};
                """.formatted(QUEST, STEP)
                + relics.stream().map(relic -> "Q.o[%d] = {p: [\"Rapporter au maître des clefs la relique %s\"], t: %d};%n"
                        .formatted(relic.objective(), relic.guardian(), ObjectiveType.FREE_TEXT.code()))
                        .collect(Collectors.joining());
    }
}
