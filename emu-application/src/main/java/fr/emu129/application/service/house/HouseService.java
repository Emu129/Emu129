package fr.emu129.application.service.house;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.house.HouseUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.HouseChestRepository;
import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.OwnedHouseRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.exchange.HouseChests;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.world.Scenery;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.house.AccessCode;
import fr.emu129.domain.house.House;
import fr.emu129.domain.house.HouseAccess;
import fr.emu129.domain.house.HouseChest;
import fr.emu129.domain.house.HouseSale;
import fr.emu129.domain.house.OwnedHouse;
import fr.emu129.domain.world.HouseDoor;

/**
 * Les maisons, comme en 1.29.1 : on achète à la porte une maison abandonnée ou mise en vente, on y range ses affaires
 * dans les coffres, et un code en garde l'entrée ou chaque coffre. Une maison appartient à un compte, qui n'en possède
 * qu'une. Une maison abandonnée reste ouverte à tous, mais ses coffres ne servent à personne.
 *
 * <p>Deux joueurs achètent ou ouvrent depuis deux connexions, donc deux fils d'exécution : tout passe par un verrou.
 */
public final class HouseService implements HouseUseCase {

    static final int MAX_HOUSES = 1;

    static final int LOCK_DOOR = 81;
    static final int ENTER = 84;
    static final int BUY = 97;
    static final int SELL = 98;
    static final int UNLOCK_DOOR = 100;
    static final int OPEN_CHEST = 104;
    static final int LOCK_CHEST = 105;
    static final int UNLOCK_CHEST = 106;
    static final int CHANGE_PRICE = 108;

    private static final Set<Integer> DOOR_SKILLS =
            Set.of(LOCK_DOOR, ENTER, BUY, SELL, UNLOCK_DOOR, CHANGE_PRICE);
    private static final Set<Integer> CHEST_SKILLS = Set.of(OPEN_CHEST, LOCK_CHEST, UNLOCK_CHEST);

    private final PresenceRegistry presence;
    private final AccountRepository accounts;
    private final HouseRepository houses;
    private final OwnedHouseRepository owned;
    private final HouseChestRepository chests;
    private final HouseChests contents;
    private final Scenery scenery;
    private final TeleportUseCase teleport;
    private final GuildDirectory guilds;
    private final Map<CharacterId, PendingWindow> windows = new HashMap<>();

    public HouseService(PresenceRegistry presence, AccountRepository accounts, HouseRepository houses,
                        OwnedHouseRepository owned, HouseChestRepository chests, HouseChests contents,
                        Scenery scenery, TeleportUseCase teleport, GuildDirectory guilds) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.houses = Objects.requireNonNull(houses, "houses");
        this.owned = Objects.requireNonNull(owned, "owned");
        this.chests = Objects.requireNonNull(chests, "chests");
        this.contents = Objects.requireNonNull(contents, "contents");
        this.scenery = Objects.requireNonNull(scenery, "scenery");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
    }

    // ------------------------------------------------------------------ ce que chacun voit

    @Override
    public synchronized List<HouseEvent> estateOf(AccountId accountId) {
        return owned.findByOwner(accountId).map(house -> {
            List<HouseEvent.ChestLock> locks = chests.findByHouse(house.houseId()).stream()
                    .map(chest -> new HouseEvent.ChestLock(chest.position(), chest.code().locks()))
                    .toList();
            HouseEvent ownership =
                    new HouseEvent.HouseOwned(house.houseId(), house.code().locks(), house.forSale());
            return locks.isEmpty() ? List.of(ownership)
                    : List.of(ownership, new HouseEvent.ChestLocksShown(locks));
        }).orElse(List.of());
    }

    @Override
    public synchronized void welcome(CharacterId characterId) {
        presence.find(characterId).ifPresent(player -> owned.takeSaleNotices(player.character().accountId())
                .forEach(sale -> tell(player, new HouseEvent.HouseSold(sale))));
    }

    @Override
    public synchronized List<HouseEvent.SignShown> signsAround(CharacterId characterId) {
        return presence.find(characterId).stream()
                .flatMap(player -> houses.findDoorsOn(player.mapId()).stream())
                .map(HouseDoor::houseId).distinct().sorted()
                .map(houseId -> signOf(houseId, characterId))
                .toList();
    }

    private HouseEvent.SignShown signOf(int houseId, CharacterId passerby) {
        Optional<OwnedHouse> house = owned.find(houseId);
        Optional<GuildIdentity> emblem = house.filter(found -> found.showsEmblemTo(guilds.guildOf(passerby)))
                .flatMap(OwnedHouse::share).flatMap(share -> guilds.find(share.guildId())).map(Guild::identity);
        return new HouseEvent.SignShown(houseId, house.map(found -> nameOf(found.owner())),
                priceOf(houseId, house) > 0, emblem);
    }

    /** Vide si le compte a disparu de la base des comptes : la maison, elle, reste dans la sauvegarde. */
    String nameOf(AccountId accountId) {
        return accounts.findById(accountId).map(Account::nickname).orElse("");
    }

    /** Ce que coûte la maison en ce moment ; 0 si elle n'est pas à vendre. */
    private long priceOf(int houseId, Optional<OwnedHouse> house) {
        return house.map(OwnedHouse::salePrice)
                .orElseGet(() -> houses.find(houseId).map(House::price).orElse(0L));
    }

    /** L'écriteau a changé : tous ceux qui sont devant une de ses portes le voient. */
    void refreshSign(int houseId) {
        houses.findDoors(houseId).stream().map(door -> door.door().mapId()).distinct()
                .flatMap(mapId -> presence.playersOn(mapId).stream())
                .forEach(player -> tell(player, signOf(houseId, player.character().id())));
    }

    // ------------------------------------------------------------------ portes

    @Override
    public boolean handles(int skillId) {
        return DOOR_SKILLS.contains(skillId) || CHEST_SKILLS.contains(skillId);
    }

    @Override
    public synchronized void use(CharacterId characterId, int cellId, int skillId) {
        Optional<OnlinePlayer> found = freePlayer(characterId);
        if (found.isEmpty()) {
            return;
        }
        OnlinePlayer player = found.get();
        MapPosition position = new MapPosition(player.mapId(), cellId);
        if (scenery.skillOn(position, skillId).isEmpty()) {
            return;
        }
        if (CHEST_SKILLS.contains(skillId)) {
            useChest(player, position, skillId);
            return;
        }
        houses.findDoorsOn(player.mapId()).stream()
                .filter(door -> door.door().equals(position))
                .findFirst()
                .ifPresent(door -> {
                    if (skillId == ENTER) {
                        enter(player, door);
                    } else {
                        manage(player, door.houseId(), skillId);
                    }
                });
    }

    @Override
    public synchronized void useIndoors(CharacterId characterId, int skillId) {
        freePlayer(characterId).ifPresent(player -> houses.findByRoom(player.mapId())
                .ifPresent(house -> manage(player, house.id(), skillId)));
    }

    private void enter(OnlinePlayer player, HouseDoor door) {
        pass(player, accessTo(player, door), () -> goInside(player, door), new PendingWindow.DoorUnlocking(door));
    }

    /** Une porte ou un coffre s'ouvre, demande son code ou reste fermé. */
    private void pass(OnlinePlayer player, HouseAccess access, Runnable opening, PendingWindow unlocking) {
        if (access == HouseAccess.OPEN) {
            opening.run();
        } else if (access == HouseAccess.LOCKED) {
            askCode(player, unlocking, false);
        } else {
            tell(player, new HouseEvent.AccessDenied());
        }
    }

    private HouseAccess accessTo(OnlinePlayer player, HouseDoor door) {
        return owned.find(door.houseId()).filter(house -> !isOwner(player, house))
                .map(house -> house.doorFor(guilds.guildOf(player.character().id()))).orElse(HouseAccess.OPEN);
    }

    private void goInside(OnlinePlayer player, HouseDoor door) {
        door.inside().ifPresent(inside -> bringTo(player.character().id(), inside));
    }

    /** Le menu d'une maison, à sa porte ou à l'intérieur. */
    private void manage(OnlinePlayer player, int houseId, int skillId) {
        Optional<OwnedHouse> house = owned.find(houseId);
        boolean owner = house.filter(found -> isOwner(player, found)).isPresent();
        switch (skillId) {
            case BUY -> {
                long price = priceOf(houseId, house);
                if (!owner && price > 0) {
                    openSale(player, houseId, price);
                }
            }
            case SELL, CHANGE_PRICE -> {
                if (owner) {
                    openSale(player, houseId, house.get().salePrice());
                }
            }
            case LOCK_DOOR, UNLOCK_DOOR -> {
                if (owner) {
                    askCode(player, new PendingWindow.DoorLocking(player.mapId(), houseId), true);
                }
            }
            default -> {
                // Le menu ne propose rien d'autre.
            }
        }
    }

    // ------------------------------------------------------------------ achat et vente

    private void openSale(OnlinePlayer player, int houseId, long price) {
        windows.put(player.character().id(), new PendingWindow.Sale(player.mapId(), houseId));
        tell(player, new HouseEvent.SaleWindowOpened(houseId, price));
    }

    @Override
    public synchronized void buy(CharacterId characterId, long price) {
        windowOf(characterId, PendingWindow.Sale.class).ifPresent(sale -> {
            OnlinePlayer buyer = presence.find(characterId).orElseThrow();
            closeSaleWindow(characterId);
            buy(buyer, sale.houseId(), price);
        });
    }

    private void buy(OnlinePlayer buyer, int houseId, long price) {
        AccountId account = buyer.character().accountId();
        Optional<OwnedHouse> former = owned.find(houseId);
        long asked = priceOf(houseId, former);
        if (asked != price || asked == 0 || former.filter(house -> isOwner(buyer, house)).isPresent()) {
            tell(buyer, asked == 0 ? new HouseEvent.NoLongerForSale() : new HouseEvent.PriceChanged(asked));
            return;
        }
        if (owned.findByOwner(account).isPresent()) {
            tell(buyer, new HouseEvent.HouseLimitReached(MAX_HOUSES));
            return;
        }
        Optional<AccountId> seller = former.map(OwnedHouse::owner);
        Optional<OnlinePlayer> present = seller.flatMap(this::findOnline);
        HouseSale sale = new HouseSale(price, nameOf(account));
        List<HouseEvent.ChestLock> unlocked = chests.findByHouse(houseId).stream()
                .map(chest -> new HouseEvent.ChestLock(chest.position(), false)).toList();
        if (!contents.settle(buyer.character().id(), price, houseId, seller, () -> {
            owned.save(OwnedHouse.boughtBy(account, houseId));
            if (present.isEmpty()) {
                seller.ifPresent(absent -> owned.addSaleNotice(absent, sale));
            }
        })) {
            tell(buyer, new HouseEvent.NotEnoughKamas());
            return;
        }
        present.ifPresent(player -> {
            tell(player, new HouseEvent.DoorLockChanged(houseId, false));
            unlocked.forEach(chest -> tell(player, new HouseEvent.ChestLockChanged(chest)));
            tell(player, new HouseEvent.HouseLost(houseId));
            tell(player, new HouseEvent.HouseSold(sale));
        });
        tell(buyer, new HouseEvent.HouseBought(houseId, price));
        tell(buyer, new HouseEvent.HouseOwned(houseId, false, false));
        refreshSign(houseId);
    }

    @Override
    public synchronized void setPrice(CharacterId characterId, long price) {
        windowOf(characterId, PendingWindow.Sale.class).ifPresent(sale -> {
            OnlinePlayer player = presence.find(characterId).orElseThrow();
            closeSaleWindow(characterId);
            owned.find(sale.houseId()).filter(house -> isOwner(player, house)).ifPresent(house -> {
                if (price < 0 || price > OwnedHouse.MAX_SALE_PRICE) {
                    tell(player, new HouseEvent.PriceRefused(house.houseId(), price));
                    // Le client la croit en vente à ce prix : on lui rend son état.
                    tell(player, new HouseEvent.HouseOwned(house.houseId(), house.code().locks(), house.forSale()));
                } else {
                    owned.save(house.withSalePrice(price));
                    tell(player, new HouseEvent.PriceSet(house.houseId(), price));
                    refreshSign(house.houseId());
                }
            });
        });
    }

    @Override
    public synchronized void closeSaleWindow(CharacterId characterId) {
        windows.remove(characterId);
        presence.find(characterId).ifPresent(player -> tell(player, new HouseEvent.SaleWindowClosed()));
    }

    // ------------------------------------------------------------------ coffres

    private void useChest(OnlinePlayer player, MapPosition position, int skillId) {
        Optional<House> room = houses.findByRoom(position.mapId());
        if (room.isEmpty()) {
            return;
        }
        Optional<OwnedHouse> house = owned.find(room.get().id());
        if (house.isEmpty()) {
            tell(player, new HouseEvent.ChestAbandoned());
            return;
        }
        boolean owner = isOwner(player, house.get());
        if (skillId != OPEN_CHEST) {
            if (owner) {
                askCode(player, new PendingWindow.ChestLocking(position), true);
            }
            return;
        }
        HouseChest chest = chestAt(position, house.get());
        HouseAccess access = owner ? HouseAccess.OPEN
                : house.get().chestFor(guilds.guildOf(player.character().id()), chest.code());
        pass(player, access, () -> openChest(player, chest), new PendingWindow.ChestUnlocking(position));
    }

    /** Un coffre n'est enregistré qu'une fois utilisé. */
    private HouseChest chestAt(MapPosition position, OwnedHouse house) {
        return chests.find(position).orElseGet(() -> chests.add(house.houseId(), position));
    }

    private void openChest(OnlinePlayer player, HouseChest chest) {
        contents.open(player.character().id(), chest)
                .ifPresent(content -> tell(player, new HouseEvent.ChestOpened(content)));
    }

    // ------------------------------------------------------------------ codes

    private void askCode(OnlinePlayer player, PendingWindow window, boolean changing) {
        windows.put(player.character().id(), window);
        tell(player, new HouseEvent.CodeRequested(changing));
    }

    @Override
    public synchronized void enterCode(CharacterId characterId, String text) {
        Optional<PendingWindow> window = windowOf(characterId, PendingWindow.class);
        if (window.isEmpty()) {
            return;
        }
        OnlinePlayer player = presence.find(characterId).orElseThrow();
        Optional<AccessCode> code = AccessCode.parse(text);
        if (code.isEmpty()) {
            tell(player, new HouseEvent.WrongCode());
            return;
        }
        switch (window.get()) {
            case PendingWindow.DoorUnlocking unlocking -> {
                HouseDoor door = unlocking.door();
                if (accessTo(player, door) == HouseAccess.FORBIDDEN) {
                    // Le propriétaire vient de réserver sa maison à sa guilde.
                    closeCodeWindow(characterId);
                    tell(player, new HouseEvent.AccessDenied());
                    return;
                }
                AccessCode expected = owned.find(door.houseId()).map(OwnedHouse::code).orElse(AccessCode.NONE);
                if (accept(player, expected, code.get())) {
                    goInside(player, door);
                }
            }
            case PendingWindow.ChestUnlocking unlocking -> {
                Optional<HouseChest> chest = chests.find(unlocking.chest());
                if (chest.isEmpty()) {
                    // La maison vient de changer de propriétaire : ce coffre est à rouvrir.
                    closeCodeWindow(characterId);
                } else if (accept(player, chest.get().code(), code.get())) {
                    openChest(player, chest.get());
                }
            }
            case PendingWindow.DoorLocking locking -> ownHouse(player, locking.houseId()).ifPresent(house -> {
                owned.save(house.withCode(code.get()));
                confirmChange(player, new HouseEvent.DoorLockChanged(house.houseId(), code.get().locks()));
            });
            case PendingWindow.ChestLocking locking -> houses.findByRoom(locking.mapId())
                    .flatMap(room -> ownHouse(player, room.id())).ifPresent(house -> {
                        chests.updateCode(chestAt(locking.chest(), house).id(), code.get());
                        confirmChange(player, new HouseEvent.ChestLockChanged(
                                new HouseEvent.ChestLock(locking.chest(), code.get().locks())));
                    });
            case PendingWindow.Sale sale -> {
                // Aucun code n'est demandé dans la fenêtre de vente.
            }
        }
    }

    /** Referme la fenêtre si le code est le bon ; sinon, le joueur peut en essayer un autre. */
    private boolean accept(OnlinePlayer player, AccessCode expected, AccessCode given) {
        if (!expected.opensWith(given)) {
            tell(player, new HouseEvent.WrongCode());
            return false;
        }
        closeCodeWindow(player.character().id());
        return true;
    }

    private void confirmChange(OnlinePlayer player, HouseEvent lock) {
        closeCodeWindow(player.character().id());
        tell(player, lock);
        tell(player, new HouseEvent.CodeChanged());
    }

    @Override
    public synchronized void closeCodeWindow(CharacterId characterId) {
        windows.remove(characterId);
        presence.find(characterId).ifPresent(player -> tell(player, new HouseEvent.CodeWindowClosed()));
    }

    // ------------------------------------------------------------------ mettre à la porte

    @Override
    public synchronized void kickOut(CharacterId characterId, long targetId) {
        Optional<OnlinePlayer> host = freePlayer(characterId);
        Optional<OwnedHouse> house = host.flatMap(player -> houses.findByRoom(player.mapId())
                .flatMap(room -> ownHouse(player, room.id())));
        if (house.isEmpty() || targetId <= 0) {
            return;
        }
        int houseId = house.get().houseId();
        Optional<OnlinePlayer> guest = freePlayer(new CharacterId(targetId))
                .filter(player -> !isOwner(player, house.get()))
                .filter(player -> houses.findByRoom(player.mapId()).filter(room -> room.id() == houseId).isPresent());
        Optional<HouseDoor> door = houses.findDoors(houseId).stream().findFirst();
        if (guest.isPresent() && door.isPresent()) {
            CharacterId guestId = guest.get().character().id();
            contents.close(guestId);
            windows.remove(guestId);
            bringTo(guestId, door.get().door());
            tell(guest.get(), new HouseEvent.KickedOut(nameOf(house.get().owner())));
        }
    }

    @Override
    public synchronized void leaveGame(CharacterId characterId) {
        windows.remove(characterId);
    }

    // ------------------------------------------------------------------

    Optional<OnlinePlayer> freePlayer(CharacterId characterId) {
        return presence.find(characterId).filter(player -> !player.fighting());
    }

    private Optional<OnlinePlayer> findOnline(AccountId accountId) {
        return presence.all().stream().filter(player -> player.character().accountId().equals(accountId)).findFirst();
    }

    /** La fenêtre ouverte, si le joueur est toujours sur la carte où il l'a ouverte. */
    private <W extends PendingWindow> Optional<W> windowOf(CharacterId characterId, Class<W> kind) {
        return freePlayer(characterId).flatMap(player -> Optional.ofNullable(windows.get(characterId))
                .filter(window -> window.mapId() == player.mapId())
                .filter(kind::isInstance).map(kind::cast));
    }

    Optional<OwnedHouse> ownHouse(OnlinePlayer player, int houseId) {
        return owned.find(houseId).filter(house -> isOwner(player, house));
    }

    private static boolean isOwner(OnlinePlayer player, OwnedHouse house) {
        return player.character().accountId().equals(house.owner());
    }

    private void bringTo(CharacterId characterId, MapPosition destination) {
        if (teleport.teleport(characterId, destination.mapId(), OptionalInt.of(destination.cellId()))
                instanceof TeleportResult.Teleported teleported) {
            presence.find(characterId).ifPresent(player -> player.connection()
                    .notify(new MapNotification.TeleportedAway(characterId, teleported.map())));
        }
    }

    static void tell(OnlinePlayer player, HouseEvent event) {
        player.connection().notify(new CharacterNotification.HouseChanged(event));
    }
}
