package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.job.CharacterJob;

public final class InMemoryCharacterJobRepository implements CharacterJobRepository {

    private final Map<CharacterId, List<CharacterJob>> jobs = new HashMap<>();

    @Override
    public List<CharacterJob> load(CharacterId characterId) {
        return List.copyOf(jobs.getOrDefault(characterId, List.of()));
    }

    @Override
    public void save(CharacterId characterId, CharacterJob job) {
        List<CharacterJob> known = jobs.computeIfAbsent(characterId, id -> new ArrayList<>());
        for (int index = 0; index < known.size(); index++) {
            if (known.get(index).jobId() == job.jobId()) {
                known.set(index, job);
                return;
            }
        }
        known.add(job);
    }

    @Override
    public boolean forget(CharacterId characterId, int jobId) {
        return jobs.getOrDefault(characterId, new ArrayList<>()).removeIf(job -> job.jobId() == jobId);
    }
}
