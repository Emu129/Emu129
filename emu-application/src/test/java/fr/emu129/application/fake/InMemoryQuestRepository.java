package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestGreeting;

public final class InMemoryQuestRepository implements QuestRepository {

    private final Map<Integer, Quest> quests = new HashMap<>();
    private final Map<Integer, List<QuestGreeting>> greetings = new HashMap<>();
    private final Set<Integer> completedByDialog = new HashSet<>();

    @Override
    public Optional<Quest> findQuest(int questId) {
        return Optional.ofNullable(quests.get(questId));
    }

    @Override
    public Optional<Quest> findQuestOfObjective(int objectiveId) {
        return quests.values().stream().filter(quest -> quest.stepOf(objectiveId).isPresent()).findFirst();
    }

    @Override
    public List<QuestGreeting> findGreetings(int npcTemplateId) {
        return List.copyOf(greetings.getOrDefault(npcTemplateId, List.of()));
    }

    @Override
    public boolean completedByDialog(int objectiveId) {
        return completedByDialog.contains(objectiveId);
    }

    public InMemoryQuestRepository completeThroughDialog(int objectiveId) {
        completedByDialog.add(objectiveId);
        return this;
    }

    public InMemoryQuestRepository save(Quest quest) {
        quests.put(quest.id(), quest);
        return this;
    }

    public InMemoryQuestRepository greet(int npcTemplateId, QuestGreeting greeting) {
        greetings.computeIfAbsent(npcTemplateId, id -> new ArrayList<>()).add(greeting);
        return this;
    }
}
