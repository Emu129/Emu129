package fr.emu129.application.service.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Objets d'apparat, comme sur Dofus Retro mais sans mimibiote : utiliser un objet d'apparat donne son apparence à
 * l'objet porté au même emplacement (coiffe sur coiffe, cape sur cape…), qui garde ses effets. L'objet d'apparat
 * reste attaché à l'objet porté, même rangé dans le sac ou échangé, et revient au sac quand on le retire
 * (!apparat) ou qu'on en applique un autre.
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
                inform(owner, "Ton objet « " + applied.host().template().name() + " » a maintenant l'apparence de « "
                        + cosmetic.template().name() + " ». Tape !apparat pour le retirer.");
                yield new InventoryResult.Done();
            }
            case Inventory.CosmeticResult.Refused refused -> {
                inform(owner, switch (refused.reason()) {
                    case NOTHING_WORN -> "Porte d'abord un objet du même emplacement pour lui donner l'apparence de « "
                            + cosmetic.template().name() + " ».";
                    case ALREADY_APPLIED -> "Ton objet a déjà l'apparence de « " + cosmetic.template().name() + " ».";
                    case UNKNOWN_ITEM -> "Cet objet d'apparat n'est pas dans ton sac.";
                });
                yield new InventoryResult.Refused(refused.reason() == Inventory.CosmeticResult.Reason.UNKNOWN_ITEM
                        ? InventoryResult.Reason.UNKNOWN_ITEM : InventoryResult.Reason.USELESS);
            }
        };
    }

    /** Objets portés qui ont l'apparence d'un objet d'apparat, par emplacement. */
    public List<WornCosmetic> worn(CharacterId owner) {
        Inventory inventory = inventories.of(owner);
        List<WornCosmetic> worn = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            inventory.equippedIn(slot).ifPresent(item -> item.appearance().ifPresent(id ->
                    worn.add(new WornCosmetic(slot, item, nameOf(id)))));
        }
        return worn;
    }

    /** Retire l'objet d'apparat de l'objet porté à cet emplacement et le rend au sac. */
    public Optional<WornCosmetic> remove(CharacterId owner, EquipmentSlot slot) {
        Inventory inventory = inventories.of(owner);
        return inventory.removeCosmetic(slot).map(applied -> {
            String name = nameOf(applied.returned().orElseThrow());
            apply(owner, inventory, applied);
            return new WornCosmetic(slot, applied.host(), name);
        });
    }

    /** Sauvegarde les changements, puis rend au sac l'objet d'apparat que l'objet porté avait déjà. */
    private void apply(CharacterId owner, Inventory inventory, Inventory.CosmeticResult.Applied applied) {
        Inventory after = inventories.apply(owner, inventory, applied.changes());
        returned(applied.returned()).ifPresent(template -> {
            List<InventoryChange> back = after.add(template, 1, List.of());
            inventories.apply(owner, after, back);
        });
    }

    private Optional<ItemTemplate> returned(OptionalInt templateId) {
        return templateId.isPresent() ? templates.findById(templateId.getAsInt()) : Optional.empty();
    }

    private String nameOf(int templateId) {
        return templates.findById(templateId).map(ItemTemplate::name).orElse("objet " + templateId);
    }

    private void inform(CharacterId owner, String text) {
        presence.find(owner).ifPresent(player -> player.connection().notify(new GameNotification.Information(text)));
    }

    /**
     * @param slot     emplacement de l'objet porté
     * @param host     objet porté
     * @param cosmetic nom de l'objet d'apparat dont il a l'apparence
     */
    public record WornCosmetic(EquipmentSlot slot, Item host, String cosmetic) {
        public WornCosmetic {
            Objects.requireNonNull(slot, "slot");
            Objects.requireNonNull(host, "host");
            Objects.requireNonNull(cosmetic, "cosmetic");
        }
    }
}
