package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;

public final class InMemoryNpcRepository implements NpcRepository {

    private final Map<Integer, NpcTemplate> templates = new HashMap<>();
    private final List<NpcSpawn> spawns = new ArrayList<>();
    private final Map<Integer, NpcQuestion> questions = new HashMap<>();
    private final Map<Integer, NpcAnswer> answers = new HashMap<>();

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
