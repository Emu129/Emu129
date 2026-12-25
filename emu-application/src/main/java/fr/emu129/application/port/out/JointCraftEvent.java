package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.item.Item;

/** Ce que voit un joueur du travail à deux : les artisans de la carte, puis l'atelier partagé. */
public sealed interface JointCraftEvent {

    /** Le mode public du joueur est activé ou désactivé. */
    record PublicModeChanged(boolean enabled) implements JointCraftEvent {
    }

    /** Ce que cet artisan peut faire là où il est ; plus rien si la liste est vide. */
    record CrafterSkillsChanged(CharacterId crafter, List<Integer> skillIds) implements JointCraftEvent {
        public CrafterSkillsChanged {
            Objects.requireNonNull(crafter, "crafter");
            skillIds = List.copyOf(skillIds);
        }
    }

    /**
     * Un joueur propose à l'autre de travailler ensemble.
     *
     * @param asCrafter vrai pour l'artisan, faux pour son client
     */
    record Requested(CharacterId initiator, CharacterId target, boolean asCrafter) implements JointCraftEvent {
        public Requested {
            Objects.requireNonNull(initiator, "initiator");
            Objects.requireNonNull(target, "target");
        }
    }

    /** L'atelier partagé s'ouvre. */
    record Opened(boolean asCrafter, int slots, int skillId) implements JointCraftEvent {
    }

    /** Des exemplaires sont mis dans un paiement, ou repris (quantité 0) ; own : le joueur est celui qui paie. */
    record PaymentItemChanged(boolean own, CraftPayment payment, Item item, int quantity) implements JointCraftEvent {
        public PaymentItemChanged {
            Objects.requireNonNull(payment, "payment");
            Objects.requireNonNull(item, "item");
        }
    }

    /** Kamas d'un paiement. */
    record PaymentKamasChanged(CraftPayment payment, long kamas) implements JointCraftEvent {
        public PaymentKamasChanged {
            Objects.requireNonNull(payment, "payment");
        }
    }

    /** L'objet est fabriqué ou amélioré ; partner : l'autre joueur. */
    record Succeeded(Item item, CharacterName partner, boolean asCrafter) implements JointCraftEvent {
        public Succeeded {
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(partner, "partner");
        }
    }
}
