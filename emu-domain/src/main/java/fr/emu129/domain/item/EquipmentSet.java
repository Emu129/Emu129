package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Un ensemble de l'« Équipement rapide » du client Dofus Retro : une photo de ce que le personnage portait, sous un
 * nom et une icône, à rééquiper d'un coup.
 *
 * @param number numéro de l'emplacement dans la fenêtre, de 0 à {@link #MAX_SETS} - 1
 * @param icon   numéro de l'icône du client, de 1 à {@link #ICONS}
 * @param pieces objets de l'ensemble, un par emplacement au plus
 */
public record EquipmentSet(int number, int icon, String name, List<Piece> pieces) {

    public static final int MAX_SETS = 24;
    public static final int ICONS = 40;
    /** Le nom voyage dans un paquet dont les champs sont séparés par des « | ». */
    private static final Pattern NAME = Pattern.compile("[\\p{IsLatin}0-9 _.!?:;,'-]{3,20}");

    public EquipmentSet {
        Objects.requireNonNull(name, "name");
        pieces = List.copyOf(pieces);
        if (!isNumber(number) || !isIcon(icon) || !isName(name)) {
            throw new IllegalArgumentException("Invalid equipment set " + number + ", icon " + icon + ": " + name);
        }
        if (pieces.stream().map(Piece::slot).distinct().count() != pieces.size()) {
            throw new IllegalArgumentException("Two pieces in the same slot of set " + number);
        }
    }

    public static boolean isNumber(int number) {
        return number >= 0 && number < MAX_SETS;
    }

    public static boolean isIcon(int icon) {
        return icon >= 1 && icon <= ICONS;
    }

    public static boolean isName(String name) {
        return NAME.matcher(name).matches() && !name.isBlank();
    }

    /** Un ensemble fait de tout ce qui est porté. */
    public static EquipmentSet of(int number, int icon, String name, Inventory inventory) {
        return new EquipmentSet(number, icon, name, wornPieces(inventory));
    }

    public EquipmentSet renamed(int newIcon, String newName) {
        return new EquipmentSet(number, newIcon, newName, pieces);
    }

    /** Le même ensemble, avec ce qui est porté maintenant. */
    public EquipmentSet withEquipmentOf(Inventory inventory) {
        return new EquipmentSet(number, icon, name, wornPieces(inventory));
    }

    /** Les pièces dont l'emplacement est resté vide dans cet inventaire. */
    public List<Piece> missingFrom(Inventory inventory) {
        return pieces.stream().filter(piece -> inventory.equippedIn(piece.slot()).isEmpty()).toList();
    }

    private static List<Piece> wornPieces(Inventory inventory) {
        return inventory.items().stream().filter(item -> item.isEquipped() && !item.isBoost())
                .map(item -> new Piece(item.slot().orElseThrow(), item.id(), item.template().id(), item.effects()))
                .sorted(Comparator.comparing(Piece::slot))
                .toList();
    }

    /**
     * Ce qu'il faut changer pour ne porter que cet ensemble : le reste retourne dans le sac. Chaque objet est pris
     * tel qu'il était, sinon un autre du même modèle. Un objet dont un autre remplit les conditions est porté après
     * lui, quel que soit leur ordre ; une pièce introuvable ou impossible à porter laisse son emplacement vide.
     *
     * @return changements de l'inventaire, dans l'ordre
     */
    public List<InventoryChange> fit(Inventory inventory, Wearer wearer) {
        List<InventoryChange> changes = new ArrayList<>();
        Inventory current = inventory;
        for (Item worn : inventory.items().stream().filter(item -> item.isEquipped() && !item.isBoost()).toList()) {
            if (pieces.stream().noneMatch(piece -> worn.slot().equals(Optional.of(piece.slot())) && piece.is(worn))) {
                List<InventoryChange> step = moved(current.move(worn.id(), Optional.empty(), wearer)).orElseThrow();
                changes.addAll(step);
                current = current.after(step);
            }
        }
        List<Piece> waiting = new ArrayList<>();
        for (Piece piece : pieces) {
            if (current.equippedIn(piece.slot()).isEmpty()) {
                waiting.add(piece);
            }
        }
        Map<Piece, ItemId> chosen = choose(waiting, current);
        waiting.retainAll(chosen.keySet());
        boolean progress = true;
        while (progress) {
            progress = false;
            for (Piece piece : List.copyOf(waiting)) {
                Optional<List<InventoryChange>> step = moved(
                        current.move(chosen.get(piece), Optional.of(piece.slot()), wearer));
                if (step.isPresent()) {
                    changes.addAll(step.get());
                    current = current.after(step.get());
                    waiting.remove(piece);
                    progress = true;
                }
            }
        }
        return changes;
    }

    /** L'objet du sac à porter pour chaque pièce : d'abord les mêmes objets, puis ceux du même modèle. */
    private static Map<Piece, ItemId> choose(List<Piece> wanted, Inventory inventory) {
        Map<Piece, ItemId> chosen = new HashMap<>();
        Map<ItemId, Integer> left = new HashMap<>();
        List<Item> bag = inventory.items().stream().filter(item -> !item.isEquipped()).toList();
        bag.forEach(item -> left.put(item.id(), item.quantity()));
        for (Likeness likeness : Likeness.values()) {
            for (Piece piece : wanted) {
                if (!chosen.containsKey(piece)) {
                    bag.stream().filter(item -> left.get(item.id()) > 0 && likeness.between(piece, item)).findFirst()
                            .ifPresent(item -> {
                                chosen.put(piece, item.id());
                                left.merge(item.id(), -1, Integer::sum);
                            });
                }
            }
        }
        return chosen;
    }

    private static Optional<List<InventoryChange>> moved(Inventory.MoveResult result) {
        return result instanceof Inventory.MoveResult.Moved done ? Optional.of(done.changes()) : Optional.empty();
    }

    /** À quel point un objet du sac est celui de l'ensemble, du plus sûr au moins sûr. */
    private enum Likeness {
        SAME_ITEM {
            @Override
            boolean between(Piece piece, Item item) {
                return piece.itemId().equals(item.id()) && SAME_TEMPLATE.between(piece, item);
            }
        },
        SAME_EFFECTS {
            @Override
            boolean between(Piece piece, Item item) {
                return piece.effects().equals(item.effects()) && SAME_TEMPLATE.between(piece, item);
            }
        },
        SAME_TEMPLATE {
            @Override
            boolean between(Piece piece, Item item) {
                return piece.templateId() == item.template().id();
            }
        };

        abstract boolean between(Piece piece, Item item);
    }

    /**
     * Un objet de l'ensemble, tel qu'il était à l'enregistrement. Son identifiant peut avoir changé depuis : un objet
     * rangé rejoint une pile identique, et en ressort sous un autre.
     */
    public record Piece(EquipmentSlot slot, ItemId itemId, int templateId, List<ItemEffect> effects) {

        public Piece {
            Objects.requireNonNull(slot, "slot");
            Objects.requireNonNull(itemId, "itemId");
            effects = List.copyOf(effects);
        }

        private boolean is(Item item) {
            return Likeness.SAME_ITEM.between(this, item) || Likeness.SAME_EFFECTS.between(this, item);
        }
    }
}
