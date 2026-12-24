package fr.emu129.application.service.item;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.in.item.ManageInventoryUseCase;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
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
import fr.emu129.domain.item.Wearer;
import fr.emu129.domain.quest.QuestProgress;

public final class ManageInventoryService implements ManageInventoryUseCase {

    /** Position que le client donne au sac. */
    static final int BACKPACK = -1;

    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final Consumables consumables;
    private final CosmeticItems cosmetics;
    private final CharacterQuestRepository quests;
    private final PetCare pets;

    public ManageInventoryService(PresenceRegistry presence, Inventories inventories,
                                  ItemTemplateRepository templates, Consumables consumables) {
        this(presence, inventories, templates, consumables, CharacterQuestRepository.NONE);
    }

    /** @param quests quêtes des personnages, que regardent certaines conditions d'objets (Qa) */
    public ManageInventoryService(PresenceRegistry presence, Inventories inventories,
                                  ItemTemplateRepository templates, Consumables consumables,
                                  CharacterQuestRepository quests) {
        this(presence, inventories, templates, consumables, quests,
                new PetCare(inventories, templates, presence, Clock.systemUTC()));
    }

    /** @param pets repas et accueil des familiers */
    public ManageInventoryService(PresenceRegistry presence, Inventories inventories,
                                  ItemTemplateRepository templates, Consumables consumables,
                                  CharacterQuestRepository quests, PetCare pets) {
        this.pets = Objects.requireNonNull(pets, "pets");
        this.quests = Objects.requireNonNull(quests, "quests");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.consumables = Objects.requireNonNull(consumables, "consumables");
        this.cosmetics = new CosmeticItems(inventories, templates, presence);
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
        Optional<EquipmentSlot> target = EquipmentSlot.fromPosition(position);
        if (target.isEmpty() && position != BACKPACK) {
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
        Wearer wearer = wearer(player.get());
        return switch (inventory.move(new ItemId(itemId), target, wearer)) {
            case Inventory.MoveResult.Moved moved -> {
                Inventory after = inventories.apply(characterId, inventory, moved.changes());
                inventories.apply(characterId, after, after.unequipUnmet(wearer));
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
        Optional<List<InventoryChange>> changes = inventory.remove(new ItemId(itemId), quantity);
        if (changes.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        inventories.apply(characterId, inventory, changes.get());
        return new InventoryResult.Done();
    }

    @Override
    public InventoryResult useItem(CharacterId characterId, long itemId, OptionalInt cellId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        Inventory inventory = inventories.of(characterId);
        Optional<Item> item = itemId > 0 ? inventory.find(new ItemId(itemId)) : Optional.empty();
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
        if (!inventory.meetsConditions(template, wearer(player.get()))) {
            return new InventoryResult.Refused(InventoryResult.Reason.CONDITIONS_NOT_MET);
        }
        Consumables.Outcome outcome = consumables.use(player.get(), use, cellId, () -> inventories.apply(characterId,
                inventory, inventory.remove(item.get().id(), 1).orElseThrow()));
        return switch (outcome) {
            case USED -> new InventoryResult.Done();
            case USELESS -> new InventoryResult.Refused(InventoryResult.Reason.USELESS);
            case FORBIDDEN_ON_MAP -> new InventoryResult.Refused(InventoryResult.Reason.FORBIDDEN_ON_MAP);
        };
    }

    /** Le personnage, avec ses quêtes en cours pour les conditions qui les regardent. */
    private Wearer wearer(OnlinePlayer player) {
        return player.character().wearer().withOngoingQuests(quests.load(player.character().id()).stream()
                .filter(QuestProgress::ongoing)
                .map(QuestProgress::questId)
                .collect(Collectors.toUnmodifiableSet()));
    }
}
