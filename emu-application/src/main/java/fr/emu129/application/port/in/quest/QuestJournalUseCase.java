package fr.emu129.application.port.in.quest;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;

/** Le journal de quêtes du client : la liste des quêtes, puis l'étape en cours de celle qu'on regarde. */
public interface QuestJournalUseCase {

    /** Ses quêtes, commencées ou terminées, dans l'ordre où il les a commencées. */
    List<QuestJournalEntry> journal(CharacterId characterId);

    /** L'étape en cours d'une quête qu'il a commencée ; vide s'il ne l'a pas ou l'a terminée. */
    Optional<QuestJournalPage> page(CharacterId characterId, int questId);
}
