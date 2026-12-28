package fr.emu129.application.port.in.social;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.social.Emotes;

/** Attitudes, smileys et orientation : tout ce que les joueurs de la carte voient sans un mot. */
public interface ExpressUseCase {

    /** Les attitudes que ce personnage peut prendre. */
    Emotes emotesOf(CharacterId characterId);

    /**
     * Joue l'attitude ; la même attitude sans avoir bougé entre-temps la termine (se relever, par exemple).
     *
     * @return faux si le personnage ne connaît pas cette attitude ou n'est pas en jeu
     */
    boolean useEmote(CharacterId characterId, int emoteId);

    void showSmiley(CharacterId characterId, int smileyId);

    /** @param direction 0 à 7, dans le sens des aiguilles d'une montre à partir de l'est */
    void turn(CharacterId characterId, int direction);
}
