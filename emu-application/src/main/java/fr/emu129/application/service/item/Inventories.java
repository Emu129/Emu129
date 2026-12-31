package fr.emu129.application.service.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.character.Stats;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.SpellBoost;
import fr.emu129.domain.item.WornItemSet;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.mount.Mount;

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
    private final MountRepository mounts;
    private final CharacterJobRepository jobs;
    private ToIntFunction<Level> levelPods = level -> 0;
    /** Prévenus quand l'arme d'un joueur en jeu change : un outil fait exercer son métier. */
    private final List<Consumer<CharacterId>> weaponListeners = new CopyOnWriteArrayList<>();
    private final List<GearListener> gearListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<CharacterId>> sheetListeners = new CopyOnWriteArrayList<>();

    /** Sans dragodindes. */
    public Inventories(InventoryRepository inventories, CharacterRepository characters, PresenceRegistry presence,
                       ExperienceRepository experience, Lives lives) {
        this(inventories, characters, presence, experience, lives, MountRepository.NONE);
    }

    /** @param mounts dragodindes : celle que le personnage chevauche lui donne ses bonus */
    public Inventories(InventoryRepository inventories, CharacterRepository characters, PresenceRegistry presence,
                       ExperienceRepository experience, Lives lives, MountRepository mounts) {
        this(inventories, characters, presence, experience, lives, mounts, CharacterJobRepository.NONE);
    }

    /** @param jobs métiers des personnages : leurs niveaux donnent des pods */
    public Inventories(InventoryRepository inventories, CharacterRepository characters, PresenceRegistry presence,
                       ExperienceRepository experience, Lives lives, MountRepository mounts,
                       CharacterJobRepository jobs) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.lives = Objects.requireNonNull(lives, "lives");
    }

    /** @param pods pods que chaque niveau de personnage donne en plus */
    public void addPodsWith(ToIntFunction<Level> pods) {
        levelPods = Objects.requireNonNull(pods, "pods");
    }

    /** Appelle listener à chaque fois que l'arme portée par un joueur en jeu change (ou qu'il l'enlève). */
    public void onWeaponChanged(Consumer<CharacterId> listener) {
        weaponListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Appelle listener à chaque fois que les objets portés par un joueur en jeu changent. */
    public void onGearChanged(GearListener listener) {
        gearListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Prévenu quand un joueur en jeu met ou enlève un objet. */
    @FunctionalInterface
    public interface GearListener {
        void gearChanged(CharacterId characterId, Inventory before, Inventory after);
    }

    /** Appelle listener à chaque fois que la fiche d'un joueur en jeu change (vie, niveau, caractéristiques). */
    public void onSheetChanged(Consumer<CharacterId> listener) {
        sheetListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** Montre sa fiche au joueur, et prévient ceux qui la suivent. */
    public void tellSheet(OnlinePlayer player, CharacterSheet sheet) {
        player.connection().notify(new CharacterNotification.CharacteristicsChanged(sheet));
        sheetListeners.forEach(listener -> listener.accept(player.character().id()));
    }

    public Inventory of(CharacterId owner) {
        return inventories.load(owner);
    }

    /**
     * Fiche du personnage ; s'il est en jeu, avec la vie qu'il a regagnée jusqu'à maintenant. Les bonus de la
     * dragodinde qu'il chevauche et les pods de ses métiers s'ajoutent à ceux de son équipement.
     */
    public CharacterSheet sheetOf(PlayerCharacter character, Inventory inventory) {
        character = lives.current(character);
        ExperienceTable table = experience.load();
        Stats bonus = bonusOf(character.id(), inventory);
        return new CharacterSheet(character, Characteristics.of(character, bonus),
                table.floorOf(character.level()), table.ceilingOf(character.level()));
    }

    /** Bonus de l'équipement, de la dragodinde chevauchée, des métiers et du niveau (pods). */
    public Stats bonusOf(CharacterId owner, Inventory inventory) {
        return inventory.equipmentStats()
                .plus(riddenMount(owner).map(Mount::bonus).orElse(Stats.NONE))
                .plus(extraPods(owner));
    }

    /** Les pods que rapportent les métiers du personnage et, sur certains serveurs, son niveau. */
    private Stats extraPods(CharacterId owner) {
        int pods = new CharacterJobs(jobs.load(owner)).pods()
                + presence.find(owner).map(player -> player.character().level())
                .or(() -> characters.findById(owner).map(PlayerCharacter::level))
                .map(levelPods::applyAsInt).orElse(0);
        return pods == 0 ? Stats.NONE : Stats.of(Map.of(Stat.PODS, pods));
    }

    /** Envoie au joueur, s'il est en jeu, sa fiche et ses pods à jour (après un changement de métier). */
    public void showPods(CharacterId owner) {
        presence.find(owner).ifPresent(player -> {
            Inventory inventory = of(owner);
            CharacterSheet sheet = sheetOf(player.character(), inventory);
            tellSheet(player, sheet);
            player.connection().notify(new ItemNotification.PodsChanged(inventory.usedPods(),
                    sheet.characteristics().maxPods()));
        });
    }

    /** La dragodinde que le personnage chevauche, s'il en chevauche une. */
    public Optional<Mount> riddenMount(CharacterId owner) {
        return mounts.findEquipped(owner).filter(Mount::ridden);
    }

    /** Rend au personnage toute sa vie, en jeu ou non ; sa fiche reste à montrer. */
    public void restoreLife(CharacterId owner) {
        lives.setLifeLost(owner, 0);
    }

    /** Envoie au joueur, s'il est en jeu, sa fiche à jour. */
    public void showSheet(CharacterId owner) {
        presence.find(owner).ifPresent(player -> tellSheet(player, sheetOf(player.character(), of(owner))));
    }

    /**
     * Un objet du sac que le personnage veut en faire sortir (vente, coffre, échange, atelier, destruction). Vide s'il
     * ne l'a pas, le porte, ou l'a marqué comme favori ; dans ce dernier cas, on le lui rappelle.
     */
    public Optional<Item> findToHandOver(CharacterId owner, Inventory inventory, long itemId) {
        return findFree(owner, inventory, itemId).filter(Item::canLeaveBag);
    }

    /** Comme {@link #findToHandOver}, pour la banque de son compte : ce qui est lié au compte y va aussi. */
    public Optional<Item> findToBank(CharacterId owner, Inventory inventory, long itemId) {
        return findFree(owner, inventory, itemId).filter(Item::canJoinAccountBank);
    }

    private Optional<Item> findFree(CharacterId owner, Inventory inventory, long itemId) {
        Optional<Item> carried = itemId <= 0 ? Optional.empty()
                : inventory.find(new ItemId(itemId)).filter(item -> !item.isEquipped());
        if (carried.filter(Item::isFavorite).isPresent()) {
            presence.find(owner).ifPresent(player -> player.connection()
                    .notify(new ItemNotification.FavoriteItemKept()));
        }
        return carried;
    }

    /** Donne des objets au personnage, rangés dans son sac. */
    public void give(CharacterId owner, ItemTemplate template, int quantity, List<ItemEffect> effects) {
        Inventory inventory = of(owner);
        apply(owner, inventory, inventory.add(template, quantity, effects));
        presence.find(owner).ifPresent(player -> player.connection()
                .notify(new ItemNotification.ItemsReceived(template.id(), quantity)));
    }

    /** Prend au personnage des objets de son sac, autant qu'il en a, et le lui dit. */
    public void take(CharacterId owner, int templateId, int quantity) {
        int left = quantity;
        Inventory inventory = of(owner);
        for (Item item : inventory.items()) {
            if (left == 0) {
                break;
            }
            if (!item.isEquipped() && item.template().id() == templateId) {
                int taken = Math.min(left, item.quantity());
                inventory = apply(owner, inventory, inventory.remove(item.id(), taken).orElseThrow());
                left -= taken;
            }
        }
        int given = quantity - left;
        presence.find(owner).ifPresent(player -> player.connection()
                .notify(new ItemNotification.ItemsGiven(templateId, given)));
    }

    /** Prend ces exemplaires au personnage, et le lui dit. */
    public void takeItems(CharacterId owner, Map<ItemId, Integer> quantities) {
        Inventory inventory = of(owner);
        for (Map.Entry<ItemId, Integer> entry : quantities.entrySet()) {
            Optional<Item> item = inventory.find(entry.getKey());
            if (item.isPresent()) {
                inventory = apply(owner, inventory, inventory.remove(entry.getKey(), entry.getValue()).orElseThrow());
                presence.find(owner).ifPresent(player -> player.connection().notify(
                        new ItemNotification.ItemsGiven(item.get().template().id(), entry.getValue())));
            }
        }
    }

    /** Donne des kamas au personnage. */
    public void giveKamas(CharacterId owner, long amount) {
        kamasOf(owner).ifPresent(kamas -> {
            setKamas(owner, kamas.plus(amount));
            presence.find(owner).ifPresent(online -> online.connection()
                    .notify(new ItemNotification.KamasReceived(amount)));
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
            online.connection().notify(new CharacterNotification.CharacteristicsChanged(sheetOf(updated, of(owner))));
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
        // Un objet dont les effets changent est montré tel qu'il est une fois tous les changements faits.
        List<Function<Inventory, Optional<GameNotification>>> notifications = new ArrayList<>(changes.size());
        for (InventoryChange change : changes) {
            notifications.add(switch (change) {
                case InventoryChange.Created created -> shown(
                        new ItemNotification.ItemAdded(inventories.add(owner, created.draft())));
                case InventoryChange.QuantityChanged changed -> {
                    inventories.updateQuantity(changed.itemId(), changed.quantity());
                    yield shown(new ItemNotification.ItemQuantityChanged(changed.itemId(), changed.quantity()));
                }
                case InventoryChange.Moved moved -> {
                    inventories.move(moved.itemId(), moved.slot());
                    yield shown(new ItemNotification.ItemMoved(moved.itemId(), moved.slot()));
                }
                case InventoryChange.EffectsChanged changed -> {
                    inventories.updateEffects(changed.itemId(), changed.effects());
                    yield inventory -> inventory.find(changed.itemId()).map(ItemNotification.ItemChanged::new);
                }
                case InventoryChange.Deleted deleted -> {
                    inventories.delete(deleted.itemId());
                    yield shown(new ItemNotification.ItemRemoved(deleted.itemId()));
                }
            });
        }
        Inventory after = inventories.load(owner);
        presence.find(owner).ifPresent(player -> {
            notifications.forEach(notification -> notification.apply(after).ifPresent(player.connection()::notify));
            refresh(player, before, after);
        });
        return after;
    }

    private static Function<Inventory, Optional<GameNotification>> shown(GameNotification notification) {
        return inventory -> Optional.of(notification);
    }

    private void refresh(OnlinePlayer player, Inventory before, Inventory after) {
        CharacterSheet sheet = sheetOf(player.character(), after);
        if (!before.accessories().equals(after.accessories())) {
            OnlinePlayer changed = presence.find(player.character().id()).orElse(player).wearing(after.accessories());
            presence.place(changed);
            showLook(changed, !before.accessories().follower().equals(after.accessories().follower()));
        }
        showItemSets(player, before, after);
        showSpellBoosts(player, before, after);
        if (!before.equipmentStats().equals(after.equipmentStats())) {
            tellSheet(player, sheet);
        }
        player.connection().notify(new ItemNotification.PodsChanged(after.usedPods(),
                sheet.characteristics().maxPods()));
        if (!weaponOf(before).equals(weaponOf(after))) {
            weaponListeners.forEach(listener -> listener.accept(player.character().id()));
        }
        if (!before.wornTemplateIds().equals(after.wornTemplateIds())) {
            gearListeners.forEach(listener -> listener.gearChanged(player.character().id(), before, after));
        }
    }

    /** Un prisonnier capturé ou livré fait redessiner tout le personnage ; en combat, le retour sur la carte y suffit. */
    private void showLook(OnlinePlayer player, boolean followerChanged) {
        if (followerChanged && player.fighting()) {
            return;
        }
        GameNotification look = followerChanged ? new MapNotification.PlayerRedrawn(player.toActor())
                : new MapNotification.AccessoriesChanged(player.character().id(), player.accessories());
        presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(look));
    }

    private static Optional<Integer> weaponOf(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.WEAPON).map(item -> item.template().id());
    }

    /** Montre au joueur chaque bonus de sort des objets portés qui a changé ; 0 pour un bonus qu'il n'a plus. */
    private static void showSpellBoosts(OnlinePlayer player, Inventory before, Inventory after) {
        List<SpellBoost> now = after.spellBoosts();
        now.stream().filter(boost -> !before.spellBoosts().contains(boost))
                .forEach(boost -> player.connection().notify(new ItemNotification.SpellBoosted(boost)));
        before.spellBoosts().stream()
                .filter(old -> now.stream().noneMatch(boost -> boost.effectId() == old.effectId()
                        && boost.spellId() == old.spellId()))
                .forEach(old -> player.connection().notify(new ItemNotification.SpellBoosted(
                        new SpellBoost(old.effectId(), old.spellId(), 0))));
    }

    /** Montre au joueur chaque panoplie dont les objets portés ont changé, ou qu'il ne porte plus. */
    private static void showItemSets(OnlinePlayer player, Inventory before, Inventory after) {
        Map<Integer, WornItemSet> previous = new HashMap<>();
        before.wornItemSets().forEach(worn -> previous.put(worn.set().id(), worn));
        for (WornItemSet worn : after.wornItemSets()) {
            if (!worn.equals(previous.remove(worn.set().id()))) {
                player.connection().notify(ItemNotification.ItemSetChanged.of(worn));
            }
        }
        previous.keySet().stream().sorted()
                .forEach(setId -> player.connection().notify(ItemNotification.ItemSetChanged.removed(setId)));
    }
}
