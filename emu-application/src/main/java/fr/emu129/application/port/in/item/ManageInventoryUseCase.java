package fr.emu129.application.port.in.item;

import fr.emu129.domain.character.CharacterId;

/** Le joueur range, équipe ou jette ses objets. */
public interface ManageInventoryUseCase {

    /**
     * @param position emplacement du client (0 amulette, 1 arme…), -1 pour le sac
     */
    InventoryResult moveItem(CharacterId characterId, long itemId, int position);

    InventoryResult destroyItem(CharacterId characterId, long itemId, int quantity);
}
