package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.domain.quest.CityQuest;
import fr.emu129.domain.quest.OrderQuest;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestGreeting;

public final class InMemoryQuestRepository implements QuestRepository {

    private final Map<Integer, Quest> quests = new HashMap<>();
    private final Map<Integer, List<QuestGreeting>> greetings = new HashMap<>();
    private final Set<Integer> completedByDialog = new HashSet<>();
    private final List<CityQuest> cityQuests = new ArrayList<>();
    private final List<OrderQuest> orderQuests = new ArrayList<>();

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

    @Override
    public Optional<Integer> findQuestIdOfStep(int stepId) {
        return quests.values().stream().filter(quest -> quest.step(stepId).isPresent()).map(Quest::id).findFirst();
    }

    @Override
    public List<CityQuest> findCityQuests() {
        return List.copyOf(cityQuests);
    }

    public InMemoryQuestRepository rewardLoyalty(CityQuest quest) {
        cityQuests.add(quest);
        return this;
    }

    @Override
    public List<OrderQuest> findOrderQuests() {
        return List.copyOf(orderQuests);
    }

    public InMemoryQuestRepository promote(OrderQuest trial) {
        orderQuests.add(trial);
        return this;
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
