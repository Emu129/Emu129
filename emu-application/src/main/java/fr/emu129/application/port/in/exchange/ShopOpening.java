package fr.emu129.application.port.in.exchange;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.item.ItemTemplate;

/** Ouverture de l'étal d'un PNJ marchand. */
public sealed interface ShopOpening {

    /** @param offered objets vendus, dans l'ordre de l'étal */
    record Opened(int npcActorId, List<Offer> offered) implements ShopOpening {
        public Opened {
            offered = List.copyOf(offered);
        }
    }

    /**
     * Un objet de l'étal et son prix.
     *
     * @param token objet qui sert de monnaie ; vide pour des kamas
     */
    record Offer(ItemTemplate item, int price, OptionalInt token) {

        public Offer {
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(token, "token");
        }

        /** Au prix du jeu, en kamas. */
        public static Offer inKamas(ItemTemplate item) {
            return new Offer(item, item.price(), OptionalInt.empty());
        }
    }

    /** PNJ absent de la carte, qui ne vend rien, ou joueur déjà occupé. */
    record Refused(String reason) implements ShopOpening {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
