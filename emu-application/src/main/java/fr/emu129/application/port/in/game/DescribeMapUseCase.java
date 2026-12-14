package fr.emu129.application.port.in.game;

import fr.emu129.domain.character.CharacterId;

/** Ce qu'un joueur voit sur sa carte une fois celle-ci chargée. */
public interface DescribeMapUseCase {

    MapContents describeMapOf(CharacterId characterId);
}
