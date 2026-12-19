package fr.emu129.application.port.in.item;

import fr.emu129.domain.character.CharacterId;

/**
 * Le joueur s'occupe de ses objets vivants (Obvijevans). L'association passe par le déplacement d'objet : on dépose
 * l'Obvijevan sur l'objet porté (voir {@link ManageInventoryUseCase#moveItem}).
 */
public interface ManageLivingItemsUseCase {

    /**
     * Nourrit l'Obvijevan associé à un objet avec un objet du sac du même type, qui est détruit.
     *
     * @param itemId objet qui porte l'Obvijevan
     * @param foodId objet donné à manger
     */
    InventoryResult feed(CharacterId characterId, long itemId, long foodId);

    /** Sépare l'Obvijevan de l'objet qui le porte ; il revient dans le sac. */
    InventoryResult dissociate(CharacterId characterId, long itemId);

    /** Choisit une apparence parmi celles que le niveau de l'Obvijevan a débloquées (1 à 20). */
    InventoryResult changeSkin(CharacterId characterId, long itemId, int skin);
}
