package fr.emu129.domain.item;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Ce qu'on fait d'un Obvijevan : l'associer à un objet porté, le nourrir, changer son apparence, le dissocier.
 * Chaque opération décrit les changements d'inventaire, sans rien modifier.
 */
public final class LivingItems {

    private LivingItems() {
    }

    /**
     * Associe un Obvijevan du sac à l'objet porté à cet emplacement : l'objet prend ses effets (et son
     * apparence), l'Obvijevan quitte le sac. L'objet doit être du type que l'Obvijevan affectionne.
     */
    public static Result associate(Inventory inventory, ItemId livingId, EquipmentSlot slot) {
        Optional<Item> found = inventory.find(livingId).filter(LivingItem::isLivingItem);
        if (found.isEmpty() || found.get().isEquipped()) {
            return new Result.Refused(Reason.UNKNOWN_ITEM);
        }
        Item living = found.get();
        LivingItem state = LivingItem.of(living).orElseThrow();
        Optional<Item> host = inventory.equippedIn(slot);
        if (host.isEmpty() || host.get().template().typeId() != state.itemType()
                || LivingItem.isLivingItem(host.get())) {
            return new Result.Refused(Reason.NO_EQUIPPED_HOST);
        }
        if (LivingItem.isAssociated(host.get()) || host.get().appearance().isPresent()) {
            return new Result.Refused(Reason.ALREADY_ASSOCIATED);
        }
        if (!exchangeable(host.get())) {
            return new Result.Refused(Reason.HOST_NOT_EXCHANGEABLE);
        }
        List<InventoryChange> changes = new ArrayList<>(inventory.remove(livingId, 1).orElseThrow());
        changes.add(new InventoryChange.EffectsChanged(host.get().id(),
                AccountBond.lend(living, state.associatedTo(host.get().effects()))));
        return new Result.Changed(changes);
    }

    /**
     * Sépare l'Obvijevan de son objet : l'objet retrouve ses effets et son apparence, l'Obvijevan revient dans le
     * sac avec son niveau, son apparence et son humeur.
     *
     * @param templates modèle de l'Obvijevan (effet 970), qu'il faut recréer
     */
    public static Result dissociate(Inventory inventory, ItemId hostId, Instant now, TemplateLookup templates) {
        Optional<Item> host = inventory.find(hostId).filter(LivingItem::isAssociated);
        if (host.isEmpty()) {
            return new Result.Refused(Reason.NOT_ASSOCIATED);
        }
        LivingItem state = LivingItem.of(host.get()).orElseThrow().at(now);
        Optional<ItemTemplate> template = templates.find(state.templateId()).filter(LivingItem::isLivingTemplate);
        if (template.isEmpty()) {
            return new Result.Refused(Reason.NOT_ASSOCIATED);
        }
        List<InventoryChange> changes = new ArrayList<>();
        changes.add(new InventoryChange.EffectsChanged(host.get().id(),
                AccountBond.withoutLoan(LivingItem.withoutLivingEffects(host.get().effects()))));
        changes.addAll(inventory.add(template.get(), 1,
                withBond(state, AccountBond.lentTo(host.get().effects()))));
        return new Result.Changed(changes);
    }

    /**
     * Nourrit l'Obvijevan d'un objet avec un objet du sac du type qu'il affectionne, qui disparaît (un exemplaire).
     */
    public static Result feed(Inventory inventory, ItemId hostId, ItemId foodId, Instant now) {
        Optional<Item> host = inventory.find(hostId).filter(LivingItem::isAssociated);
        if (host.isEmpty()) {
            return new Result.Refused(Reason.NOT_ASSOCIATED);
        }
        LivingItem state = LivingItem.of(host.get()).orElseThrow();
        Optional<Item> food = inventory.find(foodId);
        if (food.isEmpty() || food.get().id().equals(hostId) || !food.get().canLeaveBag()
                || food.get().template().typeId() != state.itemType() || LivingItem.isAlive(food.get())
                || !exchangeable(food.get())) {
            return new Result.Refused(Reason.WRONG_FOOD);
        }
        if (!state.acceptsMealAt(now)) {
            return new Result.Refused(Reason.NOT_HUNGRY);
        }
        LivingItem fed = state.fedAt(now, food.get().template().level());
        List<InventoryChange> changes = new ArrayList<>(inventory.remove(foodId, 1).orElseThrow());
        changes.add(new InventoryChange.EffectsChanged(hostId, fed.associatedTo(host.get().effects())));
        return new Result.Changed(changes);
    }

    /** Change l'apparence d'un objet vivant (associé ou non) parmi celles que son niveau a débloquées. */
    public static Result changeSkin(Inventory inventory, ItemId itemId, int skin, Instant now) {
        Optional<Item> item = inventory.find(itemId);
        Optional<LivingItem> state = item.flatMap(LivingItem::of);
        if (state.isEmpty()) {
            return new Result.Refused(Reason.UNKNOWN_ITEM);
        }
        Optional<LivingItem> changed = state.get().at(now).withSkin(skin);
        if (changed.isEmpty()) {
            return new Result.Refused(Reason.SKIN_LOCKED);
        }
        return new Result.Changed(List.of(new InventoryChange.EffectsChanged(itemId, effectsOf(item.get(),
                changed.get()))));
    }

    /**
     * Met à jour l'humeur de chaque objet vivant (maigre après trois jours sans repas, plus obèse douze heures après
     * le dernier).
     */
    public static List<InventoryChange.EffectsChanged> refreshMoods(Inventory inventory, Instant now) {
        List<InventoryChange.EffectsChanged> changes = new ArrayList<>();
        for (Item item : inventory.items()) {
            LivingItem.of(item).ifPresent(state -> {
                LivingItem current = state.at(now);
                if (current.mood() != state.mood()) {
                    changes.add(new InventoryChange.EffectsChanged(item.id(), effectsOf(item, current)));
                }
            });
        }
        return changes;
    }

    private static List<ItemEffect> effectsOf(Item item, LivingItem state) {
        return LivingItem.isLivingItem(item) ? withBond(state, AccountBond.ownOf(item.effects()))
                : state.associatedTo(item.effects());
    }

    private static List<ItemEffect> withBond(LivingItem state, List<ItemEffect> bond) {
        return Stream.concat(state.effects().stream(), bond.stream()).toList();
    }

    private static boolean exchangeable(Item item) {
        return item.effects().stream().noneMatch(effect -> effect.effectId() == LivingItem.NOT_EXCHANGEABLE_EFFECT);
    }

    /** Modèles d'objets, par identifiant. */
    @FunctionalInterface
    public interface TemplateLookup {
        Optional<ItemTemplate> find(int templateId);
    }

    /** Issue d'une opération sur un objet vivant. */
    public sealed interface Result {

        record Changed(List<InventoryChange> changes) implements Result {
            public Changed {
                changes = List.copyOf(changes);
            }
        }

        record Refused(Reason reason) implements Result {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }
    }

    public enum Reason {
        UNKNOWN_ITEM,
        /** Pas d'objet porté du type que l'Obvijevan affectionne à cet emplacement (ERROR_161 du client). */
        NO_EQUIPPED_HOST,
        /** L'objet porté n'est pas échangeable (ERROR_162). */
        HOST_NOT_EXCHANGEABLE,
        /** L'objet porté a déjà un Obvijevan. */
        ALREADY_ASSOCIATED,
        /** L'objet n'a pas d'Obvijevan associé. */
        NOT_ASSOCIATED,
        /** L'objet donné ne se mange pas : autre type, porté, vivant ou non échangeable. */
        WRONG_FOOD,
        /** Obèse, il ne veut plus rien avaler pour le moment (ERROR_163). */
        NOT_HUNGRY,
        /** Apparence pas encore débloquée par son niveau. */
        SKIN_LOCKED
    }
}
