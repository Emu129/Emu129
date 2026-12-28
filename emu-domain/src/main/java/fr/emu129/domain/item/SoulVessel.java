package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Un objet qui se charge de l'âme des monstres vaincus : un fragment de Dofus, ou le Bouclier des âmes. Il faut le
 * porter avec ses Dofus ; chaque monstre qui lui correspond compte pour son niveau.
 *
 * @param templateId   modèle de l'objet
 * @param capacity     charge à atteindre
 * @param companions   Dofus à porter avec lui
 * @param monsterIds   espèces dont il absorbe l'âme
 * @param objectiveIds objectifs de quête remplis quand on le remet plein, dans l'ordre
 */
public record SoulVessel(int templateId, int capacity, Set<Integer> companions, Set<Integer> monsterIds,
                         List<Integer> objectiveIds) {

    /** « Progression : … % ». Sur un objet possédé : la charge, puis celle à atteindre ; 0 et 0 au début. */
    public static final int PROGRESS_EFFECT = 2146;

    private static final int PER_MILLE = 1000;

    public SoulVessel {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Invalid capacity of soul vessel " + templateId + ": " + capacity);
        }
        companions = Set.copyOf(companions);
        monsterIds = Set.copyOf(monsterIds);
        objectiveIds = List.copyOf(objectiveIds);
    }

    /** L'objet se charge-t-il d'âmes ? */
    public static boolean isVessel(Item item) {
        return progressOf(item).isPresent();
    }

    public static boolean isFull(Item item) {
        return progressOf(item).filter(progress -> perMille(progress) == PER_MILLE).isPresent();
    }

    /** Avancement en millièmes : 1000 quand l'objet est plein. */
    public static int perMille(ItemEffect progress) {
        return progress.max() == 0 ? 0 : (int) ((long) progress.min() * PER_MILLE / progress.max());
    }

    /** Modèles des objets pleins d'âmes que porte ou transporte un joueur. */
    static Set<Integer> fullAmong(List<Item> items) {
        return items.stream().filter(SoulVessel::isFull).map(item -> item.template().id())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * L'exemplaire porté absorbe les âmes qui lui correspondent.
     *
     * @return vide s'il n'est pas porté avec ses Dofus, s'il est plein ou si rien ne lui correspond
     */
    public Optional<InventoryChange.EffectsChanged> absorb(Inventory inventory, List<SoulStone.Soul> souls) {
        Objects.requireNonNull(souls, "souls");
        List<Item> worn = inventory.items().stream().filter(Item::isEquipped).toList();
        Optional<Item> vessel = worn.stream()
                .filter(item -> item.template().id() == templateId && isVessel(item) && !isFull(item)).findFirst();
        Set<Integer> wornIds = worn.stream().map(item -> item.template().id()).collect(Collectors.toSet());
        long gained = souls.stream().filter(soul -> monsterIds.contains(soul.monsterId()))
                .mapToLong(SoulStone.Soul::level).sum();
        if (vessel.isEmpty() || gained == 0 || !wornIds.containsAll(companions)) {
            return Optional.empty();
        }
        int charge = (int) Math.min(capacity, progressOf(vessel.get()).orElseThrow().min() + gained);
        List<ItemEffect> effects = new ArrayList<>(vessel.get().effects());
        effects.replaceAll(effect -> effect.effectId() == PROGRESS_EFFECT
                ? new ItemEffect(PROGRESS_EFFECT, charge, capacity) : effect);
        return Optional.of(new InventoryChange.EffectsChanged(vessel.get().id(), effects));
    }

    private static Optional<ItemEffect> progressOf(Item item) {
        return item.effects().stream().filter(effect -> effect.effectId() == PROGRESS_EFFECT).findFirst();
    }
}
