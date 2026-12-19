package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.job.CharacterJob;

/** Les métiers de chaque personnage, dans l'ordre où il les a appris (sauvegarde). */
public interface CharacterJobRepository {

    /** Pour les tests et les configurations sans métiers. */
    CharacterJobRepository NONE = new CharacterJobRepository() {
        @Override
        public List<CharacterJob> load(CharacterId characterId) {
            return List.of();
        }

        @Override
        public void save(CharacterId characterId, CharacterJob job) {
            throw new UnsupportedOperationException("No jobs");
        }

        @Override
        public boolean forget(CharacterId characterId, int jobId) {
            return false;
        }
    };

    List<CharacterJob> load(CharacterId characterId);

    /** Enregistre le métier : appris en dernier s'il est nouveau, mis à jour à sa place sinon. */
    void save(CharacterId characterId, CharacterJob job);

    /** @return faux s'il ne l'exerçait pas */
    boolean forget(CharacterId characterId, int jobId);
}
