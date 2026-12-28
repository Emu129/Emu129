package fr.emu129.application.port.out;

import java.util.Set;

import fr.emu129.domain.character.CharacterId;

/** Attitudes que les personnages ont apprises, en plus de celle que tous connaissent. */
public interface EmoteRepository {

    Set<Integer> learned(CharacterId characterId);

    /** @return faux s'il la connaissait déjà */
    boolean learn(CharacterId characterId, int emoteId);
}
