package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.HouseDoor;
import fr.emu129.domain.world.Skill;

/** Objets interactifs de la base monde : types des dessins, compétences, portes des maisons. */
public interface InteractiveObjectRepository {

    /** Type d'objet interactif d'un dessin posé sur une cellule ; vide si le client n'en fait rien. */
    Optional<Integer> findTypeOfGraphic(int gfxId);

    Optional<Skill> findSkill(int skillId);

    Optional<HouseDoor> findHouseDoor(MapPosition door);

    List<HouseDoor> findHouseDoorsOn(int mapId);
}
