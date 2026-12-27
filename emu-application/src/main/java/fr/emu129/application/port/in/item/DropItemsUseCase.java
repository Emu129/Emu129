package fr.emu129.application.port.in.item;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.GroundItem;

/** Poser des objets au sol, et ramasser ceux qu'on y trouve. */
public interface DropItemsUseCase {

    /** Pose des exemplaires d'un objet du sac sur une cellule libre, à côté du personnage. */
    InventoryResult drop(CharacterId characterId, long itemId, int quantity);

    /** Ramasse ce qui se trouve là où se tient le personnage ; {@code Done} aussi quand il n'y a rien. */
    InventoryResult pickUp(CharacterId characterId);

    /** Ce qui est au sol sur la carte du personnage. */
    List<GroundItem> itemsAround(CharacterId characterId);
}
