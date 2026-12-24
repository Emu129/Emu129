package fr.emu129.domain.item;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Trousseau de clefs : il porte une clef par donjon, chacune dans un effet que le client affiche par son nom. Une clef
 * utilisée quitte le trousseau ; elles y reviennent toutes le lendemain.
 */
public final class Keyring {

    public static final int TEMPLATE_ID = 10_207;
    /** Effet du client « une clef du trousseau » : sa valeur est le modèle de la clef. */
    public static final int KEY_EFFECT = 814;

    private Keyring() {
    }

    /** Vrai si un trousseau du sac porte encore cette clef aujourd'hui. */
    public static boolean holds(Inventory inventory, int keyTemplateId, LocalDate today) {
        return find(inventory, keyTemplateId, today).isPresent();
    }

    /** Utilise cette clef d'un trousseau du sac ; vide si aucun ne la porte encore aujourd'hui. */
    public static Optional<InventoryChange> use(Inventory inventory, int keyTemplateId, LocalDate today) {
        return find(inventory, keyTemplateId, today).map(keyring -> {
            List<ItemEffect> effects = new ArrayList<>(currentEffects(keyring, today).stream()
                    .filter(effect -> effect.effectId() != ItemEffect.KEYRING_DAY && !isKey(effect, keyTemplateId))
                    .toList());
            effects.add(ItemEffect.fixed(ItemEffect.KEYRING_DAY, Math.toIntExact(today.toEpochDay())));
            return new InventoryChange.EffectsChanged(keyring.id(), effects);
        });
    }

    /** Rend leurs clefs aux trousseaux entamés un autre jour. */
    public static List<InventoryChange.EffectsChanged> recharge(Inventory inventory, LocalDate today) {
        return inventory.items().stream()
                .filter(item -> item.template().id() == TEMPLATE_ID && spentBefore(item, today))
                .map(item -> new InventoryChange.EffectsChanged(item.id(), item.template().effects()))
                .toList();
    }

    private static Optional<Item> find(Inventory inventory, int keyTemplateId, LocalDate today) {
        return inventory.items().stream()
                .filter(item -> item.template().id() == TEMPLATE_ID && !item.isEquipped())
                .filter(item -> currentEffects(item, today).stream().anyMatch(effect -> isKey(effect, keyTemplateId)))
                .findFirst();
    }

    private static List<ItemEffect> currentEffects(Item keyring, LocalDate today) {
        return spentBefore(keyring, today) ? keyring.template().effects() : keyring.effects();
    }

    private static boolean spentBefore(Item keyring, LocalDate today) {
        return keyring.effects().stream().anyMatch(effect -> effect.effectId() == ItemEffect.KEYRING_DAY
                && effect.min() != today.toEpochDay());
    }

    private static boolean isKey(ItemEffect effect, int keyTemplateId) {
        return effect.effectId() == KEY_EFFECT && effect.min() == keyTemplateId;
    }
}
