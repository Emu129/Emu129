package fr.emu129.application.port.in.exchange;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.item.ItemTemplate;

/** Ouverture de l'étal d'un PNJ marchand. */
public sealed interface ShopOpening {

    /** @param offered objets vendus, dans l'ordre de l'étal */
    record Opened(int npcActorId, List<ItemTemplate> offered) implements ShopOpening {
        public Opened {
            offered = List.copyOf(offered);
        }
    }

    /** PNJ absent de la carte, qui ne vend rien, ou joueur déjà occupé. */
    record Refused(String reason) implements ShopOpening {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
