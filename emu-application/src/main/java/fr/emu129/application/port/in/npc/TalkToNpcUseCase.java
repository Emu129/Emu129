package fr.emu129.application.port.in.npc;

import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;

/** Dialogues avec les PNJ : une question, des réponses au choix, jusqu'à ce que le dialogue se ferme. */
public interface TalkToNpcUseCase {

    /** @param npcActorId identifiant du PNJ sur la carte du joueur */
    DialogStep startDialog(CharacterId characterId, int npcActorId);

    DialogStep answer(CharacterId characterId, int questionId, int answerId);

    void leaveDialog(CharacterId characterId);

    /**
     * Le joueur a choisi le sort qu'un PNJ lui fait oublier.
     *
     * @param spellId sort choisi ; vide s'il y renonce
     */
    default void forgetSpell(CharacterId characterId, OptionalInt spellId) {
    }
}
