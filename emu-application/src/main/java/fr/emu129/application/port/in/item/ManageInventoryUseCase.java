package fr.emu129.application.port.in.item;

import fr.emu129.domain.character.CharacterId;

/** Le joueur range, équipe, utilise ou jette ses objets. */
public interface ManageInventoryUseCase {

    /**
     * @param position emplacement du client (0 amulette, 1 arme…), -1 pour le sac
     */
    InventoryResult moveItem(CharacterId characterId, long itemId, int position);

    InventoryResult destroyItem(CharacterId characterId, long itemId, int quantity);

    /** Consomme un exemplaire d'un objet à usage unique du sac (pain, potion…) et en applique les effets. */
    InventoryResult useItem(CharacterId characterId, long itemId);
}
