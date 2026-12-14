package fr.emu129.application.service.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Applique les changements d'inventaire et de kamas : sauvegarde, puis prévient le joueur (objets, fiche,
 * pods) et les joueurs de sa carte quand son apparence change. Partagé par tous les cas d'usage qui
 * touchent aux objets.
 */
public final class Inventories {

    private final InventoryRepository inventories;
    private final CharacterRepository characters;
    private final PresenceRegistry presence;
    private final ExperienceRepository experience;
    private final Lives lives;

    public Inventories(InventoryRepository inventories, CharacterRepository characters, PresenceRegistry presence,
                       ExperienceRepository experience, Lives lives) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.lives = Objects.requireNonNull(lives, "lives");
    }

    public Inventory of(CharacterId owner) {
        return inventories.load(owner);
    }

    /** Fiche du personnage ; s'il est en jeu, avec la vie qu'il a regagnée jusqu'à maintenant. */
    public CharacterSheet sheetOf(PlayerCharacter character, Inventory inventory) {
        character = lives.current(character);
        ExperienceTable table = experience.load();
        return new CharacterSheet(character, Characteristics.of(character, inventory.equipmentStats()),
                table.floorOf(character.level()), table.ceilingOf(character.level()));
    }

    /** Envoie au joueur, s'il est en jeu, sa fiche à jour. */
    public void showSheet(CharacterId owner) {
        presence.find(owner).ifPresent(player -> player.connection()
                .notify(new GameNotification.CharacteristicsChanged(sheetOf(player.character(), of(owner)))));
    }

    /** Donne des objets au personnage, rangés dans son sac. */
    public void give(CharacterId owner, ItemTemplate template, int quantity, List<ItemEffect> effects) {
        Inventory inventory = of(owner);
        apply(owner, inventory, inventory.add(template, quantity, effects));
        presence.find(owner).ifPresent(player -> player.connection()
                .notify(new GameNotification.ItemsReceived(template.id(), quantity)));
    }

    /** Donne des kamas au personnage. */
    public void giveKamas(CharacterId owner, long amount) {
        kamasOf(owner).ifPresent(kamas -> {
            setKamas(owner, kamas.plus(amount));
            presence.find(owner).ifPresent(online -> online.connection()
                    .notify(new GameNotification.KamasReceived(amount)));
        });
    }

    /** Kamas du personnage, à jour s'il est en jeu ; vide s'il n'existe pas. */
    public Optional<Kamas> kamasOf(CharacterId owner) {
        return presence.find(owner).map(OnlinePlayer::character).or(() -> characters.findById(owner))
                .map(PlayerCharacter::kamas);
    }

    /** Remplace les kamas du personnage ; s'il est en jeu, il reçoit sa fiche à jour. */
    public void setKamas(CharacterId owner, Kamas kamas) {
        characters.updateKamas(owner, kamas);
        presence.find(owner).ifPresent(online -> {
            PlayerCharacter updated = online.character().withKamas(kamas);
            presence.place(online.withCharacter(updated));
            online.connection().notify(new GameNotification.CharacteristicsChanged(sheetOf(updated, of(owner))));
        });
    }

    /**
     * Sauvegarde les changements dans l'ordre et les montre au joueur s'il est en jeu.
     *
     * @param before l'inventaire sur lequel les changements ont été calculés
     * @return l'inventaire après les changements
     */
    public Inventory apply(CharacterId owner, Inventory before, List<InventoryChange> changes) {
        if (changes.isEmpty()) {
            return before;
        }
        List<GameNotification> notifications = new ArrayList<>(changes.size());
        for (InventoryChange change : changes) {
            notifications.add(switch (change) {
                case InventoryChange.Created created ->
                        new GameNotification.ItemAdded(inventories.add(owner, created.draft()));
                case InventoryChange.QuantityChanged changed -> {
                    inventories.updateQuantity(changed.itemId(), changed.quantity());
                    yield new GameNotification.ItemQuantityChanged(changed.itemId(), changed.quantity());
                }
                case InventoryChange.Moved moved -> {
                    inventories.move(moved.itemId(), moved.slot());
                    yield new GameNotification.ItemMoved(moved.itemId(), moved.slot());
                }
                case InventoryChange.Deleted deleted -> {
                    inventories.delete(deleted.itemId());
                    yield new GameNotification.ItemRemoved(deleted.itemId());
                }
            });
        }
        Inventory after = inventories.load(owner);
        presence.find(owner).ifPresent(player -> {
            notifications.forEach(player.connection()::notify);
            refresh(player, before, after);
        });
        return after;
    }

    private void refresh(OnlinePlayer player, Inventory before, Inventory after) {
        CharacterSheet sheet = sheetOf(player.character(), after);
        if (!before.accessories().equals(after.accessories())) {
            presence.place(presence.find(player.character().id()).orElse(player).wearing(after.accessories()));
            GameNotification changed = new GameNotification.AccessoriesChanged(player.character().id(),
                    after.accessories());
            presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(changed));
        }
        if (!before.equipmentStats().equals(after.equipmentStats())) {
            player.connection().notify(new GameNotification.CharacteristicsChanged(sheet));
        }
        player.connection().notify(new GameNotification.PodsChanged(after.usedPods(),
                sheet.characteristics().maxPods()));
    }
}
