package fr.emu129.application.service.job;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import fr.emu129.domain.character.CharacterId;

/**
 * Les artisans dont une rune de métier donne la position aux clients, où qu'ils soient, jusqu'à leur déconnexion. Les
 * autres ne la donnent que depuis un atelier.
 */
public final class SharedCraftPositions {

    private final Map<CharacterId, Set<Integer>> jobs = new ConcurrentHashMap<>();
    private Consumer<CharacterId> listener = characterId -> { };

    /** Prévient listener quand un artisan se met à donner sa position. */
    public void onShared(Consumer<CharacterId> added) {
        listener = listener.andThen(added);
    }

    public void share(CharacterId characterId, int jobId) {
        if (jobs.computeIfAbsent(characterId, id -> ConcurrentHashMap.newKeySet()).add(jobId)) {
            listener.accept(characterId);
        }
    }

    public boolean isShared(CharacterId characterId, int jobId) {
        return jobs.getOrDefault(characterId, Set.of()).contains(jobId);
    }

    public void forget(CharacterId characterId) {
        jobs.remove(characterId);
    }
}
