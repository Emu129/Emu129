package fr.emu129.application.service.exchange;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiPredicate;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.exchange.BankOpening;
import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.exchange.ShopOpening;
import fr.emu129.application.port.in.exchange.WorkshopOpening;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.exchange.TradeOffer;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.Kennel;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.job.Crushing;
import fr.emu129.domain.job.Forgemagic;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcBarter;

/**
 * Étals des PNJ marchands, échanges entre joueurs, coffres en banque et ateliers. Deux joueurs agissent depuis
 * deux connexions, donc deux fils d'exécution : tout passe par un seul verrou, ce qui suffit pour un serveur local.
 */
public final class ExchangeService implements ExchangeUseCase {

    /** Au-delà, une commande est sûrement une erreur ou une triche. */
    static final int MAX_QUANTITY = 100_000;

    /** Entre deux recettes d'une série. */
    static final Duration CRAFT_INTERVAL = Duration.ofMillis(200);
    /** Entre deux runes d'une série : le joueur regarde ce que devient l'objet et peut arrêter. */
    static final Duration FORGE_INTERVAL = Duration.ofMillis(600);

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final BankRepository banks;
    private final RandomGenerator random;
    private final Optional<Workshops> workshops;
    private final UnitOfWork unitOfWork;
    private final FightScheduler scheduler;
    private final Map<CharacterId, Activity> activities = new HashMap<>();
    private Clock clock = Clock.systemUTC();
    private BiPredicate<OnlinePlayer, ItemConditions> conditions = (player, asked) -> true;
    private OgrineSales ogrines = OgrineSales.NONE;

    public ExchangeService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                           ItemTemplateRepository templates, Inventories inventories, BankRepository banks,
                           RandomGenerator random) {
        this(presence, maps, populations, templates, inventories, banks, random, Optional.empty(), Runnable::run,
                (delay, task) -> {
                });
    }

    /**
     * @param workshops  ateliers des métiers ; vide : aucun atelier ne s'ouvre
     * @param unitOfWork enregistre un achat, un dépôt ou un échange en entier, ou pas du tout
     * @param scheduler  rythme les recettes faites à la suite
     */
    public ExchangeService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                           ItemTemplateRepository templates, Inventories inventories, BankRepository banks,
                           RandomGenerator random, Optional<Workshops> workshops, UnitOfWork unitOfWork,
                           FightScheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.workshops = Objects.requireNonNull(workshops, "workshops");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.banks = Objects.requireNonNull(banks, "banks");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** @param timekeeper donne l'heure qu'il est au gardien du chanil */
    public void keepTimeWith(Clock timekeeper) {
        this.clock = Objects.requireNonNull(timekeeper, "timekeeper");
    }

    /** @param check dit si un joueur remplit les conditions d'une vente contre des jetons */
    public void checkConditionsWith(BiPredicate<OnlinePlayer, ItemConditions> check) {
        this.conditions = Objects.requireNonNull(check, "check");
    }

    /** @param sales les PNJ qui vendent contre des ogrines */
    public void sellForOgrinesWith(OgrineSales sales) {
        this.ogrines = Objects.requireNonNull(sales, "sales");
    }

    // ------------------------------------------------------------------ étals des PNJ

    @Override
    public synchronized ShopOpening openShop(CharacterId characterId, int npcActorId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new ShopOpening.Refused("not in game");
        }
        if (activities.containsKey(characterId)) {
            return new ShopOpening.Refused("already trading");
        }
        Optional<Npc> npc = npcNear(player.get(), npcActorId);
        if (npc.isEmpty()) {
            return new ShopOpening.Refused("no NPC " + npcActorId + " on map " + player.get().mapId());
        }
        List<ShopOpening.Offer> offered = offeredBy(npc.get().template().id(), player.get());
        if (offered.isEmpty()) {
            return new ShopOpening.Refused("NPC " + npc.get().template().id() + " sells nothing");
        }
        activities.put(characterId, new Shopping(offered));
        if (offered.stream().anyMatch(ShopOpening.Offer::isInOgrines)) {
            showOgrines(player.get().character());
        }
        return new ShopOpening.Opened(npcActorId, offered);
    }

    @Override
    public void showOgrines(CharacterId characterId) {
        presence.find(characterId).ifPresent(player -> showOgrines(player.character()));
    }

    private void showOgrines(PlayerCharacter character) {
        notify(character.id(), new ExchangeNotification.OgrinesChanged(ogrines.balance(character.accountId())));
    }

    private ShopOpening.Offer offerOf(int npcTemplateId, ItemTemplate item) {
        OptionalInt price = ogrines.priceOf(npcTemplateId, item);
        return price.isPresent() ? ShopOpening.Offer.inOgrines(item, price.getAsInt()) : ShopOpening.Offer.inKamas(item);
    }

    private List<ShopOpening.Offer> offeredBy(int npcTemplateId, OnlinePlayer player) {
        return Stream.concat(templates.findSoldBy(npcTemplateId).stream().map(item -> offerOf(npcTemplateId, item)),
                templates.findTokenSalesOf(npcTemplateId).stream().filter(sale -> conditions.test(player, sale.condition()))
                        .flatMap(sale -> templates.findById(sale.itemTemplateId())
                                .map(item -> new ShopOpening.Offer(item, sale.price(), OptionalInt.of(sale.tokenTemplateId())))
                                .stream())).toList();
    }

    /** Le PNJ que le joueur a devant lui, sur sa carte. */
    Optional<Npc> npcNear(OnlinePlayer player, int npcActorId) {
        return maps.findById(player.mapId())
                .map(populations::of)
                .flatMap(population -> population.npcs().stream()
                        .filter(found -> found.actorId() == npcActorId)
                        .findFirst());
    }

    @Override
    public synchronized boolean buy(CharacterId characterId, int templateId, int quantity) {
        if (!(activities.get(characterId) instanceof Shopping shopping) || quantity <= 0 || quantity > MAX_QUANTITY) {
            return false;
        }
        Optional<ShopOpening.Offer> offer = shopping.offered().stream()
                .filter(offered -> offered.item().id() == templateId)
                .findFirst();
        Optional<Kamas> kamas = inventories.kamasOf(characterId);
        if (offer.isEmpty() || kamas.isEmpty()) {
            return false;
        }
        long cost = (long) offer.get().price() * quantity;
        if (offer.get().isInOgrines()) {
            return buyForOgrines(characterId, offer.get().item(), quantity, cost);
        }
        OptionalInt token = offer.get().token();
        long owned = token.isPresent() ? inventories.of(characterId).carried(token.getAsInt()) : kamas.get().amount();
        if (owned < cost) {
            return false;
        }
        atomically(List.of(characterId), () -> {
            if (token.isPresent()) {
                inventories.take(characterId, token.getAsInt(), (int) cost);
            } else {
                inventories.setKamas(characterId, kamas.get().minus(cost));
            }
            Inventory inventory = inventories.of(characterId);
            ItemTemplate bought = offer.get().item();
            inventories.apply(characterId, inventory, inventory.add(bought, quantity, bought.roll(random)));
        });
        return true;
    }

    /** L'objet est lié au compte qui l'a payé. */
    private boolean buyForOgrines(CharacterId characterId, ItemTemplate bought, int quantity, long cost) {
        PlayerCharacter buyer = presence.find(characterId).orElseThrow().character();
        List<ItemEffect> effects = new ArrayList<>(bought.roll(random));
        effects.add(ItemEffect.fixed(ItemEffect.ACCOUNT_BOUND, 0));
        String detail = bought.name() + (quantity > 1 ? " x " + quantity : "");
        boolean paid = ogrines.pay(buyer.accountId(), cost, detail, () -> atomically(List.of(characterId), () -> {
            Inventory inventory = inventories.of(characterId);
            inventories.apply(characterId, inventory, inventory.add(bought, quantity, effects));
        }));
        if (!paid) {
            notify(characterId, new ChatNotification.Information("Il te manque des ogrines pour cet achat."));
        }
        showOgrines(buyer);
        return paid;
    }

    @Override
    public synchronized boolean sell(CharacterId characterId, long itemId, int quantity) {
        if (!(activities.get(characterId) instanceof Shopping) || itemId <= 0 || quantity <= 0) {
            return false;
        }
        Inventory inventory = inventories.of(characterId);
        Optional<Item> item = inventories.findToHandOver(characterId, inventory, itemId);
        Optional<Kamas> kamas = inventories.kamasOf(characterId);
        if (item.isEmpty() || kamas.isEmpty()) {
            return false;
        }
        int sold = Math.min(quantity, item.get().quantity());
        Optional<List<InventoryChange>> changes = inventory.remove(item.get().id(), sold);
        if (changes.isEmpty()) {
            return false;
        }
        atomically(List.of(characterId), () -> {
            inventories.apply(characterId, inventory, changes.get());
            inventories.setKamas(characterId, kamas.get().plus(item.get().template().resalePrice(sold)));
        });
        return true;
    }

    // ------------------------------------------------------------------ coffre en banque

    @Override
    public synchronized BankOpening openBank(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new BankOpening.Refused("not in game");
        }
        if (activities.containsKey(characterId)) {
            return new BankOpening.Refused("already trading");
        }
        Optional<Kamas> carried = inventories.kamasOf(characterId);
        if (carried.isEmpty()) {
            return new BankOpening.Refused("unknown character");
        }
        AccountId account = player.get().character().accountId();
        Bank bank = banks.load(account);
        long cost = bank.openingCost();
        if (carried.get().amount() < cost) {
            return new BankOpening.TooExpensive(cost);
        }
        if (cost > 0) {
            inventories.setKamas(characterId, carried.get().minus(cost));
        }
        activities.put(characterId, new Storing(new AccountVault(banks, account)));
        return new BankOpening.Opened(bank, cost);
    }

    /** Dépose des exemplaires d'un objet du sac (pas porté) dans le coffre ; tous s'il en demande plus. */
    private void deposit(CharacterId characterId, Storing storing, long itemId, int quantity) {
        Inventory inventory = inventories.of(characterId);
        Optional<Item> item = storing.vault() instanceof AccountVault
                ? inventories.findToBank(characterId, inventory, itemId)
                : inventories.findToHandOver(characterId, inventory, itemId);
        if (item.isEmpty() || quantity <= 0 || quantity > MAX_QUANTITY) {
            return;
        }
        int moved = Math.min(quantity, item.get().quantity());
        inventories.apply(characterId, inventory, inventory.remove(item.get().id(), moved).orElseThrow());
        Inventory stored = storing.vault().load().items();
        applyTo(storing.vault(), stored,
                stored.add(item.get().template(), moved, item.get().effects()));
    }

    @Override
    public synchronized void transferAll(CharacterId characterId, boolean onlyStored, Set<Long> itemIds) {
        if (!(activities.get(characterId) instanceof Storing storing)) {
            return;
        }
        Set<Integer> stored = storing.vault().load().items().items().stream()
                .map(item -> item.template().id()).collect(Collectors.toSet());
        List<Item> moved = inventories.of(characterId).items().stream()
                .filter(item -> itemIds.contains(item.id().value())
                        && (storing.vault() instanceof AccountVault ? item.canJoinAccountBank() : item.canLeaveBag()))
                .filter(item -> !onlyStored || stored.contains(item.template().id()))
                .toList();
        atomically(List.of(characterId), () -> moved.forEach(item -> deposit(characterId, storing, item.id().value(),
                Math.min(item.quantity(), MAX_QUANTITY))));
    }

    /** Retire des exemplaires d'un objet du coffre, rangés dans le sac ; tous s'il en demande plus. */
    private void withdraw(CharacterId characterId, Storing storing, long itemId, int quantity) {
        Inventory stored = storing.vault().load().items();
        Optional<Item> item = stored.find(new ItemId(itemId));
        if (item.isEmpty() || quantity <= 0 || quantity > MAX_QUANTITY) {
            return;
        }
        int moved = Math.min(quantity, item.get().quantity());
        applyTo(storing.vault(), stored, stored.remove(item.get().id(), moved).orElseThrow());
        Inventory inventory = inventories.of(characterId);
        inventories.apply(characterId, inventory,
                inventory.add(item.get().template(), moved, item.get().effects()));
    }

    /** Dépose (montant positif) ou retire (négatif) des kamas, sans dépasser ce qu'il y a de chaque côté. */
    private void moveStoredKamas(CharacterId characterId, Storing storing, long amount) {
        Optional<Kamas> carried = inventories.kamasOf(characterId);
        if (amount == 0 || carried.isEmpty()) {
            return;
        }
        Kamas stored = storing.vault().load().kamas();
        Kamas after;
        if (amount > 0) {
            long moved = Math.min(amount, carried.get().amount());
            after = stored.plus(moved);
            storing.vault().updateKamas(after);
            inventories.setKamas(characterId, carried.get().minus(moved));
        } else {
            long moved = amount == Long.MIN_VALUE ? stored.amount() : Math.min(-amount, stored.amount());
            after = stored.minus(moved);
            storing.vault().updateKamas(after);
            inventories.setKamas(characterId, carried.get().plus(moved));
        }
        notify(characterId, new ExchangeNotification.BankKamasChanged(after.amount()));
    }

    /** Verse des kamas dans le coffre d'un compte, qu'il soit en jeu ou non. */
    void creditBank(AccountId account, long amount) {
        Kamas after = banks.load(account).kamas().plus(amount);
        banks.updateKamas(account, after);
        notifyViewers(new AccountVault(banks, account), new ExchangeNotification.BankKamasChanged(after.amount()));
    }

    /** Range des objets dans le coffre d'un compte, qu'il soit en jeu ou non. */
    void storeInBank(AccountId account, ItemTemplate template, int quantity, List<ItemEffect> effects) {
        Vault vault = new AccountVault(banks, account);
        Inventory stored = vault.load().items();
        applyTo(vault, stored, stored.add(template, quantity, effects));
    }

    /** Enregistre les changements du coffre et montre chaque objet dans son nouvel état à qui l'a ouvert. */
    private void applyTo(Vault vault, Inventory before, List<InventoryChange> changes) {
        for (InventoryChange change : changes) {
            notifyViewers(vault, switch (change) {
                case InventoryChange.Created created ->
                        new ExchangeNotification.BankItemChanged(vault.add(created.draft()));
                case InventoryChange.QuantityChanged changed -> {
                    vault.updateQuantity(changed.itemId(), changed.quantity());
                    Item stack = before.find(changed.itemId()).orElseThrow();
                    yield new ExchangeNotification.BankItemChanged(new Item(stack.id(), stack.template(),
                            changed.quantity(), Optional.empty(), stack.effects()));
                }
                case InventoryChange.Deleted deleted -> {
                    vault.delete(deleted.itemId());
                    yield new ExchangeNotification.BankItemRemoved(deleted.itemId());
                }
                case InventoryChange.Moved moved -> throw new IllegalStateException("Nothing is worn in a chest");
                case InventoryChange.EffectsChanged changed ->
                        throw new IllegalStateException("Items do not change in a chest");
            });
        }
    }

    private void notifyViewers(Vault vault, GameNotification notification) {
        activities.forEach((characterId, activity) -> {
            if (activity instanceof Storing storing && storing.vault().equals(vault)) {
                notify(characterId, notification);
            }
        });
    }

    /** Il est dans un échange ou devant un coffre : on ne peut pas l'emmener au combat. */
    public synchronized boolean isExchanging(CharacterId characterId) {
        return isBusy(characterId);
    }

    // ------------------------------------------------- hôtels de vente et marchands (AuctionService, MerchantService)

    boolean isBusy(CharacterId characterId) {
        return activities.containsKey(characterId);
    }

    void begin(CharacterId characterId, Activity activity) {
        activities.put(characterId, activity);
    }

    <A extends Activity> Optional<A> activityOf(CharacterId characterId, Class<A> kind) {
        return Optional.ofNullable(activities.get(characterId)).filter(kind::isInstance).map(kind::cast);
    }

    /** Les joueurs occupés à cette activité. */
    <A extends Activity> Map<CharacterId, A> occupiedWith(Class<A> kind) {
        Map<CharacterId, A> occupied = new HashMap<>();
        activities.forEach((characterId, activity) -> {
            if (kind.isInstance(activity)) {
                occupied.put(characterId, kind.cast(activity));
            }
        });
        return occupied;
    }

    // ------------------------------------------------------------------ troc avec les PNJ

    @Override
    public synchronized boolean openBarter(CharacterId characterId, int npcActorId) {
        Optional<OnlinePlayer> player = presence.find(characterId).filter(found -> !found.fighting());
        if (player.isEmpty() || activities.containsKey(characterId)) {
            return false;
        }
        int npcTemplateId = templateNear(player.get(), npcActorId);
        if (Pets.resurrectsPets(npcTemplateId)) {
            return openPetResurrection(characterId, npcActorId);
        }
        List<NpcBarter> barters = templates.findBartersOf(npcTemplateId);
        if (barters.isEmpty()) {
            return false;
        }
        activities.put(characterId, new Bartering(npcActorId, barters));
        notify(characterId, new ExchangeNotification.BarterOpened(npcActorId));
        return true;
    }

    /** Modèle du PNJ que le joueur a devant lui ; 0 s'il n'y est pas. */
    private int templateNear(OnlinePlayer player, int npcActorId) {
        return npcNear(player, npcActorId).map(npc -> npc.template().id()).orElse(0);
    }

    /** Le joueur pose des exemplaires d'un objet, ou les reprend ; le PNJ revoit ce qu'il donne en échange. */
    private void changeBarter(CharacterId characterId, Bartering table, Item item, TradeOffer updated) {
        if (updated.equals(table.offer())) {
            return;
        }
        table.place(updated);
        notify(characterId, new ExchangeNotification.TradeItemChanged(true, item, updated.quantityOf(item.id())));
        Optional<Item> proposed = table.deal(inventories.of(characterId)).flatMap(deal ->
                templates.findById(deal.itemTemplateId()).map(template -> new Item(new ItemId(template.id()), template,
                        deal.quantity(), Optional.empty(), template.effects())));
        if (proposed.equals(table.proposed())) {
            return;
        }
        table.proposed().ifPresent(former -> notify(characterId,
                new ExchangeNotification.TradeItemChanged(false, former, 0)));
        proposed.ifPresent(offered -> notify(characterId,
                new ExchangeNotification.TradeItemChanged(false, offered, offered.quantity())));
        table.propose(proposed);
        notify(characterId, new ExchangeNotification.BarterReadinessChanged(table.npcActorId(), proposed.isPresent()));
    }

    /** Ce qui est posé contre ce que propose le PNJ ; rien ne se passe tant que le compte n'y est pas. */
    private void barter(CharacterId characterId, Bartering table) {
        Inventory inventory = inventories.of(characterId);
        Optional<Bartering.Deal> deal = table.deal(inventory);
        Optional<ItemTemplate> given = deal.flatMap(found -> templates.findById(found.itemTemplateId()));
        if (given.isEmpty()) {
            return;
        }
        activities.remove(characterId);
        if (!table.offer().isCoveredBy(inventory, Kamas.ZERO)) {
            notify(characterId, new ExchangeNotification.ExchangeClosed(false));
            return;
        }
        atomically(List.of(characterId), () -> {
            handOver(characterId, inventory, table.offer());
            inventories.give(characterId, given.get(), deal.get().quantity(), given.get().roll(random));
        });
        notify(characterId, new ExchangeNotification.ExchangeClosed(true));
    }

    // ------------------------------------------------------------------ résurrection des familiers

    @Override
    public synchronized boolean openPetResurrection(CharacterId characterId, int npcActorId) {
        Optional<OnlinePlayer> player = presence.find(characterId).filter(found -> !found.fighting());
        if (player.isEmpty() || activities.containsKey(characterId)
                || !Pets.resurrectsPets(templateNear(player.get(), npcActorId))) {
            return false;
        }
        activities.put(characterId, new PetResurrection(Pets.resurrectionPowder(
                templateNear(player.get(), npcActorId))));
        notify(characterId, new ItemNotification.PetResurrectionOpened(npcActorId));
        return true;
    }

    /** Pose un fantôme de familier ou une poudre de résurrection, un seul de chaque ; le reste n'a rien à y faire. */
    private void addToResurrection(CharacterId characterId, PetResurrection table, long itemId) {
        Optional<Item> item = inventories.findToHandOver(characterId, inventories.of(characterId), itemId);
        if (item.isEmpty()) {
            return;
        }
        if (item.get().template().id() == table.powderTemplateId && table.powder.isEmpty()) {
            table.powder = item;
        } else if (table.ghost.isEmpty() && Pets.revived(item.get(), templates::findById).isPresent()) {
            table.ghost = item;
        } else {
            return;
        }
        notify(characterId, new ExchangeNotification.TradeItemChanged(true, item.get(), 1));
        showRevived(characterId, table, 1);
    }

    private void removeFromResurrection(CharacterId characterId, PetResurrection table, long itemId) {
        ItemId id = new ItemId(itemId);
        Optional<Item> removed = table.ghost.filter(item -> item.id().equals(id))
                .or(() -> table.powder.filter(item -> item.id().equals(id)));
        if (removed.isEmpty()) {
            return;
        }
        showRevived(characterId, table, 0);
        table.ghost = table.ghost.filter(item -> !item.id().equals(id));
        table.powder = table.powder.filter(item -> !item.id().equals(id));
        notify(characterId, new ExchangeNotification.TradeItemChanged(true, removed.get(), 0));
    }

    /** Montre, une fois le fantôme et la poudre posés, le familier qu'il redeviendra (ou le retire). */
    private void showRevived(CharacterId characterId, PetResurrection table, int quantity) {
        if (table.powder.isPresent()) {
            table.ghost.flatMap(ghost -> Pets.revived(ghost, templates::findById).map(draft -> draft.withId(ghost.id())))
                    .ifPresent(pet -> notify(characterId, new ExchangeNotification.TradeItemChanged(false, pet, quantity)));
        }
    }

    /** Le fantôme et la poudre contre le familier ; rien ne se passe si le joueur n'a plus l'un des deux. */
    private void resurrect(CharacterId characterId, PetResurrection table) {
        if (table.ghost.isEmpty() || table.powder.isEmpty()) {
            return;
        }
        activities.remove(characterId);
        Inventory inventory = inventories.of(characterId);
        Optional<Item> ghost = inventory.find(table.ghost.get().id());
        Optional<ItemDraft> pet = ghost.flatMap(found -> Pets.revived(found, templates::findById));
        if (pet.isEmpty() || inventory.find(table.powder.get().id()).isEmpty()) {
            notify(characterId, new ExchangeNotification.ExchangeClosed(false));
            return;
        }
        List<InventoryChange> changes = new ArrayList<>(inventory.remove(table.powder.get().id(), 1).orElseThrow());
        changes.addAll(inventory.remove(ghost.get().id(), 1).orElseThrow());
        changes.add(new InventoryChange.Created(pet.get()));
        atomically(List.of(characterId), () -> inventories.apply(characterId, inventory, changes));
        notify(characterId, new ExchangeNotification.ExchangeClosed(true));
    }

    // ------------------------------------------------------------------ chanil

    @Override
    public synchronized boolean openKennel(CharacterId characterId, int npcActorId) {
        Optional<OnlinePlayer> player = presence.find(characterId).filter(found -> !found.fighting());
        if (player.isEmpty() || activities.containsKey(characterId)
                || !Kennel.isKeptBy(templateNear(player.get(), npcActorId))) {
            return false;
        }
        activities.put(characterId, new KennelDesk(npcActorId));
        notify(characterId, new ItemNotification.KennelOpened(npcActorId));
        return true;
    }

    /** Pose un familier ou un certificat, un seul : le gardien dit combien il demande. */
    private void bringToKennel(CharacterId characterId, KennelDesk desk, long itemId) {
        Optional<Item> item = inventories.findToHandOver(characterId, inventories.of(characterId), itemId);
        if (item.isEmpty() || !desk.bring(item.get(), clock.instant(), templates::findById)) {
            return;
        }
        notify(characterId, new ExchangeNotification.TradeItemChanged(true, item.get(), 1));
        notify(characterId, new ChatNotification.Information("Le gardien du chanil demande "
                + desk.offer().orElseThrow().price() + " kamas."));
        reviewKennel(characterId, desk);
    }

    private void takeBackFromKennel(CharacterId characterId, KennelDesk desk, long itemId) {
        desk.brought().filter(item -> item.id().value() == itemId).ifPresent(item -> {
            if (desk.agreed()) {
                showKeeperSide(characterId, desk, false);
            }
            desk.takeBack();
            notify(characterId, new ExchangeNotification.TradeItemChanged(true, item, 0));
        });
    }

    private void payKennel(CharacterId characterId, KennelDesk desk, long amount) {
        long owned = inventories.kamasOf(characterId).map(Kamas::amount).orElse(0L);
        long paid = Math.clamp(amount, 0, owned);
        desk.pay(paid);
        notify(characterId, new ExchangeNotification.TradeKamasChanged(true, paid));
        reviewKennel(characterId, desk);
    }

    /** Le gardien pose ce qu'il rend quand la somme y est, et le reprend quand elle n'y est plus. */
    private void reviewKennel(CharacterId characterId, KennelDesk desk) {
        if (desk.isPaid() != desk.agreed()) {
            showKeeperSide(characterId, desk, desk.isPaid());
        }
    }

    private void showKeeperSide(CharacterId characterId, KennelDesk desk, boolean agreed) {
        Item given = desk.offer().orElseThrow().given().withId(desk.brought().orElseThrow().id());
        desk.agree(agreed);
        notify(characterId, new ExchangeNotification.TradeItemChanged(false, given, agreed ? 1 : 0));
        notify(characterId, new ExchangeNotification.BarterReadinessChanged(desk.npcActorId(), agreed));
    }

    /** Le familier contre son certificat, ou l'inverse ; le gardien ne prend que ce qu'il a demandé. */
    private void concludeKennel(CharacterId characterId, KennelDesk desk) {
        if (!desk.agreed()) {
            return;
        }
        activities.remove(characterId);
        Inventory inventory = inventories.of(characterId);
        Kennel.Offer offer = desk.offer().orElseThrow();
        Kamas owned = inventories.kamasOf(characterId).orElse(Kamas.ZERO);
        Optional<List<InventoryChange>> removal = inventory.remove(desk.brought().orElseThrow().id(), 1);
        if (removal.isEmpty() || owned.amount() < offer.price()) {
            notify(characterId, new ExchangeNotification.ExchangeClosed(false));
            return;
        }
        List<InventoryChange> changes = new ArrayList<>(removal.get());
        changes.add(new InventoryChange.Created(offer.given()));
        atomically(List.of(characterId), () -> {
            inventories.setKamas(characterId, new Kamas(owned.amount() - offer.price()));
            inventories.apply(characterId, inventory, changes);
        });
        notify(characterId, new ExchangeNotification.ExchangeClosed(true));
    }

    // ------------------------------------------------------------------ ateliers

    @Override
    public synchronized WorkshopOpening openWorkshop(CharacterId characterId, int skillId) {
        if (workshops.isEmpty()) {
            return new WorkshopOpening.Refused(WorkshopOpening.Reason.NOT_A_WORKSHOP);
        }
        if (presence.find(characterId).isEmpty() || activities.containsKey(characterId)) {
            return new WorkshopOpening.Refused(WorkshopOpening.Reason.BUSY);
        }
        WorkshopOpening opening = workshops.get().access(characterId, skillId);
        if (opening instanceof WorkshopOpening.Opened opened) {
            activities.put(characterId, new Workshop(opened.skillId(), opened.slots()));
        }
        return opening;
    }

    @Override
    public synchronized boolean openCrafterBook(CharacterId characterId) {
        if (presence.find(characterId).isEmpty() || activities.containsKey(characterId)) {
            return false;
        }
        activities.put(characterId, new CrafterBook(0));
        return true;
    }

    /** Pose des ingrédients : un objet du sac, pas porté, et pas plus de sortes que de cases. */
    private void addIngredient(CharacterId characterId, Workshop workshop, long itemId, int quantity) {
        ItemId id = new ItemId(itemId);
        Optional<Item> item = inventories.findToHandOver(characterId, inventories.of(characterId), itemId);
        if (workshop.loop != null || item.isEmpty() || quantity <= 0
                || workshop.skillId == Crushing.SKILL && !Crushing.accepts(item.get().template())
                || workshop.ingredients.quantityOf(id) == 0 && workshop.ingredients.items().size() >= workshop.slots) {
            return;
        }
        TradeOffer updated = workshop.ingredients.adding(id, quantity, item.get().quantity());
        if (!updated.equals(workshop.ingredients)) {
            workshop.ingredients = updated;
            notify(characterId, new ExchangeNotification.TradeItemChanged(true, item.get(), updated.quantityOf(id)));
        }
    }

    private void removeIngredient(CharacterId characterId, Workshop workshop, long itemId, int quantity) {
        ItemId id = new ItemId(itemId);
        Optional<Item> item = inventories.of(characterId).find(id);
        if (workshop.loop != null || workshop.ingredients.quantityOf(id) == 0 || item.isEmpty() || quantity <= 0) {
            return;
        }
        workshop.ingredients = workshop.ingredients.removing(id, quantity);
        notify(characterId, new ExchangeNotification.TradeItemChanged(true, item.get(),
                workshop.ingredients.quantityOf(id)));
    }

    /**
     * Tente la recette posée ; les ingrédients quittent l'atelier et sont retenus pour la refaire.
     *
     * @param repeating vrai quand la recette est refaite : le manque d'ingrédients est annoncé par la fin de la
     *                  boucle
     */
    private Workshops.Outcome craft(CharacterId characterId, Workshop workshop, boolean repeating) {
        Map<ItemId, Integer> ingredients = new LinkedHashMap<>(workshop.ingredients.items());
        workshop.ingredients = TradeOffer.EMPTY;
        workshop.last = ingredients;
        AtomicReference<Workshops.Outcome> crafting = new AtomicReference<>();
        atomically(List.of(characterId), () -> crafting.set(workshop.skillId == Crushing.SKILL
                ? workshops.orElseThrow().crush(characterId, ingredients)
                : workshops.orElseThrow().craft(Workshops.Order.alone(
                        presence.find(characterId).orElseThrow().character(), workshop.skillId, ingredients))));
        Workshops.Outcome outcome = crafting.get();
        switch (outcome) {
            case Workshops.Outcome.Crafted crafted -> {
                notify(characterId, new ExchangeNotification.TradeItemChanged(false, crafted.item(), 1));
                notify(characterId, new JobNotification.CraftEnded(JobNotification.CraftResult.CRAFTED,
                        crafted.item().template().id()));
            }
            case Workshops.Outcome.Forged forged -> {
                Map<ItemId, Integer> again = new LinkedHashMap<>();
                again.put(forged.item().id(), 1);
                // Une tentative n'use qu'une rune de chaque pile.
                ingredients.forEach((id, quantity) -> {
                    if (!id.equals(forged.replaced()) && quantity > 1) {
                        again.put(id, quantity - 1);
                    }
                });
                workshop.last = again;
                notify(characterId, new ExchangeNotification.TradeItemChanged(false, forged.item(), 1));
                notify(characterId, new JobNotification.ForgemagicApplied(forged.outcome(), forged.lostPower()));
                notify(characterId, new JobNotification.CraftEnded(forged.outcome() == Forgemagic.Outcome.FAILURE
                        ? JobNotification.CraftResult.FAILED : JobNotification.CraftResult.CRAFTED,
                        forged.item().template().id()));
                if (!repeating) {
                    // L'objet et les runes qui restent sont prêts pour la tentative suivante.
                    replayCraft(characterId);
                }
            }
            case Workshops.Outcome.Crushed crushed -> {
                workshop.last = Map.of();
                crushed.runes().forEach((rune, count) ->
                        notify(characterId, new ExchangeNotification.TradeItemChanged(false, rune, count)));
            }
            case Workshops.Outcome.Failed failed -> notify(characterId,
                    new JobNotification.CraftEnded(JobNotification.CraftResult.FAILED, failed.templateId()));
            case Workshops.Outcome.NoRecipe none -> notify(characterId,
                    new JobNotification.CraftEnded(JobNotification.CraftResult.NO_RECIPE, 0));
            case Workshops.Outcome.MissingIngredients missing -> {
                if (!repeating) {
                    notify(characterId, new JobNotification.CraftEnded(JobNotification.CraftResult.NO_RECIPE, 0));
                }
            }
        }
        return outcome;
    }

    @Override
    public synchronized void setCraftQuantity(CharacterId characterId, int quantity) {
        if (activities.get(characterId) instanceof Workshop workshop && workshop.loop == null
                && workshop.skillId != Crushing.SKILL && !workshops.orElseThrow().isForge(workshop.skillId)) {
            workshop.quantity = Math.clamp(quantity, 1, MAX_QUANTITY);
            notify(characterId, new JobNotification.CraftQuantityChanged(workshop.quantity));
        }
    }

    @Override
    public synchronized void repeatCraft(CharacterId characterId, int times) {
        if (!(activities.get(characterId) instanceof Workshop workshop) || workshop.loop != null
                || workshop.last.isEmpty() || times <= 0) {
            return;
        }
        workshop.loop = new CraftLoop(Math.min(times, MAX_QUANTITY));
        scheduleNextCraft(characterId, workshop);
    }

    @Override
    public synchronized void stopCraft(CharacterId characterId) {
        if (activities.get(characterId) instanceof Workshop workshop && workshop.loop != null) {
            endLoop(characterId, workshop, JobNotification.CraftLoopEnd.INTERRUPTED);
        }
    }

    /** Une recette de la série, puis la suivante un peu plus tard. */
    private void craftOnceMore(CharacterId characterId, Workshop workshop) {
        CraftLoop loop = workshop.loop;
        Workshops.Outcome outcome = craft(characterId, workshop, true);
        if (outcome instanceof Workshops.Outcome.MissingIngredients) {
            endLoop(characterId, workshop, JobNotification.CraftLoopEnd.OUT_OF_INGREDIENTS);
            return;
        }
        notify(characterId, new JobNotification.CraftLoopProgressed(loop.next(), loop.total()));
        if (outcome instanceof Workshops.Outcome.NoRecipe) {
            endLoop(characterId, workshop, JobNotification.CraftLoopEnd.NO_RECIPE);
        } else if (loop.isOver()) {
            endLoop(characterId, workshop, JobNotification.CraftLoopEnd.DONE);
        } else {
            scheduleNextCraft(characterId, workshop);
        }
    }

    /** Repose les ingrédients, pour que le joueur voie ce qui va servir, et laisse le temps d'arrêter. */
    private void scheduleNextCraft(CharacterId characterId, Workshop workshop) {
        CraftLoop loop = workshop.loop;
        Inventory inventory = inventories.of(characterId);
        if (!new TradeOffer(workshop.last, 0).isCoveredBy(inventory, Kamas.ZERO)) {
            endLoop(characterId, workshop, JobNotification.CraftLoopEnd.OUT_OF_INGREDIENTS);
            return;
        }
        workshop.ingredients = new TradeOffer(workshop.last, 0);
        workshop.last.forEach((id, quantity) -> notify(characterId,
                new ExchangeNotification.TradeItemChanged(true, inventory.find(id).orElseThrow(), quantity)));
        scheduler.schedule(workshops.orElseThrow().isForge(workshop.skillId) ? FORGE_INTERVAL : CRAFT_INTERVAL, () -> {
            synchronized (this) {
                if (activities.get(characterId) == workshop && workshop.loop == loop
                        && presence.find(characterId).isPresent()) {
                    craftOnceMore(characterId, workshop);
                }
            }
        });
    }

    /** Fin de la série : les ingrédients reposés pour la suite reviennent dans le sac, sauf l'objet d'une forge. */
    private void endLoop(CharacterId characterId, Workshop workshop, JobNotification.CraftLoopEnd end) {
        workshop.loop = null;
        workshop.quantity = 1;
        if (!workshops.orElseThrow().isForge(workshop.skillId)) {
            new LinkedHashMap<>(workshop.ingredients.items()).forEach((id, quantity) ->
                    removeIngredient(characterId, workshop, id.value(), quantity));
        }
        notify(characterId, new JobNotification.CraftLoopEnded(end));
    }

    @Override
    public synchronized void replayCraft(CharacterId characterId) {
        if (activities.get(characterId) instanceof Workshop workshop && workshop.loop == null
                && workshop.ingredients.items().isEmpty()) {
            workshop.last.forEach((id, quantity) -> addIngredient(characterId, workshop, id.value(), quantity));
        }
    }

    // ------------------------------------------------------------------ échanges entre joueurs

    @Override
    public synchronized TradeRequest requestTrade(CharacterId characterId, long targetId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        Optional<OnlinePlayer> target = presence.find(new CharacterId(targetId));
        if (player.isEmpty() || target.isEmpty() || targetId == characterId.value()
                || target.get().mapId() != player.get().mapId()
                || !target.get().character().energy().isAlive()) {
            return TradeRequest.UNKNOWN_TARGET;
        }
        CharacterId targetCharacter = target.get().character().id();
        if (activities.containsKey(characterId) || activities.containsKey(targetCharacter)) {
            return TradeRequest.BUSY;
        }
        Trade trade = new Trade(characterId, targetCharacter);
        activities.put(characterId, trade);
        activities.put(targetCharacter, trade);
        GameNotification requested = new ExchangeNotification.TradeRequested(characterId, targetCharacter);
        notifyBoth(trade, requested);
        return TradeRequest.SENT;
    }

    @Override
    public synchronized void acceptTrade(CharacterId characterId) {
        if (activities.get(characterId) instanceof Trade trade && !trade.open
                && trade.target.equals(characterId)) {
            trade.open = true;
            notifyBoth(trade, new ExchangeNotification.TradeOpened());
        }
    }

    @Override
    public synchronized void offerItem(CharacterId characterId, long itemId, int quantity) {
        if (activities.get(characterId) instanceof Storing storing) {
            atomically(List.of(characterId), () -> deposit(characterId, storing, itemId, quantity));
            return;
        }
        if (activities.get(characterId) instanceof Workshop workshop) {
            addIngredient(characterId, workshop, itemId, quantity);
            return;
        }
        if (activities.get(characterId) instanceof PetResurrection table) {
            if (itemId > 0 && quantity > 0) {
                addToResurrection(characterId, table, itemId);
            }
            return;
        }
        if (activities.get(characterId) instanceof Bartering table) {
            inventories.findToHandOver(characterId, inventories.of(characterId), itemId).filter(item -> quantity > 0)
                    .ifPresent(item -> changeBarter(characterId, table, item,
                            table.offer().adding(item.id(), quantity, item.quantity())));
            return;
        }
        if (activities.get(characterId) instanceof KennelDesk desk) {
            if (quantity > 0) {
                bringToKennel(characterId, desk, itemId);
            }
            return;
        }
        openTradeOf(characterId).ifPresent(trade -> {
            ItemId id = new ItemId(itemId);
            Optional<Item> item = inventories.findToHandOver(characterId, inventories.of(characterId), itemId);
            if (item.isEmpty() || quantity <= 0) {
                return;
            }
            TradeOffer offer = trade.offerOf(characterId);
            TradeOffer updated = offer.adding(id, quantity, item.get().quantity());
            if (!updated.equals(offer)) {
                changeOffer(trade, characterId, updated);
                showItem(trade, characterId, item.get(), updated.quantityOf(id));
            }
        });
    }

    @Override
    public synchronized void withdrawItem(CharacterId characterId, long itemId, int quantity) {
        if (activities.get(characterId) instanceof Storing storing) {
            atomically(List.of(characterId), () -> withdraw(characterId, storing, itemId, quantity));
            return;
        }
        if (activities.get(characterId) instanceof Workshop workshop) {
            removeIngredient(characterId, workshop, itemId, quantity);
            return;
        }
        if (activities.get(characterId) instanceof PetResurrection table) {
            if (itemId > 0) {
                removeFromResurrection(characterId, table, itemId);
            }
            return;
        }
        if (activities.get(characterId) instanceof Bartering table) {
            if (itemId > 0 && quantity > 0) {
                inventories.of(characterId).find(new ItemId(itemId))
                        .filter(item -> table.offer().quantityOf(item.id()) > 0)
                        .ifPresent(item -> changeBarter(characterId, table, item,
                                table.offer().removing(item.id(), quantity)));
            }
            return;
        }
        if (activities.get(characterId) instanceof KennelDesk desk) {
            if (quantity > 0) {
                takeBackFromKennel(characterId, desk, itemId);
            }
            return;
        }
        openTradeOf(characterId).ifPresent(trade -> {
            ItemId id = new ItemId(itemId);
            TradeOffer offer = trade.offerOf(characterId);
            Optional<Item> item = inventories.of(characterId).find(id);
            if (offer.quantityOf(id) == 0 || item.isEmpty() || quantity <= 0) {
                return;
            }
            TradeOffer updated = offer.removing(id, quantity);
            changeOffer(trade, characterId, updated);
            showItem(trade, characterId, item.get(), updated.quantityOf(id));
        });
    }

    @Override
    public synchronized void offerKamas(CharacterId characterId, long amount) {
        if (activities.get(characterId) instanceof Storing storing) {
            atomically(List.of(characterId), () -> moveStoredKamas(characterId, storing, amount));
            return;
        }
        if (activities.get(characterId) instanceof KennelDesk desk) {
            payKennel(characterId, desk, amount);
            return;
        }
        openTradeOf(characterId).ifPresent(trade -> {
            long owned = inventories.kamasOf(characterId).map(Kamas::amount).orElse(0L);
            long offered = Math.max(0, Math.min(amount, owned));
            changeOffer(trade, characterId, trade.offerOf(characterId).withKamas(offered));
            notify(characterId, new ExchangeNotification.TradeKamasChanged(true, offered));
            notify(trade.partnerOf(characterId), new ExchangeNotification.TradeKamasChanged(false, offered));
        });
    }

    @Override
    public synchronized void toggleReady(CharacterId characterId) {
        if (activities.get(characterId) instanceof Workshop workshop) {
            if (workshop.loop == null && !workshop.ingredients.items().isEmpty()) {
                if (workshop.quantity > 1) {
                    notify(characterId, new JobNotification.CraftLoopStarted(workshop.quantity));
                    workshop.loop = new CraftLoop(workshop.quantity);
                    craftOnceMore(characterId, workshop);
                } else {
                    craft(characterId, workshop, false);
                }
            }
            return;
        }
        if (activities.get(characterId) instanceof PetResurrection table) {
            resurrect(characterId, table);
            return;
        }
        if (activities.get(characterId) instanceof Bartering table) {
            barter(characterId, table);
            return;
        }
        if (activities.get(characterId) instanceof KennelDesk desk) {
            concludeKennel(characterId, desk);
            return;
        }
        openTradeOf(characterId).ifPresent(trade -> {
            boolean ready = !trade.isReady(characterId);
            trade.setReady(characterId, ready);
            notifyBoth(trade, new ExchangeNotification.TradeReadinessChanged(characterId, ready));
            if (trade.initiatorReady && trade.targetReady) {
                conclude(trade);
            }
        });
    }

    @Override
    public synchronized void leave(CharacterId characterId) {
        Activity activity = activities.remove(characterId);
        notify(characterId, new ExchangeNotification.ExchangeClosed(false));
        if (activity != null) {
            activity.partner(characterId).ifPresent(partner -> {
                activities.remove(partner);
                notify(partner, new ExchangeNotification.ExchangeClosed(false));
            });
        }
    }

    private Optional<Trade> openTradeOf(CharacterId characterId) {
        return activities.get(characterId) instanceof Trade trade && trade.open ? Optional.of(trade) : Optional.empty();
    }

    /** Toute modification de la table annule les validations : chacun doit revoir ce qu'il reçoit. */
    private void changeOffer(Trade trade, CharacterId owner, TradeOffer offer) {
        trade.setOffer(owner, offer);
        for (CharacterId side : List.of(trade.initiator, trade.target)) {
            if (trade.isReady(side)) {
                trade.setReady(side, false);
                notifyBoth(trade, new ExchangeNotification.TradeReadinessChanged(side, false));
            }
        }
    }

    private void showItem(Trade trade, CharacterId owner, Item item, int quantity) {
        notify(owner, new ExchangeNotification.TradeItemChanged(true, item, quantity));
        notify(trade.partnerOf(owner), new ExchangeNotification.TradeItemChanged(false, item, quantity));
    }

    /**
     * Les deux ont validé : si chacun possède encore ce qu'il propose, les objets et les kamas changent de
     * main ; sinon l'échange est annulé.
     */
    private void conclude(Trade trade) {
        activities.remove(trade.initiator);
        activities.remove(trade.target);
        Inventory initiatorItems = inventories.of(trade.initiator);
        Inventory targetItems = inventories.of(trade.target);
        Optional<Kamas> initiatorKamas = inventories.kamasOf(trade.initiator);
        Optional<Kamas> targetKamas = inventories.kamasOf(trade.target);
        if (initiatorKamas.isEmpty() || targetKamas.isEmpty()
                || !trade.initiatorOffer.isCoveredBy(initiatorItems, initiatorKamas.get())
                || !trade.targetOffer.isCoveredBy(targetItems, targetKamas.get())) {
            notifyBoth(trade, new ExchangeNotification.ExchangeClosed(false));
            return;
        }
        boolean concluded = false;
        try {
            atomically(List.of(trade.initiator, trade.target), () -> {
                List<Item> toTarget = handOver(trade.initiator, initiatorItems, trade.initiatorOffer);
                List<Item> toInitiator = handOver(trade.target, targetItems, trade.targetOffer);
                receive(trade.target, toTarget);
                receive(trade.initiator, toInitiator);
                long initiatorBalance = trade.targetOffer.kamas() - trade.initiatorOffer.kamas();
                if (initiatorBalance != 0) {
                    inventories.setKamas(trade.initiator, shift(initiatorKamas.get(), initiatorBalance));
                    inventories.setKamas(trade.target, shift(targetKamas.get(), -initiatorBalance));
                }
            });
            concluded = true;
        } finally {
            notifyBoth(trade, new ExchangeNotification.ExchangeClosed(concluded));
        }
    }

    /**
     * Enregistre tout ou rien. Les kamas des joueurs en jeu sont aussi gardés en mémoire : en cas d'erreur, ils
     * reviennent à ce que dit la sauvegarde.
     */
    void atomically(List<CharacterId> involved, Runnable action) {
        Map<CharacterId, Kamas> before = new HashMap<>();
        involved.forEach(id -> inventories.kamasOf(id).ifPresent(kamas -> before.put(id, kamas)));
        try {
            unitOfWork.run(action);
        } catch (RuntimeException failure) {
            before.forEach((id, kamas) -> presence.find(id).ifPresent(player ->
                    presence.place(player.withCharacter(player.character().withKamas(kamas)))));
            throw failure;
        }
    }

    /** Retire du sac ce qui est donné ; renvoie les exemplaires donnés, avec leurs effets. */
    List<Item> handOver(CharacterId giver, Inventory inventory, TradeOffer offer) {
        List<Item> given = new ArrayList<>();
        List<InventoryChange> changes = new ArrayList<>();
        offer.items().forEach((id, quantity) -> {
            Item item = inventory.find(id).orElseThrow();
            given.add(new Item(item.id(), item.template(), quantity, Optional.empty(), item.effects()));
            changes.addAll(inventory.remove(id, quantity).orElseThrow());
        });
        inventories.apply(giver, inventory, changes);
        return given;
    }

    /** Range les objets reçus un par un : deux objets peuvent rejoindre la même pile. */
    void receive(CharacterId receiver, List<Item> items) {
        for (Item item : items) {
            Inventory inventory = inventories.of(receiver);
            inventories.apply(receiver, inventory, inventory.add(item.template(), item.quantity(), item.effects()));
        }
    }

    private static Kamas shift(Kamas kamas, long delta) {
        return delta >= 0 ? kamas.plus(delta) : kamas.minus(-delta);
    }

    private void notifyBoth(Trade trade, GameNotification notification) {
        notify(trade.initiator, notification);
        notify(trade.target, notification);
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }

    /** Ce qu'un joueur est en train de faire. */
    sealed interface Activity permits Shopping, Trade, Storing, Workshop, PetResurrection, Bartering, KennelDesk,
            AuctionVisit,
            ShopKeeping, MerchantVisit, JointCraft, CrafterBook, MountLoading, TaxCollection {

        /** L'autre joueur, dont l'activité se ferme avec celle-ci. */
        default Optional<CharacterId> partner(CharacterId side) {
            return Optional.empty();
        }
    }

    /** Table où un PNJ ramène un familier à la vie : ce que le joueur y a posé. */
    private static final class PetResurrection implements Activity {

        private final int powderTemplateId;
        private Optional<Item> ghost = Optional.empty();
        private Optional<Item> powder = Optional.empty();

        private PetResurrection(int powderTemplateId) {
            this.powderTemplateId = powderTemplateId;
        }
    }

    /** Fenêtre de fabrication d'un atelier : les ingrédients posés, et ceux de la dernière recette. */
    private static final class Workshop implements Activity {

        private final int skillId;
        private final int slots;
        private TradeOffer ingredients = TradeOffer.EMPTY;
        private Map<ItemId, Integer> last = Map.of();
        private int quantity = 1;
        /** Les recettes en train d'être refaites ; nul en dehors. */
        private CraftLoop loop;

        private Workshop(int skillId, int slots) {
            this.skillId = skillId;
            this.slots = slots;
        }
    }

    /** Coffre ouvert : celui de son compte en banque, ou celui d'une maison. */
    record Storing(Vault vault) implements Activity {
    }

    /** Étal d'un PNJ ouvert. */
    private record Shopping(List<ShopOpening.Offer> offered) implements Activity {
    }

    /** Échange proposé, puis ouvert une fois accepté ; partagé par les deux joueurs. */
    private static final class Trade implements Activity {

        private final CharacterId initiator;
        private final CharacterId target;
        private boolean open;
        private TradeOffer initiatorOffer = TradeOffer.EMPTY;
        private TradeOffer targetOffer = TradeOffer.EMPTY;
        private boolean initiatorReady;
        private boolean targetReady;

        private Trade(CharacterId initiator, CharacterId target) {
            this.initiator = initiator;
            this.target = target;
        }

        @Override
        public Optional<CharacterId> partner(CharacterId side) {
            return Optional.of(partnerOf(side));
        }

        private CharacterId partnerOf(CharacterId side) {
            return side.equals(initiator) ? target : initiator;
        }

        private TradeOffer offerOf(CharacterId side) {
            return side.equals(initiator) ? initiatorOffer : targetOffer;
        }

        private void setOffer(CharacterId side, TradeOffer offer) {
            if (side.equals(initiator)) {
                initiatorOffer = offer;
            } else {
                targetOffer = offer;
            }
        }

        private boolean isReady(CharacterId side) {
            return side.equals(initiator) ? initiatorReady : targetReady;
        }

        private void setReady(CharacterId side, boolean ready) {
            if (side.equals(initiator)) {
                initiatorReady = ready;
            } else {
                targetReady = ready;
            }
        }
    }
}
