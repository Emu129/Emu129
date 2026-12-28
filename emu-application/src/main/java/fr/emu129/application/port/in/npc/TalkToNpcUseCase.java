package fr.emu129.application.port.in.npc;

import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.game.TeleportResult;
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

    /**
     * Le client a fini de jouer le scénario d'un jeu.
     *
     * @param outcome résultat qu'il annonce
     * @return la carte où revient le joueur ; vide s'il reste là où il est
     */
    default Optional<TeleportResult.Teleported> finishScenario(CharacterId characterId, int outcome) {
        return Optional.empty();
    }

    /** Le joueur quitte le jeu : sa partie en cours s'arrête là. */
    default void leaveScenario(CharacterId characterId) {
    }
}
