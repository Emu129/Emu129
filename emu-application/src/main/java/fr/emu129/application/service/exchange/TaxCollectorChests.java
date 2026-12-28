package fr.emu129.application.service.exchange;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.guild.TaxCollectorGoods;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TaxCollectorRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Ce que gardent les percepteurs. Comme les marchands, il partage le verrou et les règles d'exclusion de
 * {@link ExchangeService} : un percepteur n'est relevé que par un joueur à la fois, et jamais pendant un combat.
 */
public final class TaxCollectorChests {

    private final ExchangeService exchanges;
    private final PresenceRegistry presence;
    private final TaxCollectorRepository collectors;
    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final RandomGenerator random;
    /** Percepteurs attaqués : leur récolte ne bouge plus. */
    private final Set<TaxCollectorId> sealed = new HashSet<>();

    /**
     * Une collecte terminée.
     *
     * @param emptied le joueur a pris quelque chose, ou il n'y avait rien à prendre : le percepteur a fini son travail
     */
    public record Collection(TaxCollectorId collectorId, boolean emptied, Map<Integer, Integer> items, long kamas) {
        public Collection {
            items = Map.copyOf(items);
        }
    }

    public TaxCollectorChests(ExchangeService exchanges, PresenceRegistry presence, TaxCollectorRepository collectors,
                              ItemTemplateRepository templates, Inventories inventories, RandomGenerator random) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.collectors = Objects.requireNonNull(collectors, "collectors");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.random = Objects.requireNonNull(random, "random");
    }

    public boolean isBusy(CharacterId characterId) {
        synchronized (exchanges) {
            return exchanges.isBusy(characterId);
        }
    }

    /** Le joueur paie, et l'action est enregistrée en même temps ; faux s'il n'a pas assez. */
    public boolean pay(CharacterId characterId, long cost, Runnable action) {
        synchronized (exchanges) {
            Optional<Kamas> kamas = inventories.kamasOf(characterId).filter(purse -> purse.amount() >= cost);
            kamas.ifPresent(purse -> exchanges.atomically(List.of(characterId), () -> {
                inventories.setKamas(characterId, purse.minus(cost));
                action.run();
            }));
            return kamas.isPresent();
        }
    }

    // ------------------------------------------------------------------ combats

    /** Il est attaqué. @return faux si un joueur relève sa collecte, ou s'il l'est déjà */
    public boolean seal(TaxCollectorId id) {
        synchronized (exchanges) {
            return !isBeingCollected(id) && sealed.add(id);
        }
    }

    public void unseal(TaxCollectorId id) {
        synchronized (exchanges) {
            sealed.remove(id);
        }
    }

    public boolean isSealed(TaxCollectorId id) {
        synchronized (exchanges) {
            return sealed.contains(id);
        }
    }

    public boolean isBeingCollected(TaxCollectorId id) {
        synchronized (exchanges) {
            return exchanges.occupiedWith(TaxCollection.class).values().stream()
                    .anyMatch(collection -> collection.collectorId().equals(id));
        }
    }

    /**
     * Range ce que rapporte un combat, dans la limite de ses pods.
     *
     * @return ce qu'il a vraiment gardé ; vide s'il est attaqué ou relevé
     */
    public Optional<FightRewards.Reward> store(TaxCollectorId id, FightRewards.Reward gained, int maxPods) {
        synchronized (exchanges) {
            Optional<TaxCollector> found = sealed.contains(id) || isBeingCollected(id) ? Optional.empty()
                    : collectors.find(id);
            return found.map(collector -> {
                Map<Integer, Integer> kept = new HashMap<>();
                exchanges.atomically(List.of(), () -> {
                    gained.items().forEach((templateId, quantity) -> {
                        int stored = storeItem(id, templateId, quantity, maxPods);
                        if (stored > 0) {
                            kept.put(templateId, stored);
                        }
                    });
                    collectors.updateGains(id, collector.experience() + gained.experience(),
                            collector.kamas() + gained.kamas());
                });
                return new FightRewards.Reward(gained.experience(), gained.kamas(), kept);
            });
        }
    }

    private int storeItem(TaxCollectorId id, int templateId, int quantity, int maxPods) {
        Optional<ItemTemplate> template = templates.findById(templateId);
        if (template.isEmpty()) {
            return 0;
        }
        Inventory inventory = collectors.itemsOf(id);
        int free = Math.max(0, maxPods - inventory.usedPods());
        int stored = template.get().weight() <= 0 ? quantity : Math.min(quantity, free / template.get().weight());
        if (stored > 0) {
            List<ItemEffect> effects = template.get().roll(random);
            apply(id, inventory.add(template.get(), stored, effects));
        }
        return stored;
    }

    private void apply(TaxCollectorId id, List<InventoryChange> changes) {
        for (InventoryChange change : changes) {
            switch (change) {
                case InventoryChange.Created created -> collectors.addItem(id, created.draft());
                case InventoryChange.QuantityChanged changed ->
                        collectors.updateItemQuantity(changed.itemId(), changed.quantity());
                case InventoryChange.Deleted deleted -> collectors.removeItem(deleted.itemId());
                case InventoryChange.Moved moved ->
                        throw new IllegalStateException("A tax collector wears nothing");
                case InventoryChange.EffectsChanged changed ->
                        throw new IllegalStateException("Items do not change on a tax collector");
            }
        }
    }

    // ------------------------------------------------------------------ relever la collecte

    /** Le joueur ouvre sa récolte ; vide s'il est occupé, ou si le percepteur l'est. */
    public Optional<TaxCollectorGoods> open(CharacterId characterId, TaxCollectorId id) {
        synchronized (exchanges) {
            Optional<TaxCollector> collector = exchanges.isBusy(characterId) || sealed.contains(id)
                    || isBeingCollected(id) ? Optional.empty() : collectors.find(id);
            return collector.map(found -> {
                exchanges.begin(characterId, new TaxCollection(id));
                return new TaxCollectorGoods(collectors.itemsOf(id).items(), found.kamas());
            });
        }
    }

    /** @return faux s'il ne relève pas de collecte */
    public boolean withdrawItem(CharacterId characterId, long itemId, int quantity) {
        synchronized (exchanges) {
            Optional<TaxCollection> collection = exchanges.activityOf(characterId, TaxCollection.class);
            collection.ifPresent(open -> {
                Inventory goods = collectors.itemsOf(open.collectorId());
                Optional<Item> item = itemId <= 0 || quantity <= 0 ? Optional.empty() : goods.find(new ItemId(itemId));
                item.ifPresent(found -> handOver(characterId, open, goods, found,
                        Math.min(quantity, found.quantity())));
            });
            return collection.isPresent();
        }
    }

    private void handOver(CharacterId characterId, TaxCollection collection, Inventory goods, Item item, int quantity) {
        exchanges.atomically(List.of(characterId), () -> {
            apply(collection.collectorId(), goods.remove(item.id(), quantity).orElseThrow());
            receive(characterId, item, quantity);
        });
        collection.take(item.template().id(), quantity);
        int left = item.quantity() - quantity;
        notify(characterId, left == 0 ? new ExchangeNotification.BankItemRemoved(item.id())
                : new ExchangeNotification.BankItemChanged(new Item(item.id(), item.template(), left, Optional.empty(),
                        item.effects())));
    }

    private void receive(CharacterId characterId, Item item, int quantity) {
        Inventory inventory = inventories.of(characterId);
        inventories.apply(characterId, inventory, inventory.add(item.template(), quantity, item.effects()));
    }

    /** @return faux s'il ne relève pas de collecte */
    public boolean withdrawKamas(CharacterId characterId, long amount) {
        synchronized (exchanges) {
            Optional<TaxCollection> collection = exchanges.activityOf(characterId, TaxCollection.class);
            collection.ifPresent(open -> collectors.find(open.collectorId()).ifPresent(collector -> {
                long taken = Math.min(amount, collector.kamas());
                if (taken <= 0) {
                    return;
                }
                exchanges.atomically(List.of(characterId), () -> {
                    collectors.updateGains(collector.id(), collector.experience(), collector.kamas() - taken);
                    inventories.giveKamas(characterId, taken);
                });
                open.takeKamas(taken);
                notify(characterId, new ExchangeNotification.BankKamasChanged(collector.kamas() - taken));
            }));
            return collection.isPresent();
        }
    }

    /** Il referme la fenêtre ; vide s'il ne relevait pas de collecte. */
    public Optional<Collection> close(CharacterId characterId) {
        synchronized (exchanges) {
            return exchanges.activityOf(characterId, TaxCollection.class).map(collection -> {
                exchanges.leave(characterId);
                TaxCollectorId id = collection.collectorId();
                boolean nothingLeft = collectors.find(id).filter(collector -> collector.kamas() > 0).isEmpty()
                        && collectors.itemsOf(id).items().isEmpty();
                boolean emptied = collection.tookSomething() || nothingLeft;
                if (emptied) {
                    sealed.add(id);
                }
                return new Collection(id, emptied, collection.takenItems(), collection.takenKamas());
            });
        }
    }

    /**
     * Partage sa récolte entre ces joueurs, puis il disparaît de la sauvegarde. Les piles d'objets vont à chacun son
     * tour.
     *
     * @return ce que chacun reçoit, sans l'expérience
     */
    public Map<CharacterId, FightRewards.Reward> share(TaxCollectorId id, List<CharacterId> receivers) {
        synchronized (exchanges) {
            Map<CharacterId, FightRewards.Reward> rewards = new HashMap<>();
            Optional<TaxCollector> collector = collectors.find(id);
            if (collector.isEmpty()) {
                return rewards;
            }
            Map<CharacterId, Map<Integer, Integer>> won = new HashMap<>();
            receivers.forEach(receiver -> won.put(receiver, new HashMap<>()));
            Map<CharacterId, Long> kamas = split(collector.get().kamas(), receivers);
            exchanges.atomically(receivers, () -> {
                List<Item> items = receivers.isEmpty() ? List.of() : collectors.itemsOf(id).items();
                for (int i = 0; i < items.size(); i++) {
                    CharacterId receiver = receivers.get(i % receivers.size());
                    receive(receiver, items.get(i), items.get(i).quantity());
                    won.get(receiver).merge(items.get(i).template().id(), items.get(i).quantity(), Integer::sum);
                }
                kamas.forEach((receiver, amount) -> {
                    if (amount > 0) {
                        inventories.giveKamas(receiver, amount);
                    }
                });
                collectors.remove(id);
            });
            won.forEach((receiver, items) ->
                    rewards.put(receiver, new FightRewards.Reward(0, kamas.get(receiver), items)));
            return rewards;
        }
    }

    /** Des parts égales ; le premier garde ce qui ne se divise pas. */
    private static Map<CharacterId, Long> split(long amount, List<CharacterId> receivers) {
        Map<CharacterId, Long> shares = new HashMap<>();
        for (CharacterId receiver : receivers) {
            shares.put(receiver, amount / receivers.size() + (shares.isEmpty() ? amount % receivers.size() : 0));
        }
        return shares;
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }
}
