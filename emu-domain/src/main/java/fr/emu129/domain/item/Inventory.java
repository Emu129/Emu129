package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Stats;

/**
 * Les objets d'un personnage : son sac et ce qu'il porte. Chaque opération décrit les changements à
 * sauvegarder et à montrer au joueur, sans modifier l'inventaire lui-même.
 */
public final class Inventory {

    public static final Inventory EMPTY = new Inventory(List.of());

    private final List<Item> items;

    public Inventory(List<Item> items) {
        this.items = List.copyOf(items);
        Set<EquipmentSlot> used = EnumSet.noneOf(EquipmentSlot.class);
        for (Item item : this.items) {
            item.slot().ifPresent(slot -> {
                if (!used.add(slot)) {
                    throw new IllegalArgumentException("Two items in slot " + slot);
                }
            });
        }
    }

    public List<Item> items() {
        return items;
    }

    public Optional<Item> find(ItemId id) {
        return items.stream().filter(item -> item.id().equals(id)).findFirst();
    }

    public Optional<Item> equippedIn(EquipmentSlot slot) {
        return items.stream().filter(item -> item.slot().equals(Optional.of(slot))).findFirst();
    }

    /** Bonus apportés par tout ce qui est porté, panoplies comprises, et malus des malédictions subies. */
    public Stats equipmentStats() {
        return statsOf(items.stream().filter(item -> item.isEquipped() || item.isCurse()).toList());
    }

    /** Bonus de sort des objets de classe portés (effets 281 à 292), par effet et par sort. */
    public List<SpellBoost> spellBoosts() {
        return SpellBoost.of(items.stream().filter(Item::isEquipped).flatMap(item -> item.effects().stream())
                .toList());
    }

    /** Panoplies dont au moins un objet est porté, avec leur bonus. */
    public List<WornItemSet> wornItemSets() {
        return WornItemSet.of(items.stream().filter(Item::isEquipped).toList());
    }

    /** Effets des objets portés, plus les bonus de leurs panoplies selon le nombre d'objets portés de chacune. */
    private static Stats statsOf(List<Item> worn) {
        List<ItemEffect> effects = new ArrayList<>();
        worn.forEach(item -> effects.addAll(item.wornEffects()));
        WornItemSet.of(worn).forEach(set -> effects.addAll(set.bonus()));
        return StatEffect.sum(effects);
    }

    public Accessories accessories() {
        return new Accessories(templateIn(EquipmentSlot.WEAPON), templateIn(EquipmentSlot.HAT),
                templateIn(EquipmentSlot.CAPE), templateIn(EquipmentSlot.PET), templateIn(EquipmentSlot.SHIELD),
                livingLookIn(EquipmentSlot.HAT), livingLookIn(EquipmentSlot.CAPE), follower());
    }

    /** Le dernier prisonnier pris : un seul marche derrière son geôlier. */
    private OptionalInt follower() {
        return items.stream()
                .map(Followers::spriteOf)
                .filter(OptionalInt::isPresent)
                .reduce((earlier, later) -> later)
                .orElse(OptionalInt.empty());
    }

    public int usedPods() {
        return items.stream().mapToInt(Item::totalWeight).sum();
    }

    /** Exemplaires de ce modèle dans le sac (les objets portés ne comptent pas). */
    public int carried(int templateId) {
        return items.stream()
                .filter(item -> !item.isEquipped() && item.template().id() == templateId)
                .mapToInt(Item::quantity)
                .sum();
    }

    /** Nombre d'exemplaires qu'il a, portés compris. */
    public int owned(int templateId) {
        return items.stream().filter(item -> item.template().id() == templateId).mapToInt(Item::quantity).sum();
    }

    /** Nombre d'âmes de chaque espèce dans ses pierres d'âme. */
    public Map<Integer, Integer> souls() {
        return SoulStone.soulsCarried(items);
    }

    /**
     * Les pierres à donner pour fournir ces âmes.
     *
     * @param wanted nombre d'âmes demandées de chaque espèce
     * @return nombre d'exemplaires à donner de chaque pierre
     */
    public Map<ItemId, Integer> stonesFor(Map<Integer, Integer> wanted) {
        return SoulStone.toHandOver(items, wanted);
    }

    /** Range de nouveaux exemplaires dans le sac, sur une pile identique s'il y en a une. */
    public List<InventoryChange> add(ItemTemplate template, int quantity, List<ItemEffect> effects) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
        return stackFor(template, effects)
                .<List<InventoryChange>>map(stack -> List.of(
                        new InventoryChange.QuantityChanged(stack.id(), stack.quantity() + quantity)))
                .orElseGet(() -> List.of(new InventoryChange.Created(
                        new ItemDraft(template, quantity, Optional.empty(), effects))));
    }

    /** Jette ou consomme des exemplaires ; tous si la quantité dépasse ce qu'il y a. */
    public Optional<List<InventoryChange>> remove(ItemId id, int quantity) {
        return find(id).filter(item -> quantity > 0).map(item -> quantity >= item.quantity()
                ? List.of(new InventoryChange.Deleted(id))
                : List.of(new InventoryChange.QuantityChanged(id, item.quantity() - quantity)));
    }

    /**
     * Marque un équipement comme favori, ou retire la marque. Un objet du sac dont la marque change rejoint la pile
     * identique s'il y en a une. Vide si l'objet n'existe pas ou n'est pas un équipement.
     */
    public Optional<List<InventoryChange>> markFavorite(ItemId id, boolean favorite) {
        return find(id).filter(item -> item.template().superType().isEquipment()).map(item -> {
            if (item.isFavorite() == favorite) {
                return List.of();
            }
            List<ItemEffect> effects = item.effectsAsFavorite(favorite);
            Optional<Item> stack = item.isEquipped() ? Optional.empty() : stackFor(item.template(), effects);
            return stack.<List<InventoryChange>>map(identical -> List.of(
                            new InventoryChange.QuantityChanged(identical.id(), identical.quantity() + item.quantity()),
                            new InventoryChange.Deleted(id)))
                    .orElseGet(() -> List.of(new InventoryChange.EffectsChanged(id, effects)));
        });
    }

    /** Comme {@link #move(ItemId, Optional, Wearer)}, pour un personnage dont on ne connaît que le niveau. */
    public MoveResult move(ItemId id, Optional<EquipmentSlot> target, Level level) {
        return move(id, target, Wearer.atLevel(level));
    }

    /**
     * Porte un objet (un seul exemplaire de la pile) ou le range dans le sac. Ce qui occupait déjà
     * l'emplacement retourne dans le sac. Pour porter l'objet, le personnage doit avoir son niveau et
     * remplir ses conditions, avec l'équipement qu'il garde (sans ce que l'objet remplace).
     *
     * @param target emplacement voulu ; vide pour ranger l'objet dans le sac
     */
    public MoveResult move(ItemId id, Optional<EquipmentSlot> target, Wearer wearer) {
        Level level = wearer.level();
        Optional<Item> found = find(id);
        if (found.isEmpty()) {
            return new MoveResult.Refused(MoveResult.Reason.UNKNOWN_ITEM);
        }
        Item item = found.get();
        if (item.isBoost()) {
            return new MoveResult.Refused(MoveResult.Reason.WRONG_SLOT);
        }
        if (target.isEmpty()) {
            return new MoveResult.Moved(item.isEquipped() ? unequip(item) : List.of());
        }
        EquipmentSlot slot = target.get();
        if (!item.template().superType().fits(slot)) {
            return new MoveResult.Refused(MoveResult.Reason.WRONG_SLOT);
        }
        if (item.template().level() > level.value()) {
            return new MoveResult.Refused(MoveResult.Reason.LEVEL_TOO_LOW);
        }
        if (item.slot().equals(target)) {
            return new MoveResult.Moved(List.of());
        }
        Optional<Item> replaced = equippedIn(slot);
        Optional<Item> released = releasedFor(item.template(), slot);
        if (!item.template().conditions().isMetBy(subject(wearer, worn -> !worn.id().equals(id)
                && Stream.concat(replaced.stream(), released.stream())
                        .noneMatch(left -> left.id().equals(worn.id()))))) {
            return new MoveResult.Refused(MoveResult.Reason.CONDITIONS_NOT_MET);
        }
        // Comme un Dofus, un objet de panoplie ne se porte qu'une fois (deux anneaux identiques…).
        if ((item.template().superType() == ItemSuperType.DOFUS || item.template().itemSet().isPresent())
                && items.stream().anyMatch(other ->
                other.isEquipped() && !other.id().equals(id) && other.template().id() == item.template().id())) {
            return new MoveResult.Refused(MoveResult.Reason.ALREADY_EQUIPPED);
        }
        Optional<Item> occupant = equippedIn(slot);
        if (occupant.isPresent() && occupant.get().template().id() == item.template().id()
                && occupant.get().effects().equals(item.effects())) {
            return new MoveResult.Moved(List.of());
        }
        List<InventoryChange> changes = new ArrayList<>();
        occupant.ifPresent(worn -> changes.addAll(unequip(worn)));
        released.ifPresent(worn -> changes.addAll(after(changes).unequip(worn)));
        if (item.quantity() > 1) {
            changes.add(new InventoryChange.QuantityChanged(item.id(), item.quantity() - 1));
            changes.add(new InventoryChange.Created(new ItemDraft(item.template(), 1, target, item.effects())));
        } else {
            changes.add(new InventoryChange.Moved(item.id(), target));
        }
        return new MoveResult.Moved(changes, released);
    }

    /** Ce qu'il doit lâcher pour porter cet objet : son bouclier pour une arme à deux mains, ou l'inverse. */
    private Optional<Item> releasedFor(ItemTemplate template, EquipmentSlot slot) {
        return switch (slot) {
            case WEAPON -> template.twoHanded() ? equippedIn(EquipmentSlot.SHIELD) : Optional.empty();
            case SHIELD -> equippedIn(EquipmentSlot.WEAPON).filter(weapon -> weapon.template().twoHanded());
            default -> Optional.empty();
        };
    }

    /** Le personnage remplit-il les conditions de ce modèle, avec tout ce qu'il porte ? Pour utiliser un objet. */
    public boolean meetsConditions(ItemTemplate template, Wearer wearer) {
        return meetsConditions(template.conditions(), wearer);
    }

    /** Le personnage remplit-il ces conditions, avec tout ce qu'il porte ? */
    public boolean meetsConditions(ItemConditions conditions, Wearer wearer) {
        return conditions.isMetBy(subject(wearer, worn -> true));
    }

    /**
     * Range dans le sac ce que le personnage porte sans en remplir les conditions, par exemple après avoir
     * retiré l'objet dont les bonus les remplissaient. Chaque objet est jugé sans ses propres bonus, et on
     * recommence tant qu'un objet retiré en fait tomber un autre.
     */
    public List<InventoryChange> unequipUnmet(Wearer wearer) {
        List<InventoryChange> changes = new ArrayList<>();
        Inventory current = this;
        Optional<Item> unmet = current.firstUnmet(wearer);
        while (unmet.isPresent()) {
            List<InventoryChange> step = current.unequip(unmet.get());
            changes.addAll(step);
            current = current.after(step);
            unmet = current.firstUnmet(wearer);
        }
        return changes;
    }

    private Optional<Item> firstUnmet(Wearer wearer) {
        return items.stream().filter(item -> item.isEquipped() && !item.isBoost())
                .filter(worn -> worn.template().level() > wearer.level().value()
                        || !worn.template().conditions().isMetBy(subject(wearer, other -> !other.id().equals(worn.id()))))
                .findFirst();
    }

    /** Ce que regardent les conditions, avec les bonus des seuls objets portés retenus. */
    private ConditionSubject subject(Wearer wearer, Predicate<Item> keptEquipment) {
        Stats equipment = statsOf(items.stream().filter(Item::isEquipped).filter(keptEquipment).toList());
        Map<Integer, Integer> owned = items.stream()
                .collect(Collectors.toMap(item -> item.template().id(), Item::quantity, Integer::sum));
        return wearer.with(equipment, owned, SoulStone.soulsCarried(items),
                SoulVessel.fullAmong(items));
    }

    /** Range dans le sac tout ce qui est porté, en empilant les exemplaires identiques ; une friandise mangée reste. */
    public List<InventoryChange> unequipAll() {
        List<InventoryChange> changes = new ArrayList<>();
        Inventory current = this;
        for (Item worn : items.stream().filter(item -> item.isEquipped() && !item.isBoost()).toList()) {
            List<InventoryChange> step = current.unequip(worn);
            changes.addAll(step);
            current = current.after(step);
        }
        return changes;
    }

    /** Modèles des objets portés. */
    public Set<Integer> wornTemplateIds() {
        return items.stream().filter(Item::isEquipped).map(item -> item.template().id())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Commence une friandise. Une seule compte à la fois : elle remplace celle qui était en cours. */
    public List<InventoryChange> startBoost(ItemTemplate template, List<ItemEffect> effects) {
        List<InventoryChange> changes = new ArrayList<>();
        equippedIn(EquipmentSlot.BOOST).ifPresent(current -> changes.add(new InventoryChange.Deleted(current.id())));
        changes.add(new InventoryChange.Created(new ItemDraft(template, 1, Optional.of(EquipmentSlot.BOOST), effects)));
        return changes;
    }

    /** Les effets posés par un PNJ, bons ou mauvais, prennent fin dès le premier combat (la clairvoyance, la fatigue). */
    public List<InventoryChange> dropBlessings() {
        return items.stream()
                .filter(item -> item.template().superType() == ItemSuperType.ROLEPLAY_BUFF || item.isCurse())
                .<InventoryChange>map(item -> new InventoryChange.Deleted(item.id())).toList();
    }

    /** Un combat de moins pour la friandise et la transformation en cours, qui disparaissent après leur dernier. */
    public List<InventoryChange> spendBoostFight() {
        return Stream.of(EquipmentSlot.BOOST, EquipmentSlot.TRANSFORMATION).map(this::spendFightOf)
                .flatMap(List::stream).toList();
    }

    /** Transforme le personnage ; rien s'il l'est déjà : la première malédiction doit finir avant une autre. */
    public List<InventoryChange> startTransformation(ItemTemplate template) {
        return equippedIn(EquipmentSlot.TRANSFORMATION).isPresent() ? List.of()
                : List.of(new InventoryChange.Created(new ItemDraft(template, 1,
                Optional.of(EquipmentSlot.TRANSFORMATION), template.effects())));
    }

    /** Lève la malédiction du personnage. */
    public List<InventoryChange> endTransformation() {
        return equippedIn(EquipmentSlot.TRANSFORMATION)
                .<List<InventoryChange>>map(item -> List.of(new InventoryChange.Deleted(item.id()))).orElse(List.of());
    }

    /**
     * Un combat de moins pour les objets d'apparat qui s'usent, sur les objets portés. Usé, l'objet d'apparat est perdu
     * et l'objet porté retrouve son apparence.
     */
    public List<InventoryChange> wearCosmetics() {
        return items.stream().filter(item -> item.isEquipped() && item.appearance().isPresent())
                .<InventoryChange>flatMap(item -> item.cosmeticResistance().stream().map(resistance ->
                        new InventoryChange.EffectsChanged(item.id(), resistance.min() <= 1
                                ? item.effectsWithAppearance(OptionalInt.empty())
                                : item.effects().stream().map(effect -> effect.equals(resistance)
                                ? new ItemEffect(resistance.effectId(), resistance.min() - 1, resistance.max())
                                : effect).toList())))
                .toList();
    }

    private List<InventoryChange> spendFightOf(EquipmentSlot slot) {
        return equippedIn(slot).<List<InventoryChange>>map(boost -> {
            int left = boost.effects().stream().filter(effect -> effect.effectId() == ItemUse.REMAINING_FIGHTS)
                    .mapToInt(ItemEffect::min).findFirst().orElse(0) - 1;
            return left <= 0 ? List.of(new InventoryChange.Deleted(boost.id()))
                    : List.of(new InventoryChange.EffectsChanged(boost.id(), boost.effects().stream()
                    .map(effect -> effect.effectId() == ItemUse.REMAINING_FIGHTS
                            ? ItemEffect.fixed(ItemUse.REMAINING_FIGHTS, left) : effect).toList()));
        }).orElse(List.of());
    }

    /**
     * L'inventaire une fois ces changements appliqués. Un objet créé y a un identifiant provisoire : le vrai ne lui
     * est donné qu'à la sauvegarde.
     */
    Inventory after(List<InventoryChange> changes) {
        List<Item> result = new ArrayList<>(items);
        for (InventoryChange change : changes) {
            switch (change) {
                case InventoryChange.QuantityChanged changed -> result.replaceAll(item -> item.id().equals(
                        changed.itemId()) ? new Item(item.id(), item.template(), changed.quantity(), item.slot(),
                        item.effects()) : item);
                case InventoryChange.Moved moved -> result.replaceAll(item -> item.id().equals(moved.itemId())
                        ? new Item(item.id(), item.template(), item.quantity(), moved.slot(), item.effects()) : item);
                case InventoryChange.EffectsChanged changed -> result.replaceAll(item -> item.id().equals(
                        changed.itemId()) ? new Item(item.id(), item.template(), item.quantity(), item.slot(),
                        changed.effects()) : item);
                case InventoryChange.Deleted deleted -> result.removeIf(item -> item.id().equals(deleted.itemId()));
                case InventoryChange.Created created -> result.add(created.draft().withId(unusedId(result)));
            }
        }
        return new Inventory(result);
    }

    private static ItemId unusedId(List<Item> items) {
        long id = Long.MAX_VALUE;
        for (Item item : items) {
            id = Math.min(id, item.id().value() > Long.MAX_VALUE / 2 ? item.id().value() - 1 : id);
        }
        return new ItemId(id);
    }

    private List<InventoryChange> unequip(Item item) {
        return stackFor(item.template(), item.effects())
                .<List<InventoryChange>>map(stack -> List.of(
                        new InventoryChange.QuantityChanged(stack.id(), stack.quantity() + item.quantity()),
                        new InventoryChange.Deleted(item.id())))
                .orElseGet(() -> List.of(new InventoryChange.Moved(item.id(), Optional.empty())));
    }

    private Optional<Item> stackFor(ItemTemplate template, List<ItemEffect> effects) {
        return items.stream().filter(item -> item.stacksWith(template, effects)).findFirst();
    }

    /**
     * Modèle visible à cet emplacement : celui de l'Obvijevan quand l'objet porté en a un, celui de son objet
     * d'apparat s'il en a un, sinon le sien.
     */
    private OptionalInt templateIn(EquipmentSlot slot) {
        return equippedIn(slot).map(item -> LivingItem.isAssociated(item)
                        ? OptionalInt.of(LivingItem.of(item).orElseThrow().templateId())
                        : item.appearance().isPresent() ? item.appearance() : OptionalInt.of(item.template().id()))
                .orElse(OptionalInt.empty());
    }

    private Optional<Accessories.LivingLook> livingLookIn(EquipmentSlot slot) {
        return equippedIn(slot).filter(LivingItem::isAssociated).flatMap(LivingItem::of)
                .map(living -> new Accessories.LivingLook(living.itemType(), living.skin()));
    }

    /**
     * Applique un objet d'apparat du sac à l'objet porté au même emplacement (coiffe sur coiffe…) : l'objet porté
     * en prend l'apparence et l'objet d'apparat quitte le sac. Celui qu'il portait déjà est à rendre au sac.
     */
    public CosmeticResult applyCosmetic(ItemId cosmeticId) {
        Optional<Item> found = find(cosmeticId).filter(item -> !item.isEquipped());
        if (found.isEmpty()) {
            return new CosmeticResult.Refused(CosmeticResult.Reason.UNKNOWN_ITEM);
        }
        Item cosmetic = found.get();
        Optional<Item> host = cosmetic.template().superType().slots().stream().sorted()
                .map(this::equippedIn).flatMap(Optional::stream).findFirst();
        if (host.isEmpty()) {
            return new CosmeticResult.Refused(CosmeticResult.Reason.NOTHING_WORN);
        }
        if (LivingItem.isAssociated(host.get())) {
            return new CosmeticResult.Refused(CosmeticResult.Reason.LIVING_ITEM_ASSOCIATED);
        }
        OptionalInt previous = host.get().appearance();
        if (previous.equals(OptionalInt.of(cosmetic.template().id()))) {
            return new CosmeticResult.Refused(CosmeticResult.Reason.ALREADY_APPLIED);
        }
        List<InventoryChange> changes = new ArrayList<>(remove(cosmeticId, 1).orElseThrow());
        List<ItemEffect> dressed = new ArrayList<>(AccountBond.lend(cosmetic,
                host.get().effectsWithAppearance(OptionalInt.of(cosmetic.template().id()))));
        cosmetic.cosmeticResistance().ifPresent(dressed::add);
        changes.add(new InventoryChange.EffectsChanged(host.get().id(), dressed));
        return new CosmeticResult.Applied(host.get(), changes, previous);
    }

    /**
     * Dissocie l'objet d'apparat de cet objet, porté ou dans le sac ; le modèle rendu est à remettre au sac.
     * Vide si l'objet n'en a pas.
     */
    public Optional<CosmeticResult.Applied> removeCosmetic(ItemId id) {
        return find(id).filter(item -> item.appearance().isPresent()).map(item -> new CosmeticResult.Applied(
                item, List.of(new InventoryChange.EffectsChanged(item.id(),
                item.effectsWithAppearance(OptionalInt.empty()))), item.appearance()));
    }

    /** Résultat de l'application d'un objet d'apparat. */
    public sealed interface CosmeticResult {

        /**
         * @param host     objet porté qui change d'apparence
         * @param changes  changements de l'inventaire, sans l'objet d'apparat rendu
         * @param returned modèle de l'objet d'apparat que l'objet porté avait, à rendre au sac
         */
        record Applied(Item host, List<InventoryChange> changes, OptionalInt returned) implements CosmeticResult {
            public Applied {
                Objects.requireNonNull(host, "host");
                changes = List.copyOf(changes);
                Objects.requireNonNull(returned, "returned");
            }

            /** Les effets de l'objet d'apparat rendu : son usure, s'il en a une, et son lien au compte. */
            public List<ItemEffect> returnedEffects() {
                return Stream.concat(host.cosmeticResistance().stream(), AccountBond.lentTo(host.effects()).stream())
                        .toList();
            }
        }

        record Refused(Reason reason) implements CosmeticResult {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }

        enum Reason {
            UNKNOWN_ITEM,
            /** Rien n'est porté à l'emplacement de l'objet d'apparat. */
            NOTHING_WORN,
            /** L'objet porté a déjà l'apparence de cet objet d'apparat. */
            ALREADY_APPLIED,
            /** L'objet porté a un Obvijevan, qui décide déjà de son apparence. */
            LIVING_ITEM_ASSOCIATED
        }
    }

    /** Résultat d'un déplacement d'objet. */
    public sealed interface MoveResult {

        /** @param released ce qu'il a dû lâcher en plus de ce que l'objet remplace, faute de mains */
        record Moved(List<InventoryChange> changes, Optional<Item> released) implements MoveResult {
            public Moved {
                changes = List.copyOf(changes);
                Objects.requireNonNull(released, "released");
            }

            public Moved(List<InventoryChange> changes) {
                this(changes, Optional.empty());
            }
        }

        record Refused(Reason reason) implements MoveResult {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }

        enum Reason {
            UNKNOWN_ITEM,
            WRONG_SLOT,
            LEVEL_TOO_LOW,
            CONDITIONS_NOT_MET,
            ALREADY_EQUIPPED
        }
    }
}
