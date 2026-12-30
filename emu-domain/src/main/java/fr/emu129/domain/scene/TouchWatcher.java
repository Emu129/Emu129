package fr.emu129.domain.scene;

import fr.emu129.domain.character.CharacterId;

/** Suit ceux qui touchent un objet du décor d'une carte : un levier qu'on actionne, un socle qu'on examine. */
@FunctionalInterface
public interface TouchWatcher {

    /** Un joueur, à côté de l'objet, vient de le toucher. */
    void touched(CharacterId player);
}
