package fr.emu129.domain.npc;

import java.util.List;

/** Réponse de dialogue et ses actions, dans l'ordre. */
public record NpcAnswer(int id, List<AnswerAction> actions) {

    public NpcAnswer {
        actions = List.copyOf(actions);
    }
}
