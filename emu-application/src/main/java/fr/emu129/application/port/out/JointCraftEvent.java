package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.scene.MapActor;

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

    /** L'artisan entre dans la liste des artisans de ce métier, ou en sort. */
    record Referenced(int jobId, boolean listed) implements JointCraftEvent {
    }

    /**
     * Un artisan de la liste ouverte.
     *
     * @param mapId      sa carte ; vide s'il ne donne pas sa position, hors d'un atelier et sans rune de métier
     * @param inWorkshop vrai s'il a son outil en main, à quelques pas d'un atelier du métier
     */
    record CrafterListed(MapActor crafter, CharacterJob job, OptionalInt mapId, boolean inWorkshop)
            implements JointCraftEvent {
        public CrafterListed {
            Objects.requireNonNull(crafter, "crafter");
            Objects.requireNonNull(job, "job");
            Objects.requireNonNull(mapId, "mapId");
        }
    }

    /** Un artisan n'est plus dans la liste ouverte. */
    record CrafterUnlisted(CharacterId crafter, int jobId) implements JointCraftEvent {
        public CrafterUnlisted {
            Objects.requireNonNull(crafter, "crafter");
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

    /** L'atelier partagé s'ouvre ; jobLevel : niveau de l'artisan dans le métier. */
    record Opened(boolean asCrafter, int slots, int skillId, int jobLevel) implements JointCraftEvent {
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

    /** L'artisan signera, ou non, ce qu'il fabrique. */
    record SignatureChanged(boolean signed) implements JointCraftEvent {
    }

    /** Un objet du sac qu'un client confie au forgemage, et combien d'exemplaires. */
    record BagItem(Item item, int quantity) {
        public BagItem {
            Objects.requireNonNull(item, "item");
        }
    }

    /**
     * Forgemagie à deux : le sac du client et ce que l'artisan en a posé sur l'établi.
     *
     * @param locked vrai quand le client a validé son sac
     * @param forged l'objet posé sur l'établi
     * @param rune   les runes posées, au nombre de runes
     */
    record ForgeChanged(boolean locked, List<BagItem> bag, Optional<ItemId> forged, Optional<ItemId> rune, int runes)
            implements JointCraftEvent {
        public ForgeChanged {
            bag = List.copyOf(bag);
            Objects.requireNonNull(forged, "forged");
            Objects.requireNonNull(rune, "rune");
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
