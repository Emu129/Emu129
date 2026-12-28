package fr.emu129.application.service.inventory;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.in.item.ManageLivingItemsUseCase;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.LivingItems;

/**
 * Objets vivants : nourriture, apparence, dissociation. L'humeur suit l'horloge : obèse quand on le nourrit deux fois
 * en douze heures, maigre après trois jours sans repas.
 */
public final class LivingItemsService implements ManageLivingItemsUseCase {

    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final Clock clock;
    private final CosmeticItems cosmetics;

    public LivingItemsService(PresenceRegistry presence, Inventories inventories, ItemTemplateRepository templates,
                              Clock clock) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.cosmetics = new CosmeticItems(inventories, templates, presence);
    }

    @Override
    public InventoryResult feed(CharacterId characterId, long itemId, long foodId) {
        return act(characterId, itemId, (inventory, id) -> foodId <= 0
                ? new LivingItems.Result.Refused(LivingItems.Reason.WRONG_FOOD)
                : LivingItems.feed(inventory, id, new ItemId(foodId), clock.instant()));
    }

    /** Le bouton « Dissocier » sert aussi aux objets d'apparat, que le client présente comme des Obvijevans. */
    @Override
    public InventoryResult dissociate(CharacterId characterId, long itemId) {
        boolean cosmetic = itemId > 0 && presence.find(characterId).filter(player -> !player.fighting()).isPresent()
                && inventories.of(characterId).find(new ItemId(itemId)).filter(item -> item.appearance().isPresent())
                .isPresent();
        if (cosmetic) {
            return cosmetics.dissociate(characterId, new ItemId(itemId));
        }
        return act(characterId, itemId, (inventory, id) ->
                LivingItems.dissociate(inventory, id, clock.instant(), templates::findById));
    }

    @Override
    public InventoryResult changeSkin(CharacterId characterId, long itemId, int skin) {
        return act(characterId, itemId, (inventory, id) ->
                LivingItems.changeSkin(inventory, id, skin, clock.instant()));
    }

    private InventoryResult act(CharacterId characterId, long itemId,
                                BiFunction<Inventory, ItemId, LivingItems.Result> action) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        if (player.get().fighting()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE);
        }
        if (itemId <= 0) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        Inventory inventory = inventories.of(characterId);
        return apply(inventories, characterId, inventory, action.apply(inventory, new ItemId(itemId)));
    }

    /** Applique le résultat d'une opération sur un objet vivant, ou dit pourquoi elle est refusée. */
    static InventoryResult apply(Inventories inventories, CharacterId characterId, Inventory inventory,
                                 LivingItems.Result result) {
        return switch (result) {
            case LivingItems.Result.Changed changed -> {
                inventories.apply(characterId, inventory, changed.changes());
                yield new InventoryResult.Done();
            }
            case LivingItems.Result.Refused refused -> new InventoryResult.Refused(switch (refused.reason()) {
                case NO_EQUIPPED_HOST -> InventoryResult.Reason.LIVING_ITEM_NEEDS_HOST;
                case HOST_NOT_EXCHANGEABLE -> InventoryResult.Reason.LIVING_ITEM_HOST_NOT_EXCHANGEABLE;
                case NOT_HUNGRY -> InventoryResult.Reason.LIVING_ITEM_NOT_HUNGRY;
                case ALREADY_ASSOCIATED -> InventoryResult.Reason.ALREADY_EQUIPPED;
                case UNKNOWN_ITEM, NOT_ASSOCIATED, WRONG_FOOD, SKIN_LOCKED -> InventoryResult.Reason.UNKNOWN_ITEM;
            });
        };
    }
}
