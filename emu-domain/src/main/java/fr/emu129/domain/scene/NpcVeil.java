package fr.emu129.domain.scene;

import fr.emu129.domain.character.CharacterId;

/** Cache un PNJ d'un module à une partie des joueurs. */
@FunctionalInterface
public interface NpcVeil {

    boolean hidesFrom(CharacterId player);
}
