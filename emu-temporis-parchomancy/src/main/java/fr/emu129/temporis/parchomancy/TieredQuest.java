package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.temporis.common.SeasonTable;

/** Une quête à paliers : un habitant de la tour mesure le joueur, et chaque palier atteint donne des jetons. */
record TieredQuest(Measure measure, List<Tier> tiers) {

    /** Ce qu'il mesure. */
    enum Measure {
        MASTERY(20503, 205021, "Parchomancie, quand tu nous tiens", "Parchomancie, quand tu nous tiens",
                "Mord vous a chargé de récupérer ses parchemins de Parchomancie disséminés un peu partout dans le Monde des "
                        + "Douze.",
                "Maitriser %d sorts de Parchomancie et retourner voir Mord",
                "Sorts de Parchomancie maîtrisés : %d. ", "Mord vous attend quand vous en maîtriserez %d.",
                "Mord n'a plus rien à vous apprendre."),
        ROUTINE(20505, 205051, "Darwinisme", "Contrôle de routine",
                "Serafix Flekse note tout ce qui grandit dans la tour, et vous avez encore de la marge.",
                "Atteindre le niveau %d et revoir Serafix Flekse",
                "Votre niveau : %d. ", "Serafix Flekse vous attend au niveau %d.",
                "Serafix Flekse n'a plus de place dans son carnet."),
        CRAFT(20506, 205111, "Puissance Quatre", "Un métier, puis quatre",
                "Halvari Sendor récompense les mains habiles : tous vos niveaux de métier comptent.",
                "Atteindre %d niveaux de métier au total et revoir Halvari Sendor",
                "Vos niveaux de métier, tous métiers confondus : %d. ", "Halvari Sendor vous attend quand vous en aurez %d.",
                "Halvari Sendor n'a plus rien à vous offrir que son respect.");

        private final int quest;
        private final int firstStep;
        private final String title;
        private final String stepTitle;
        private final String description;
        private final String task;
        private final String result;
        private final String next;
        private final String over;

        Measure(int quest, int firstStep, String title, String stepTitle, String description, String task, String result,
                String next, String over) {
            this.quest = quest;
            this.firstStep = firstStep;
            this.title = title;
            this.stepTitle = stepTitle;
            this.description = description;
            this.task = task;
            this.result = result;
            this.next = next;
            this.over = over;
        }

        int quest() {
            return quest;
        }
    }

    private static final int PARCHOTON = 20504;

    /** @param tokens les Parchotons, et autant de Tempotons */
    record Tier(int step, int threshold, int tokens) {
    }

    TieredQuest {
        tiers = List.copyOf(tiers);
    }

    static List<TieredQuest> readAll() {
        List<Map<String, String>> rows = SeasonTable.read(TieredQuest.class, "season_quests.csv");
        return Arrays.stream(Measure.values()).map(measure -> {
            List<Map<String, String>> own = rows.stream()
                    .filter(row -> row.get("quest").equalsIgnoreCase(measure.name())).toList();
            return new TieredQuest(measure, IntStream.range(0, own.size()).mapToObj(rank -> new Tier(measure.firstStep + rank,
                    Integer.parseInt(own.get(rank).get("threshold")), Integer.parseInt(own.get(rank).get("tokens")))).toList());
        }).toList();
    }

    Quest quest() {
        return new Quest(measure.quest, tiers.stream().map(tier -> new QuestStep(tier.step(),
                List.of(FloorTrial.freeText(tier.step())), new QuestReward(0, 0, List.of(
                        new QuestReward.Item(PARCHOTON, tier.tokens()),
                        new QuestReward.Item(SeasonItems.TEMPOTON, tier.tokens())), List.of()))).toList());
    }

    /** Mesure le joueur et valide les paliers atteints. */
    AnswerAction evaluate(PluginPlayers players, ToIntFunction<CharacterId> reached) {
        return new AnswerAction.Custom(player -> {
            players.startQuest(player, measure.quest);
            int value = reached.applyAsInt(player);
            tiers.stream().filter(tier -> value >= tier.threshold())
                    .forEach(tier -> players.completeObjective(player, tier.step()));
            players.tell(player, measure.result.formatted(value) + tiers.stream()
                    .filter(tier -> value < tier.threshold()).findFirst()
                    .map(tier -> measure.next.formatted(tier.threshold())).orElse(measure.over));
        });
    }

    String questTexts() {
        return "Q.q[%d] = \"%s\";%n".formatted(measure.quest, measure.title) + tiers.stream().map(tier -> """
                Q.s[%d] = {r: [null, null, [[%d, %d], [%d, %d]], null, null, null], d: "%s", n: "%s"};
                Q.o[%d] = {p: ["%s"], t: %d};
                """.formatted(tier.step(), PARCHOTON, tier.tokens(), SeasonItems.TEMPOTON, tier.tokens(), measure.description,
                measure.stepTitle, tier.step(), measure.task.formatted(tier.threshold()), ObjectiveType.FREE_TEXT.code()))
                .collect(Collectors.joining());
    }
}
