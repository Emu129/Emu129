package fr.emu129.application.port.in.game;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.MapActor;

/** Ce qu'un joueur voit sur sa carte une fois celle-ci chargée : les personnages présents, lui compris. */
public interface DescribeMapUseCase {

    List<MapActor> describeMapOf(CharacterId characterId);
}
