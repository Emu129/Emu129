package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Les quêtes et les succès. */
public sealed interface QuestResponse extends ServerMessage {

    /** jS : le total de ses points de succès. */
    record AchievementScore(int score) implements QuestResponse {
        @Override
        public String encode() {
            return "jS" + score;
        }
    }

    /**
     * jI : où il en est de ses succès, séparés par « | ». Un succès obtenu : « numéro;moment en millisecondes;1 si sa
     * récompense a été reçue, sinon 0 ». Un succès commencé : « numéro;-1;0;objectif:progression,… ».
     */
    record AchievementList(List<Earned> earned, Map<Integer, Map<Integer, Integer>> started)
            implements QuestResponse {

        public AchievementList {
            earned = List.copyOf(earned);
            started = Map.copyOf(started);
        }

        @Override
        public String encode() {
            Stream<String> done = earned.stream().map(achievement -> achievement.achievementId() + ";"
                    + achievement.at() + ';' + (achievement.claimed() ? 1 : 0));
            Stream<String> ongoing = new TreeMap<>(started).entrySet().stream().map(achievement ->
                    achievement.getKey() + ";-1;0;" + new TreeMap<>(achievement.getValue()).entrySet().stream()
                            .map(objective -> objective.getKey() + ":" + objective.getValue())
                            .collect(Collectors.joining(",")));
            return "jI" + Stream.concat(done, ongoing).collect(Collectors.joining("|"));
        }

        /** @param at moment où il a été obtenu, en millisecondes depuis 1970 */
        public record Earned(int achievementId, long at, boolean claimed) {
        }
    }

    /** jO : un objectif de succès avance. */
    record AchievementProgress(int achievementId, int objectiveId, int progress) implements QuestResponse {
        @Override
        public String encode() {
            return "jO" + achievementId + ';' + objectiveId + ';' + progress;
        }
    }

    /** jC : un succès vient d'être obtenu, à ce moment (en millisecondes depuis 1970). */
    record AchievementCompleted(int achievementId, long at) implements QuestResponse {
        @Override
        public String encode() {
            return "jC" + achievementId + ';' + at;
        }
    }

    /** jR : la récompense d'un succès a été reçue (1), ou attend de l'être (0). */
    record AchievementReward(int achievementId, boolean claimed) implements QuestResponse {
        @Override
        public String encode() {
            return "jR" + achievementId + ';' + (claimed ? 1 : 0);
        }
    }

    /**
     * QL|quête;terminée;ordre|… : les quêtes du journal (le client saute le caractère qui suit QL). L'ordre trie la
     * liste du journal.
     */
    record QuestList(List<QuestEntry> quests) implements QuestResponse {

        public QuestList {
            quests = List.copyOf(quests);
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("QL");
            for (int index = 0; index < quests.size(); index++) {
                QuestEntry quest = quests.get(index);
                text.append('|').append(quest.questId()).append(';').append(quest.finished() ? 1 : 0).append(';')
                        .append(index);
            }
            return quests.isEmpty() ? "QL|" : text.toString();
        }

        /** Une quête du journal. */
        public record QuestEntry(int questId, boolean finished) {
        }
    }

    /**
     * QSquête|étape|objectif,rempli;…|étapes faites;…|étapes à venir;… : l'étape en cours d'une quête. Les étapes
     * faites vont de la plus récente à la plus ancienne (le client les remet dans l'ordre).
     */
    record QuestStep(int questId, int stepId, List<Objective> objectives,
                     List<Integer> previousSteps, List<Integer> nextSteps) implements QuestResponse {

        public QuestStep {
            objectives = List.copyOf(objectives);
            previousSteps = List.copyOf(previousSteps);
            nextSteps = List.copyOf(nextSteps);
        }

        @Override
        public String encode() {
            return "QS" + questId + '|' + stepId + '|'
                    + objectives.stream().map(objective -> objective.id() + "," + (objective.completed() ? 1 : 0))
                            .collect(Collectors.joining(";"))
                    + '|' + previousSteps.stream().map(String::valueOf).collect(Collectors.joining(";"))
                    + '|' + nextSteps.stream().map(String::valueOf).collect(Collectors.joining(";"));
        }

        /** Un objectif de l'étape, rempli ou non. */
        public record Objective(int id, boolean completed) {
        }
    }
}
