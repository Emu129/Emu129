package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.quest.QuestProgress;

/** Où en est chaque personnage de ses quêtes, commencées ou terminées (sauvegarde). */
public interface CharacterQuestRepository {

    /** Pour les tests et les configurations sans quêtes. */
    CharacterQuestRepository NONE = new CharacterQuestRepository() {
        @Override
        public List<QuestProgress> load(CharacterId characterId) {
            return List.of();
        }

        @Override
        public void save(CharacterId characterId, QuestProgress progress) {
            throw new UnsupportedOperationException("No quests");
        }

        @Override
        public boolean forget(CharacterId characterId, int questId) {
            return false;
        }
    };

    /** Ses quêtes, dans l'ordre où il les a commencées. */
    List<QuestProgress> load(CharacterId characterId);

    /** Enregistre sa progression : quête commencée en dernier si elle est nouvelle, mise à jour sinon. */
    void save(CharacterId characterId, QuestProgress progress);

    /** Efface la quête, qu'il pourra recommencer ; faux s'il ne l'avait pas. */
    boolean forget(CharacterId characterId, int questId);
}
