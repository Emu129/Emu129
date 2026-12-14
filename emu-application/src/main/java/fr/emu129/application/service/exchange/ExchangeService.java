package fr.emu129.application.service.exchange;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.exchange.ShopOpening;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.exchange.TradeOffer;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.npc.Npc;

/**
 * Étals des PNJ marchands et échanges entre joueurs. Deux joueurs agissent depuis deux connexions, donc
 * deux fils d'exécution : tout passe par un seul verrou, ce qui suffit pour un serveur local.
 */
public final class ExchangeService implements ExchangeUseCase {

    /** Au-delà, une commande est sûrement une erreur ou une triche. */
    static final int MAX_QUANTITY = 100_000;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final RandomGenerator random;
    private final Map<CharacterId, Activity> activities = new HashMap<>();

    public ExchangeService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                           ItemTemplateRepository templates, Inventories inventories, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.random = Objects.requireNonNull(random, "random");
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
        Optional<Npc> npc = maps.findById(player.get().mapId())
                .map(populations::of)
                .flatMap(population -> population.npcs().stream()
                        .filter(found -> found.actorId() == npcActorId)
                        .findFirst());
        if (npc.isEmpty()) {
            return new ShopOpening.Refused("no NPC " + npcActorId + " on map " + player.get().mapId());
        }
        List<ItemTemplate> offered = templates.findSoldBy(npc.get().template().id());
        if (offered.isEmpty()) {
            return new ShopOpening.Refused("NPC " + npc.get().template().id() + " sells nothing");
        }
        activities.put(characterId, new Shopping(offered));
        return new ShopOpening.Opened(npcActorId, offered);
    }

    @Override
    public synchronized boolean buy(CharacterId characterId, int templateId, int quantity) {
        if (!(activities.get(characterId) instanceof Shopping shopping) || quantity <= 0 || quantity > MAX_QUANTITY) {
            return false;
        }
        Optional<ItemTemplate> template = shopping.offered().stream()
                .filter(offered -> offered.id() == templateId)
                .findFirst();
        Optional<Kamas> kamas = inventories.kamasOf(characterId);
        if (template.isEmpty() || kamas.isEmpty()) {
            return false;
        }
        long cost = (long) template.get().price() * quantity;
        if (kamas.get().amount() < cost) {
            return false;
        }
        inventories.setKamas(characterId, kamas.get().minus(cost));
        Inventory inventory = inventories.of(characterId);
        inventories.apply(characterId, inventory,
                inventory.add(template.get(), quantity, template.get().roll(random)));
        return true;
    }

    @Override
    public synchronized boolean sell(CharacterId characterId, long itemId, int quantity) {
        if (!(activities.get(characterId) instanceof Shopping) || itemId <= 0 || quantity <= 0) {
            return false;
        }
        Inventory inventory = inventories.of(characterId);
        Optional<Item> item = inventory.find(new ItemId(itemId)).filter(found -> !found.isEquipped());
        Optional<Kamas> kamas = inventories.kamasOf(characterId);
        if (item.isEmpty() || kamas.isEmpty()) {
            return false;
        }
        int sold = Math.min(quantity, item.get().quantity());
        Optional<List<InventoryChange>> changes = inventory.remove(item.get().id(), sold);
        if (changes.isEmpty()) {
            return false;
        }
        inventories.apply(characterId, inventory, changes.get());
        inventories.setKamas(characterId, kamas.get().plus(item.get().template().resalePrice(sold)));
        return true;
    }

    // ------------------------------------------------------------------ échanges entre joueurs

    @Override
    public synchronized TradeRequest requestTrade(CharacterId characterId, long targetId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        Optional<OnlinePlayer> target = presence.find(new CharacterId(targetId));
        if (player.isEmpty() || target.isEmpty() || targetId == characterId.value()
                || target.get().mapId() != player.get().mapId()) {
            return TradeRequest.UNKNOWN_TARGET;
        }
        CharacterId targetCharacter = target.get().character().id();
        if (activities.containsKey(characterId) || activities.containsKey(targetCharacter)) {
            return TradeRequest.BUSY;
        }
        Trade trade = new Trade(characterId, targetCharacter);
        activities.put(characterId, trade);
        activities.put(targetCharacter, trade);
        GameNotification requested = new GameNotification.TradeRequested(characterId, targetCharacter);
        notifyBoth(trade, requested);
        return TradeRequest.SENT;
    }

    @Override
    public synchronized void acceptTrade(CharacterId characterId) {
        if (activities.get(characterId) instanceof Trade trade && !trade.open
                && trade.target.equals(characterId)) {
            trade.open = true;
            notifyBoth(trade, new GameNotification.TradeOpened());
        }
    }

    @Override
    public synchronized void offerItem(CharacterId characterId, long itemId, int quantity) {
        openTradeOf(characterId).ifPresent(trade -> {
            ItemId id = new ItemId(itemId);
            Optional<Item> item = inventories.of(characterId).find(id).filter(found -> !found.isEquipped());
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
        openTradeOf(characterId).ifPresent(trade -> {
            long owned = inventories.kamasOf(characterId).map(Kamas::amount).orElse(0L);
            long offered = Math.max(0, Math.min(amount, owned));
            changeOffer(trade, characterId, trade.offerOf(characterId).withKamas(offered));
            notify(characterId, new GameNotification.TradeKamasChanged(true, offered));
            notify(trade.partnerOf(characterId), new GameNotification.TradeKamasChanged(false, offered));
        });
    }

    @Override
    public synchronized void toggleReady(CharacterId characterId) {
        openTradeOf(characterId).ifPresent(trade -> {
            boolean ready = !trade.isReady(characterId);
            trade.setReady(characterId, ready);
            notifyBoth(trade, new GameNotification.TradeReadinessChanged(characterId, ready));
            if (trade.initiatorReady && trade.targetReady) {
                conclude(trade);
            }
        });
    }

    @Override
    public synchronized void leave(CharacterId characterId) {
        Activity activity = activities.remove(characterId);
        notify(characterId, new GameNotification.ExchangeClosed(false));
        if (activity instanceof Trade trade) {
            CharacterId partner = trade.partnerOf(characterId);
            activities.remove(partner);
            notify(partner, new GameNotification.ExchangeClosed(false));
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
                notifyBoth(trade, new GameNotification.TradeReadinessChanged(side, false));
            }
        }
    }

    private void showItem(Trade trade, CharacterId owner, Item item, int quantity) {
        notify(owner, new GameNotification.TradeItemChanged(true, item, quantity));
        notify(trade.partnerOf(owner), new GameNotification.TradeItemChanged(false, item, quantity));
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
            notifyBoth(trade, new GameNotification.ExchangeClosed(false));
            return;
        }
        List<Item> toTarget = handOver(trade.initiator, initiatorItems, trade.initiatorOffer);
        List<Item> toInitiator = handOver(trade.target, targetItems, trade.targetOffer);
        receive(trade.target, toTarget);
        receive(trade.initiator, toInitiator);
        long initiatorBalance = trade.targetOffer.kamas() - trade.initiatorOffer.kamas();
        if (initiatorBalance != 0) {
            inventories.setKamas(trade.initiator, shift(initiatorKamas.get(), initiatorBalance));
            inventories.setKamas(trade.target, shift(targetKamas.get(), -initiatorBalance));
        }
        notifyBoth(trade, new GameNotification.ExchangeClosed(true));
    }

    /** Retire du sac ce qui est donné ; renvoie les exemplaires donnés, avec leurs effets. */
    private List<Item> handOver(CharacterId giver, Inventory inventory, TradeOffer offer) {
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
    private void receive(CharacterId receiver, List<Item> items) {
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
    private sealed interface Activity permits Shopping, Trade {
    }

    /** Étal d'un PNJ ouvert. */
    private record Shopping(List<ItemTemplate> offered) implements Activity {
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
