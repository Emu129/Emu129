package fr.emu129.application.port.in.item;

import java.util.Objects;

/** Issue d'une action du joueur sur ses objets ; en cas de réussite, les changements lui ont été envoyés. */
public sealed interface InventoryResult {

    record Done() implements InventoryResult {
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
        ALREADY_EQUIPPED,
        /** L'objet ne s'utilise pas (ou pas encore), ou pas en combat. */
        NOT_USABLE,
        /** L'objet ne servirait à rien (vie pleine, sort déjà connu…) : il n'est pas consommé. */
        USELESS,
        /** La carte l'interdit (potion de rappel là où la téléportation l'est) : il n'est pas consommé. */
        FORBIDDEN_ON_MAP
    }
}
