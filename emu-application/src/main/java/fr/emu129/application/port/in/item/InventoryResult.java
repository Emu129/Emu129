package fr.emu129.application.port.in.item;

import java.util.Objects;

/** Issue d'une action du joueur sur ses objets ; en cas de réussite, les changements lui ont été envoyés. */
public sealed interface InventoryResult {

    record Done() implements InventoryResult {
    }

    /** Le document s'est ouvert ; il reste dans le sac. */
    record Read() implements InventoryResult {
    }

    record Refused(Reason reason) implements InventoryResult {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }

    enum Reason {
        NOT_IN_GAME,
        UNKNOWN_ITEM,
        WRONG_SLOT,
        LEVEL_TOO_LOW,
        CONDITIONS_NOT_MET,
        /** Le joueur sait déjà pourquoi : un message le lui a dit. */
        EXPLAINED,
        ALREADY_EQUIPPED,
        /** L'objet ne s'utilise pas (ou pas encore), ou pas en combat. */
        NOT_USABLE,
        /** L'objet ne servirait à rien (vie pleine, sort déjà connu…) : il n'est pas consommé. */
        USELESS,
        /** La carte l'interdit (potion de rappel là où la téléportation l'est) : il n'est pas consommé. */
        FORBIDDEN_ON_MAP,
        /**
         * Un Obvijevan ne se porte pas : il s'associe à un objet porté du type qu'il affectionne, et il n'y en a pas
         * à cet emplacement.
         */
        LIVING_ITEM_NEEDS_HOST,
        /** Un Obvijevan ne s'associe pas à un objet non échangeable. */
        LIVING_ITEM_HOST_NOT_EXCHANGEABLE,
        /** L'Obvijevan, obèse, ne veut plus rien avaler pour le moment. */
        LIVING_ITEM_NOT_HUNGRY,
        /** Le familier ne mange pas de cette ressource. */
        PET_DISLIKES_FOOD,
        /** L'objet est marqué comme favori : il ne se détruit pas. */
        FAVORITE_ITEM,
        /** Lié à son propriétaire, ou objet de quête : il ne se pose pas au sol. */
        NOT_DROPPABLE,
        /** Aucune cellule libre autour du personnage pour poser l'objet. */
        NO_ROOM_ON_GROUND,
        /** Trop lourd pour ce que le personnage peut encore porter. */
        INVENTORY_FULL
    }
}
