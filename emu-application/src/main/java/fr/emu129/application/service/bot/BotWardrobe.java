package fr.emu129.application.service.bot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemTemplate;

/** De quoi habiller un bot comme un joueur de son niveau : une panoplie, complétée par une coiffe et une cape. */
final class BotWardrobe {

    private static final int MIN_PIECES = 3;
    /** On hésite entre les quelques meilleures panoplies de son niveau. */
    private static final int CHOICE = 10;
    private static final int MISSING_PIECE_ONE_IN = 8;
    /** La condition de classe : réservé à une seule d'entre elles. */
    private static final String BREED_CRITERION = "PG";
    private static final List<EquipmentSlot> VISIBLE = List.of(EquipmentSlot.HAT, EquipmentSlot.CAPE);

    private final ItemTemplateRepository templates;
    private final RandomGenerator random;
    private List<Outfit> outfits;

    BotWardrobe(ItemTemplateRepository templates, RandomGenerator random) {
        this.templates = Objects.requireNonNull(templates, "templates");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Rien d'équipé si aucune panoplie n'est à sa portée. */
    Inventory dress(int level, Supplier<ItemId> ids) {
        List<Outfit> worn = known().stream().filter(outfit -> outfit.level() <= level).toList();
        if (worn.isEmpty()) {
            return Inventory.EMPTY;
        }
        List<Outfit> best = worn.subList(Math.max(0, worn.size() - CHOICE), worn.size());
        Map<EquipmentSlot, ItemTemplate> pieces = new EnumMap<>(EquipmentSlot.class);
        pick(best).pieces().forEach((slot, piece) -> {
            if (random.nextInt(MISSING_PIECE_ONE_IN) != 0) {
                pieces.put(slot, piece);
            }
        });
        for (EquipmentSlot slot : VISIBLE) {
            if (!pieces.containsKey(slot)) {
                Optional.ofNullable(pick(best).pieces().get(slot)).ifPresent(piece -> pieces.put(slot, piece));
            }
        }
        return new Inventory(pieces.entrySet().stream()
                .map(piece -> new Item(ids.get(), piece.getValue(), 1, Optional.of(piece.getKey()),
                        bound(piece.getValue().roll(random))))
                .toList());
    }

    /** Lié à lui : il ne pourra ni le vendre ni le donner. */
    static List<ItemEffect> bound(List<ItemEffect> effects) {
        return Stream.concat(effects.stream(), Stream.of(ItemEffect.fixed(ItemEffect.BOUND, 1))).toList();
    }

    private Outfit pick(List<Outfit> choice) {
        return choice.get(random.nextInt(choice.size()));
    }

    /** Lues une fois, au premier bot. */
    private synchronized List<Outfit> known() {
        if (outfits == null) {
            outfits = templates.findSetsNamed("").stream().map(this::outfitOf)
                    .filter(outfit -> outfit.pieces().size() >= MIN_PIECES)
                    .sorted(Comparator.comparingInt(Outfit::level)).toList();
        }
        return outfits;
    }

    private Outfit outfitOf(ItemSet set) {
        Map<Integer, ItemTemplate> found = templates.findByIds(set.templateIds());
        List<ItemTemplate> wearable = new ArrayList<>(found.values());
        wearable.removeIf(template -> template.superType().slots().isEmpty()
                || template.conditions().expression().contains(BREED_CRITERION));
        wearable.sort(Comparator.comparingInt(ItemTemplate::id));
        Map<EquipmentSlot, ItemTemplate> pieces = new EnumMap<>(EquipmentSlot.class);
        wearable.forEach(template -> template.superType().slots().stream().sorted()
                .filter(slot -> !pieces.containsKey(slot)).findFirst()
                .ifPresent(slot -> pieces.put(slot, template)));
        int level = wearable.stream().mapToInt(ItemTemplate::level).max().orElse(0);
        return new Outfit(level, Collections.unmodifiableMap(pieces));
    }

    private record Outfit(int level, Map<EquipmentSlot, ItemTemplate> pieces) {
    }
}
