package fr.emu129.domain.item;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Les dons que la Source accorde à ceux qui la touchent : un seul à la fois, pour deux heures de temps réel. Un don ne
 * compte pas dans les combats entre joueurs.
 */
public final class SourceGift {

    /** « Minutes restantes » : la durée du don sur son modèle, ce qu'il en reste sur l'exemplaire. */
    static final int MINUTES_LEFT_EFFECT = 2196;
    /** « Points de vie en fin de combat » (Don Émeraude). */
    static final int HEALING_EFFECT = 2197;
    /** « Reçu le », sur l'exemplaire, en minutes depuis 1970. */
    static final int RECEIVED_EFFECT = Kennel.RECEIVED_EFFECT;

    private static final int SECONDS_PER_MINUTE = 60;

    private SourceGift() {
    }

    /** Le don que reçoit un joueur à cet instant. */
    public static ItemDraft grant(ItemTemplate template, Instant now) {
        List<ItemEffect> effects = Stream.concat(template.effects().stream(),
                Stream.of(ItemEffect.fixed(RECEIVED_EFFECT, minutesOf(now)))).toList();
        return new ItemDraft(template, 1, Optional.of(EquipmentSlot.SOURCE_GIFT), effects);
    }

    /** Le temps qui reste au don de ce joueur, nul ou négatif s'il est fini ; vide s'il n'en a pas. */
    public static Optional<Duration> remaining(Inventory inventory, Instant now) {
        return inventory.equippedIn(EquipmentSlot.SOURCE_GIFT).map(gift -> Duration.between(now,
                Instant.ofEpochSecond((long) (valueOf(gift.effects(), RECEIVED_EFFECT)
                        + valueOf(gift.template().effects(), MINUTES_LEFT_EFFECT)) * SECONDS_PER_MINUTE)));
    }

    /** Ce qui retire un don fini, ou met à jour les minutes qu'il lui reste ; rien si elles n'ont pas changé. */
    public static List<InventoryChange> update(Inventory inventory, Instant now) {
        Optional<Item> worn = inventory.equippedIn(EquipmentSlot.SOURCE_GIFT);
        if (worn.isEmpty()) {
            return List.of();
        }
        Item gift = worn.get();
        int left = minutesLeft(remaining(inventory, now).orElseThrow());
        if (left <= 0) {
            return List.of(new InventoryChange.Deleted(gift.id()));
        }
        List<ItemEffect> shown = gift.effects().stream().map(effect -> effect.effectId() == MINUTES_LEFT_EFFECT
                ? ItemEffect.fixed(MINUTES_LEFT_EFFECT, left) : effect).toList();
        return shown.equals(gift.effects()) ? List.of()
                : List.of(new InventoryChange.EffectsChanged(gift.id(), shown));
    }

    /** Une minute entamée compte. */
    public static int minutesLeft(Duration left) {
        return Math.toIntExact(Math.ceilDiv(left.toSeconds(), SECONDS_PER_MINUTE));
    }

    /** Les points de vie que son don rend à ce joueur après un combat. */
    public static int healingOf(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.SOURCE_GIFT).map(gift -> valueOf(gift.effects(), HEALING_EFFECT))
                .orElse(0);
    }

    /** Ce que ce joueur porte dans un combat entre joueurs : tout, sauf son don. */
    public static Inventory withoutGift(Inventory inventory) {
        return new Inventory(inventory.items().stream()
                .filter(item -> !item.slot().equals(Optional.of(EquipmentSlot.SOURCE_GIFT))).toList());
    }

    private static int valueOf(List<ItemEffect> effects, int effectId) {
        return effects.stream().filter(effect -> effect.effectId() == effectId).mapToInt(ItemEffect::min)
                .findFirst().orElse(0);
    }

    private static int minutesOf(Instant instant) {
        return Math.toIntExact(instant.getEpochSecond() / SECONDS_PER_MINUTE);
    }
}
