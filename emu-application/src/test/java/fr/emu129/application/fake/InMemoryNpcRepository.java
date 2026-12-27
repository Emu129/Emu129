package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;

public final class InMemoryNpcRepository implements NpcRepository {

    private final Map<Integer, NpcTemplate> templates = new HashMap<>();
    private final List<NpcSpawn> spawns = new ArrayList<>();
    private final Map<Integer, NpcQuestion> questions = new HashMap<>();
    private final Map<Integer, NpcAnswer> answers = new HashMap<>();
    private final Map<List<Integer>, Integer> greetings = new HashMap<>();
    private final Map<Integer, Integer> currencies = new HashMap<>();
    private final Map<List<Integer>, List<DialogPassage>> passages = new HashMap<>();

    @Override
    public int countSpawns() {
        return spawns.size();
    }

    @Override
    public List<NpcSpawn> findSpawnsOn(int mapId) {
        return spawns.stream().filter(spawn -> spawn.position().mapId() == mapId).toList();
    }

    @Override
    public Map<Integer, NpcTemplate> findTemplates(Collection<Integer> ids) {
        Map<Integer, NpcTemplate> found = new HashMap<>();
        ids.forEach(id -> {
            if (templates.containsKey(id)) {
                found.put(id, templates.get(id));
            }
        });
        return found;
    }

    @Override
    public Optional<NpcQuestion> findQuestion(int id) {
        return Optional.ofNullable(questions.get(id));
    }

    @Override
    public Optional<NpcAnswer> findAnswer(int id) {
        return Optional.ofNullable(answers.get(id));
    }

    @Override
    public OptionalInt findCurrency(int templateId) {
        return currencies.containsKey(templateId) ? OptionalInt.of(currencies.get(templateId)) : OptionalInt.empty();
    }

    /** Ce PNJ se fait payer dans cet objet. */
    public void saveCurrency(int templateId, int itemTemplateId) {
        currencies.put(templateId, itemTemplateId);
    }

    @Override
    public OptionalInt findGreetingOn(int mapId, int templateId) {
        Integer question = greetings.get(List.of(mapId, templateId));
        return question == null ? OptionalInt.empty() : OptionalInt.of(question);
    }

    @Override
    public List<DialogPassage> findPassages(int mapId, int questionId) {
        return passages.getOrDefault(List.of(mapId, questionId), List.of());
    }

    public void saveGreeting(int mapId, int templateId, int questionId) {
        greetings.put(List.of(mapId, templateId), questionId);
    }

    public void savePassages(int mapId, int questionId, List<DialogPassage> newPassages) {
        passages.put(List.of(mapId, questionId), newPassages);
    }

    public void saveQuestions(Collection<NpcQuestion> newQuestions) {
        newQuestions.forEach(question -> questions.put(question.id(), question));
    }

    public void saveAnswers(Collection<NpcAnswer> newAnswers) {
        newAnswers.forEach(answer -> answers.put(answer.id(), answer));
    }

    public void saveTemplates(Collection<NpcTemplate> newTemplates) {
        newTemplates.forEach(template -> templates.put(template.id(), template));
    }

    public void saveSpawns(Collection<NpcSpawn> newSpawns) {
        spawns.addAll(newSpawns);
    }

    @Override
    public void placeNpc(NpcSpawn spawn) {
        if (spawns.stream().anyMatch(existing -> existing.position().equals(spawn.position()))) {
            throw new IllegalStateException("An NPC already stands on " + spawn.position());
        }
        spawns.add(spawn);
    }

    @Override
    public boolean removeNpc(MapPosition position) {
        return spawns.removeIf(spawn -> spawn.position().equals(position));
    }
}
