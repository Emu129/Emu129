package fr.emu129.application.port.in.item;

import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;

/** Le joueur range, équipe, utilise ou jette ses objets. */
public interface ManageInventoryUseCase {

    /**
     * @param position emplacement du client (0 amulette, 1 arme…), -1 pour le sac
     */
    InventoryResult moveItem(CharacterId characterId, long itemId, int position);

    InventoryResult destroyItem(CharacterId characterId, long itemId, int quantity);

    /**
     * Consomme un exemplaire d'un objet à usage unique du sac (pain, potion…) et en applique les effets, s'il sert
     * à quelque chose.
     *
     * @param cellId cellule visée (fée d'artifice) ; vide pour un objet qu'on utilise sur soi
     */
    InventoryResult useItem(CharacterId characterId, long itemId, OptionalInt cellId);

    /** Dissocie l'objet d'apparat appliqué à cet objet (bouton « Dissocier » du client) et le rend au sac. */
    InventoryResult dissociateItem(CharacterId characterId, long itemId);

    /** Un objet qu'on utilise sur soi. */
    default InventoryResult useItem(CharacterId characterId, long itemId) {
        return useItem(characterId, itemId, OptionalInt.empty());
    }
}
