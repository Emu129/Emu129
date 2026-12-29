package fr.emu129.application.service.inventory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Objets d'apparat, comme sur Dofus Retro mais sans mimibiote : utiliser un objet d'apparat donne son apparence à
 * l'objet porté au même emplacement (coiffe sur coiffe, cape sur cape…), qui garde ses effets. Le client traite
 * alors l'objet comme un obvijevant associé : sous l'inventaire, son bouton « Dissocier » rend l'objet d'apparat
 * au sac. En appliquer un autre rend aussi le précédent. L'objet d'apparat reste attaché à l'objet porté, même
 * rangé dans le sac ou échangé.
 */
public final class CosmeticItems {

    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final PresenceRegistry presence;

    public CosmeticItems(Inventories inventories, ItemTemplateRepository templates, PresenceRegistry presence) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    public boolean isCosmetic(ItemTemplate template) {
        return templates.isCosmetic(template.id());
    }

    /** Applique l'objet d'apparat du sac à l'objet porté au même emplacement. */
    public InventoryResult apply(CharacterId owner, Inventory inventory, Item cosmetic) {
        return switch (inventory.applyCosmetic(cosmetic.id())) {
            case Inventory.CosmeticResult.Applied applied -> {
                apply(owner, inventory, applied);
                yield new InventoryResult.Done();
            }
            case Inventory.CosmeticResult.Refused refused -> {
                inform(owner, switch (refused.reason()) {
                    case NOTHING_WORN -> "Porte d'abord un objet du même emplacement pour lui donner l'apparence de « "
                            + cosmetic.template().name() + " ».";
                    case ALREADY_APPLIED -> "Ton objet a déjà l'apparence de « " + cosmetic.template().name() + " ».";
                    case LIVING_ITEM_ASSOCIATED -> "Dissocie d'abord l'Obvijevan de ton objet pour lui donner "
                            + "l'apparence de « " + cosmetic.template().name() + " ».";
                    case UNKNOWN_ITEM -> "Cet objet d'apparat n'est pas dans ton sac.";
                });
                yield new InventoryResult.Refused(refused.reason() == Inventory.CosmeticResult.Reason.UNKNOWN_ITEM
                        ? InventoryResult.Reason.UNKNOWN_ITEM : InventoryResult.Reason.USELESS);
            }
        };
    }

    /**
     * Un objet d'apparat ne se porte pas : il ne fait que donner son apparence à l'objet porté, quand on
     * l'utilise.
     */
    public InventoryResult refuseWearing(CharacterId owner, Item cosmetic) {
        inform(owner, "« " + cosmetic.template().name() + " » est un objet d'apparat : il ne se porte pas. "
                + "Utilise-le pour donner son apparence à l'objet que tu portes.");
        return new InventoryResult.Refused(InventoryResult.Reason.WRONG_SLOT);
    }

    /** Dissocie l'objet d'apparat de cet objet (bouton « Dissocier » du client) et le rend au sac. */
    public InventoryResult dissociate(CharacterId owner, ItemId itemId) {
        Inventory inventory = inventories.of(owner);
        return inventory.removeCosmetic(itemId).<InventoryResult>map(applied -> {
            apply(owner, inventory, applied);
            return new InventoryResult.Done();
        }).orElseGet(() -> new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM));
    }

    /** Sauvegarde les changements, puis rend au sac l'objet d'apparat que l'objet avait déjà. */
    private void apply(CharacterId owner, Inventory inventory, Inventory.CosmeticResult.Applied applied) {
        Inventory after = inventories.apply(owner, inventory, applied.changes());
        returned(applied.returned()).ifPresent(template -> {
            List<InventoryChange> back = after.add(template, 1, applied.returnedEffects());
            inventories.apply(owner, after, back);
        });
    }

    private Optional<ItemTemplate> returned(OptionalInt templateId) {
        return templateId.isPresent() ? templates.findById(templateId.getAsInt()) : Optional.empty();
    }

    private void inform(CharacterId owner, String text) {
        presence.find(owner).ifPresent(player -> player.connection().notify(new ChatNotification.Information(text)));
    }
}
