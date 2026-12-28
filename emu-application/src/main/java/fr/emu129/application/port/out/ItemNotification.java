package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.SpellBoost;
import fr.emu129.domain.item.WornItemSet;

/** Ce qui change dans l'inventaire du joueur : objets, kamas, pods, familiers. */
public sealed interface ItemNotification extends GameNotification {

    /** Un objet apparaît dans l'inventaire du joueur. */
    record ItemAdded(Item item) implements ItemNotification {
        public ItemAdded {
            Objects.requireNonNull(item, "item");
        }
    }

    /** Les effets d'un objet du joueur changent (Obvijevan associé, nourri…) : le client le remplace. */
    record ItemChanged(Item item) implements ItemNotification {
        public ItemChanged {
            Objects.requireNonNull(item, "item");
        }
    }

    /** Le nombre d'exemplaires d'un objet du joueur change. */
    record ItemQuantityChanged(ItemId itemId, int quantity) implements ItemNotification {
        public ItemQuantityChanged {
            Objects.requireNonNull(itemId, "itemId");
        }
    }

    /** Un objet du joueur est porté ailleurs, ou rangé dans le sac (emplacement vide). */
    record ItemMoved(ItemId itemId, Optional<EquipmentSlot> slot) implements ItemNotification {
        public ItemMoved {
            Objects.requireNonNull(itemId, "itemId");
            Objects.requireNonNull(slot, "slot");
        }
    }

    /**
     * Les objets portés d'une panoplie changent : ceux qui restent portés et le bonus qu'ils donnent. Aucun
     * modèle quand le joueur n'en porte plus.
     */
    record SpellBoosted(SpellBoost boost) implements ItemNotification {
        public SpellBoosted {
            Objects.requireNonNull(boost, "boost");
        }
    }

    record ItemSetChanged(int setId, List<Integer> wornTemplateIds, List<ItemEffect> bonus)
            implements ItemNotification {
        public ItemSetChanged {
            wornTemplateIds = List.copyOf(wornTemplateIds);
            bonus = List.copyOf(bonus);
        }

        public static ItemSetChanged of(WornItemSet worn) {
            return new ItemSetChanged(worn.set().id(), worn.templateIds(), worn.bonus());
        }

        public static ItemSetChanged removed(int setId) {
            return new ItemSetChanged(setId, List.of(), List.of());
        }
    }

    /** Un objet du joueur disparaît. */
    record ItemRemoved(ItemId itemId) implements ItemNotification {
        public ItemRemoved {
            Objects.requireNonNull(itemId, "itemId");
        }
    }

    /** Le joueur reçoit des objets (message dans la discussion). */
    record ItemsReceived(int templateId, int quantity) implements ItemNotification {
    }

    /** Le joueur reçoit des kamas (message dans la discussion). */
    /** Objets remis à un PNJ (quête) : « Tu as perdu %1 '%2'. » */
    record ItemsGiven(int templateId, int quantity) implements ItemNotification {
    }

    /** Un objet favori ne quitte pas l'inventaire et ne se détruit pas. */
    record FavoriteItemKept() implements ItemNotification {
    }

    record KamasReceived(long amount) implements ItemNotification {
    }

    /** Pods utilisés et transportables du joueur. */
    record PodsChanged(int used, int max) implements ItemNotification {
    }

    /** Son arme éthérée, usée jusqu'au bout, vient de disparaître. */
    record WeaponVanished() implements ItemNotification {
    }

    /** Une arme à deux mains et un bouclier ne se portent pas ensemble : il a dû lâcher le premier des deux. */
    record HandsFreed(ItemSuperType released) implements ItemNotification {
    }

    /** La table du chanil s'ouvre. */
    record KennelOpened(int npcActorId) implements ItemNotification {
    }

    /** Le familier du joueur réagit : content, affamé, oublié, mort… */
    record PetReacted(Pets.Reaction reaction) implements ItemNotification {
        public PetReacted {
            Objects.requireNonNull(reaction, "reaction");
        }
    }

    /** La table où ressusciter un familier s'ouvre auprès de ce PNJ. */
    record PetResurrectionOpened(int npcActorId) implements ItemNotification {
    }
}
