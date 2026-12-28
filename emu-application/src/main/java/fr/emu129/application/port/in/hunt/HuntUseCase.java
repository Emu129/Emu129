package fr.emu129.application.port.in.hunt;

import fr.emu129.domain.character.CharacterId;

/** Les traques : un joueur demande une cible de l'autre cité, et doit la battre dans une agression. */
public interface HuntUseCase {

    /** Il entre en jeu : son client doit savoir qui il chasse. */
    void enterGame(CharacterId characterId);

    /** Il quitte le jeu : sa recherche s'arrête, son contrat reste. */
    void leaveGame(CharacterId characterId);

    /** Il cherche une cible ; s'il ne le peut pas, il sait pourquoi. */
    void search(CharacterId characterId);

    void cancel(CharacterId characterId);

    /** Il accepte la cible qui lui est réservée. */
    void accept(CharacterId characterId);
}
