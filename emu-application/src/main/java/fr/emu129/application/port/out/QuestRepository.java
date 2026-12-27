package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.quest.CityQuest;
import fr.emu129.domain.quest.OrderQuest;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestGreeting;

/** Quêtes de la base monde : leurs étapes, leurs objectifs, et les accueils des PNJ qui en dépendent. */
public interface QuestRepository {

    /** Pour les tests et les configurations sans quêtes. */
    QuestRepository NONE = new QuestRepository() {
        @Override
        public Optional<Quest> findQuest(int questId) {
            return Optional.empty();
        }

        @Override
        public Optional<Quest> findQuestOfObjective(int objectiveId) {
            return Optional.empty();
        }

        @Override
        public List<QuestGreeting> findGreetings(int npcTemplateId) {
            return List.of();
        }

        @Override
        public boolean completedByDialog(int objectiveId) {
            return false;
        }

        @Override
        public Optional<Integer> findQuestIdOfStep(int stepId) {
            return Optional.empty();
        }

        @Override
        public List<CityQuest> findCityQuests() {
            return List.of();
        }

        @Override
        public List<OrderQuest> findOrderQuests() {
            return List.of();
        }
    };

    Optional<Quest> findQuest(int questId);

    /** La quête dont une étape a cet objectif. */
    Optional<Quest> findQuestOfObjective(int objectiveId);

    /** Accueils de ce PNJ selon les quêtes, dans l'ordre où les essayer. */
    List<QuestGreeting> findGreetings(int npcTemplateId);

    /** Une réponse de dialogue remplit cet objectif : le PNJ ne le remplit pas d'office quand on l'aborde. */
    boolean completedByDialog(int objectiveId);

    /** La quête à laquelle appartient cette étape. */
    Optional<Integer> findQuestIdOfStep(int stepId);

    /** Les quêtes des cités, qui font monter le niveau d'alignement de leurs citoyens. */
    List<CityQuest> findCityQuests();

    /** Les épreuves des ordres, qui y font entrer ou monter en rang. */
    List<OrderQuest> findOrderQuests();
}
