package fr.emu129.application.port.in.item;

import java.util.OptionalInt;
import java.util.OptionalLong;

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
     * @param targetId joueur de la même carte qui en profite à la place de l'utilisateur ; vide pour soi-même
     * @param cellId   cellule visée (fée d'artifice) ; vide pour un objet qu'on utilise sur soi
     */
    InventoryResult useItem(CharacterId characterId, long itemId, OptionalLong targetId, OptionalInt cellId);

    /** Comme {@link #useItem}, plusieurs fois de suite : on s'arrête dès qu'un exemplaire ne servirait plus à rien. */
    InventoryResult useItems(CharacterId characterId, long itemId, OptionalLong targetId, OptionalInt cellId,
                             int quantity);

    /** Marque un équipement comme favori, ou retire la marque : un favori ne se détruit pas et reste dans le sac. */
    InventoryResult markFavorite(CharacterId characterId, long itemId, boolean favorite);

    /** Un objet qu'on utilise sur soi. */
    default InventoryResult useItem(CharacterId characterId, long itemId) {
        return useItem(characterId, itemId, OptionalLong.empty(), OptionalInt.empty());
    }

    /** Le personnage vient d'arriver en jeu : ses familiers l'accueillent, ou pâtissent d'avoir été oubliés. */
    void welcomeByPets(CharacterId characterId);
}
