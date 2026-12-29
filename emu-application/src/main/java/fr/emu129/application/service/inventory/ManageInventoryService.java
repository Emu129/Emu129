package fr.emu129.application.service.inventory;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.function.BiConsumer;

import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.in.item.ManageInventoryUseCase;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.deed.DeedAnnouncer;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.ItemUse;
import fr.emu129.domain.item.LivingItem;
import fr.emu129.domain.item.LivingItems;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.item.Wearer;

public final class ManageInventoryService implements ManageInventoryUseCase {

    /** Position que le client donne au sac. */
    static final int BACKPACK = -1;
    /** Là où le client pose une potion de transformation qu'on veut boire. */
    static final int MUTATION = 20;
    /** Exemplaires utilisés d'un coup, au plus (Items.MAX_BATCH_ITEM_USE du client). */
    static final int MAX_BATCH_USE = 300;

    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final Consumables consumables;
    private final CosmeticItems cosmetics;
    private final Wearers wearers;
    private final PetCare pets;
    private final DeedAnnouncer deeds = new DeedAnnouncer();

    public ManageInventoryService(PresenceRegistry presence, Inventories inventories,
                                  ItemTemplateRepository templates, Consumables consumables) {
        this(presence, inventories, templates, consumables, CharacterQuestRepository.NONE);
    }

    /** @param quests quêtes des personnages, que regardent certaines conditions d'objets (Qa) */
    public ManageInventoryService(PresenceRegistry presence, Inventories inventories,
                                  ItemTemplateRepository templates, Consumables consumables,
                                  CharacterQuestRepository quests) {
        this(presence, inventories, templates, consumables, new Wearers(quests),
                new PetCare(inventories, templates, presence, Clock.systemUTC()));
    }

    /**
     * @param wearers ce que les conditions d'objets regardent
     * @param pets    repas et accueil des familiers
     */
    public ManageInventoryService(PresenceRegistry presence, Inventories inventories,
                                  ItemTemplateRepository templates, Consumables consumables,
                                  Wearers wearers, PetCare pets) {
        this.pets = Objects.requireNonNull(pets, "pets");
        this.wearers = Objects.requireNonNull(wearers, "wearers");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.consumables = Objects.requireNonNull(consumables, "consumables");
        this.cosmetics = new CosmeticItems(inventories, templates, presence);
    }

    /** Prévient listener de ce que font les personnages, pour leurs succès. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
    }

    @Override
    public InventoryResult moveItem(CharacterId characterId, long itemId, int position) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        if (itemId <= 0) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        if (position == MUTATION) {
            return useItem(characterId, itemId, OptionalLong.empty(), OptionalInt.empty());
        }
        Optional<EquipmentSlot> target = EquipmentSlot.fromPosition(position);
        if (target.isEmpty() && position != BACKPACK || target.equals(Optional.of(EquipmentSlot.BOOST))
                || target.equals(Optional.of(EquipmentSlot.SOURCE_GIFT))) {
            return new InventoryResult.Refused(InventoryResult.Reason.WRONG_SLOT);
        }
        Inventory inventory = inventories.of(characterId);
        Optional<Item> living = inventory.find(new ItemId(itemId)).filter(LivingItem::isLivingItem);
        if (living.isPresent() && target.isPresent()) {
            return LivingItemsService.apply(inventories, characterId, inventory,
                    LivingItems.associate(inventory, living.get().id(), target.get()));
        }
        Optional<Item> cosmetic = inventory.find(new ItemId(itemId))
                .filter(item -> !item.isEquipped() && cosmetics.isCosmetic(item.template()));
        if (cosmetic.isPresent() && target.isPresent()) {
            return cosmetics.refuseWearing(characterId, cosmetic.get());
        }
        Optional<Item> food = inventory.find(new ItemId(itemId)).filter(item -> !item.isEquipped()
                && item.template().superType() != ItemSuperType.PET);
        if (target.equals(Optional.of(EquipmentSlot.PET)) && food.isPresent() && Pets.worn(inventory).isPresent()) {
            if (player.get().fighting()) {
                return new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE);
            }
            return pets.feed(characterId, inventory, food.get()) ? new InventoryResult.Done()
                    : new InventoryResult.Refused(InventoryResult.Reason.PET_DISLIKES_FOOD);
        }
        Wearer wearer = wearers.of(player.get());
        return switch (inventory.move(new ItemId(itemId), target, wearer)) {
            case Inventory.MoveResult.Moved moved -> {
                Inventory after = inventories.apply(characterId, inventory, moved.changes());
                inventories.apply(characterId, after, after.unequipUnmet(wearer));
                moved.released().ifPresent(item -> player.get().connection().notify(
                        new ItemNotification.HandsFreed(item.template().superType())));
                yield new InventoryResult.Done();
            }
            case Inventory.MoveResult.Refused refused -> new InventoryResult.Refused(switch (refused.reason()) {
                case UNKNOWN_ITEM -> InventoryResult.Reason.UNKNOWN_ITEM;
                case WRONG_SLOT -> InventoryResult.Reason.WRONG_SLOT;
                case LEVEL_TOO_LOW -> InventoryResult.Reason.LEVEL_TOO_LOW;
                case CONDITIONS_NOT_MET -> InventoryResult.Reason.CONDITIONS_NOT_MET;
                case ALREADY_EQUIPPED -> InventoryResult.Reason.ALREADY_EQUIPPED;
            });
        };
    }

    /** Met un objet de son sac, à sa place habituelle ; rien s'il le porte déjà, ne l'a pas ou ne peut pas le porter. */
    public void wear(CharacterId characterId, int templateId) {
        inventories.of(characterId).items().stream()
                .filter(item -> !item.isEquipped() && item.template().id() == templateId).findFirst()
                .ifPresent(item -> item.template().superType().slots().stream().min(Comparator.naturalOrder())
                        .ifPresent(slot -> moveItem(characterId, item.id().value(), slot.position())));
    }

    /**
     * Range ce qu'il porte sans plus en remplir les conditions : un bouclier demande des ailes déployées. En combat,
     * il garde son équipement jusqu'au prochain changement.
     */
    public void takeOffUnmet(CharacterId characterId) {
        presence.find(characterId).filter(player -> !player.fighting()).ifPresent(player -> {
            Inventory inventory = inventories.of(characterId);
            List<InventoryChange> changes = inventory.unequipUnmet(wearers.of(player));
            if (!changes.isEmpty()) {
                inventories.apply(characterId, inventory, changes);
            }
        });
    }

    @Override
    public void welcomeByPets(CharacterId characterId) {
        pets.welcome(characterId);
    }

    @Override
    public InventoryResult destroyItem(CharacterId characterId, long itemId, int quantity) {
        if (presence.find(characterId).isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        if (itemId <= 0) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        Inventory inventory = inventories.of(characterId);
        if (inventory.find(new ItemId(itemId)).filter(Item::isFavorite).isPresent()) {
            return new InventoryResult.Refused(InventoryResult.Reason.FAVORITE_ITEM);
        }
        Optional<List<InventoryChange>> changes = inventory.find(new ItemId(itemId))
                .filter(item -> !item.isCurse() && !item.isTransformation())
                .flatMap(item -> inventory.remove(item.id(), quantity));
        if (changes.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        inventories.apply(characterId, inventory, changes.get());
        return new InventoryResult.Done();
    }

    @Override
    public InventoryResult markFavorite(CharacterId characterId, long itemId, boolean favorite) {
        if (presence.find(characterId).isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        if (itemId <= 0) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        Inventory inventory = inventories.of(characterId);
        boolean cosmetic = inventory.find(new ItemId(itemId))
                .filter(item -> cosmetics.isCosmetic(item.template())).isPresent();
        Optional<List<InventoryChange>> changes = cosmetic ? Optional.empty()
                : inventory.markFavorite(new ItemId(itemId), favorite);
        if (changes.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        inventories.apply(characterId, inventory, changes.get());
        return new InventoryResult.Done();
    }

    @Override
    public InventoryResult useItems(CharacterId characterId, long itemId, OptionalLong targetId, OptionalInt cellId,
                                    int quantity) {
        InventoryResult result = useItem(characterId, itemId, targetId, cellId);
        int limit = Math.min(quantity, MAX_BATCH_USE);
        for (int used = 1; used < limit && result instanceof InventoryResult.Done; used++) {
            // Le premier exemplaire a servi : l'arrêt (pile vide, vie pleine) n'est pas un refus à montrer.
            if (!(useItem(characterId, itemId, targetId, cellId) instanceof InventoryResult.Done)) {
                break;
            }
        }
        return result;
    }

    @Override
    public InventoryResult useItem(CharacterId characterId, long itemId, OptionalLong targetId,
                                   OptionalInt cellId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        Inventory inventory = inventories.of(characterId);
        Optional<Item> item = itemId > 0 ? inventory.find(new ItemId(itemId)) : Optional.empty();
        if (item.isPresent() && templates.findUseActions(item.get().template().id()).contains(new UseAction.GiveBackMeals())) {
            return !player.get().fighting() && pets.giveBack(characterId, inventory, item.get()) ? new InventoryResult.Read()
                    : new InventoryResult.Refused(InventoryResult.Reason.USELESS);
        }
        if (item.isEmpty() || item.get().isEquipped()) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        ItemTemplate template = item.get().template();
        if (cosmetics.isCosmetic(template)) {
            return player.get().fighting() ? new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE)
                    : cosmetics.apply(characterId, inventory, item.get());
        }
        ItemUse use = ItemUse.of(template, item.get().effects(), templates.findUseActions(template.id()));
        if (use.isEmpty() || player.get().fighting()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE);
        }
        Optional<UseRule> rule = templates.findUseRule(template.id());
        boolean ready = inventory.meetsConditions(template, wearers.of(player.get()));
        if (rule.isPresent() && !(ready && rule.get().allows(player.get().mapId()))) {
            return explain(player.get(), rule.get().refusal());
        }
        if (!ready) {
            return new InventoryResult.Refused(InventoryResult.Reason.CONDITIONS_NOT_MET);
        }
        Optional<OnlinePlayer> beneficiary = beneficiary(player.get(), template, use, targetId);
        if (beneficiary.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE);
        }
        Consumables.Outcome outcome = consumables.use(player.get(), beneficiary.get(), use, cellId,
                () -> inventories.apply(characterId, inventory, inventory.remove(item.get().id(), 1).orElseThrow()));
        return switch (outcome) {
            case USED -> {
                deeds.announce(characterId, new Deed.ItemConsumed(template.id()));
                yield new InventoryResult.Done();
            }
            case READ -> new InventoryResult.Read();
            case USELESS -> rule.filter(known -> !known.useless().isEmpty())
                    .map(known -> explain(player.get(), known.useless()))
                    .orElse(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
            case FORBIDDEN_ON_MAP -> new InventoryResult.Refused(InventoryResult.Reason.FORBIDDEN_ON_MAP);
        };
    }

    private static InventoryResult explain(OnlinePlayer player, String text) {
        player.connection().notify(new ChatNotification.Information(text));
        return new InventoryResult.Refused(InventoryResult.Reason.EXPLAINED);
    }

    /**
     * Celui qui profite de l'objet : l'utilisateur, ou le joueur visé. Il doit être sur la même carte, hors combat, et
     * l'objet doit pouvoir viser quelqu'un : sans cela, on ferait oublier son métier à un autre. Une fée d'artifice
     * vise une cellule, même si un joueur s'y trouve.
     */
    private Optional<OnlinePlayer> beneficiary(OnlinePlayer user, ItemTemplate template, ItemUse use,
                                               OptionalLong targetId) {
        if (targetId.isEmpty() || targetId.getAsLong() == user.character().id().value()
                || use.actions().stream().anyMatch(UseAction.LaunchFirework.class::isInstance)) {
            return Optional.of(user);
        }
        if (targetId.getAsLong() <= 0 || !templates.isTargetable(template.id())) {
            return Optional.empty();
        }
        return presence.find(new CharacterId(targetId.getAsLong()))
                .filter(target -> target.mapId() == user.mapId() && !target.fighting());
    }
}
