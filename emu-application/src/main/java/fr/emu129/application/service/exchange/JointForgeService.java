package fr.emu129.application.service.exchange;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import fr.emu129.application.port.in.exchange.JointForgeUseCase;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.JointCraftEvent;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.exchange.TradeOffer;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;

/** La forgemagie à deux ; elle partage le verrou de {@link ExchangeService}, comme {@link JointCraftService}. */
public final class JointForgeService implements JointForgeUseCase {

    private final ExchangeService exchanges;
    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final Workshops workshops;
    private final FightScheduler scheduler;
    private final JointCraftRoom room;

    public JointForgeService(ExchangeService exchanges, PresenceRegistry presence, Inventories inventories,
                             Workshops workshops, FightScheduler scheduler) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.workshops = Objects.requireNonNull(workshops, "workshops");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.room = new JointCraftRoom(exchanges, presence, inventories);
    }

    /** Une forgemagie à deux déjà ouverte, avec son établi. */
    private record Forge(JointCraft craft, ForgeBench bench) {

        private TradeOffer bag() {
            return craft.ingredientsOf(craft.client());
        }

        private void setBag(TradeOffer bag) {
            craft.setIngredients(craft.client(), bag);
        }

        /** Vrai quand l'artisan peut toucher à l'établi : le sac est validé et aucune série n'est en cours. */
        private boolean isWorkable() {
            return bench.isLocked() && craft.loop() == null;
        }
    }

    private Optional<Forge> forgeOf(CharacterId characterId) {
        return exchanges.activityOf(characterId, JointCraft.class).filter(JointCraft::isOpen)
                .flatMap(craft -> craft.bench().map(bench -> new Forge(craft, bench)));
    }

    private Optional<Forge> forgeOfCrafter(CharacterId characterId) {
        return forgeOf(characterId).filter(forge -> forge.craft().crafter().equals(characterId));
    }

    private Optional<Forge> forgeOfClient(CharacterId characterId) {
        return forgeOf(characterId).filter(forge -> forge.craft().client().equals(characterId));
    }

    @Override
    public void changeBag(CharacterId characterId, long itemId, int quantity, boolean added) {
        synchronized (exchanges) {
            forgeOfClient(characterId).filter(forge -> !forge.bench().isLocked()).ifPresent(forge -> {
                TradeOffer bag = forge.bag();
                TradeOffer updated = added
                        ? inventories.findToHandOver(characterId, inventories.of(characterId), itemId)
                                .filter(item -> workshops.canForgeWith(forge.craft().skillId(), item.template()))
                                .map(item -> bag.adding(item.id(), quantity, item.quantity())).orElse(bag)
                        : itemId <= 0 ? bag : bag.removing(new ItemId(itemId), quantity);
                if (!updated.equals(bag)) {
                    forge.setBag(updated);
                    show(forge);
                }
            });
        }
    }

    @Override
    public void lockBag(CharacterId characterId, boolean locked) {
        synchronized (exchanges) {
            (locked ? forgeOfClient(characterId) : forgeOf(characterId))
                    .filter(forge -> forge.bench().isLocked() != locked).ifPresent(forge -> {
                        if (forge.craft().loop() != null) {
                            endLoop(forge, GameNotification.CraftLoopEnd.INTERRUPTED);
                        }
                        forge.bench().setLocked(locked);
                        show(forge);
                    });
        }
    }

    @Override
    public void moveOnBench(CharacterId characterId, long itemId, int quantity, boolean placed) {
        if (itemId <= 0 || quantity <= 0) {
            return;
        }
        synchronized (exchanges) {
            forgeOfCrafter(characterId).filter(Forge::isWorkable).ifPresent(forge -> {
                ItemId id = new ItemId(itemId);
                if (placed) {
                    place(forge, id, quantity);
                } else if (id.equals(forge.bench().item())) {
                    forge.bench().placeItem(null);
                } else if (id.equals(forge.bench().rune())) {
                    forge.bench().placeRunes(id, forge.bench().runes() - quantity);
                }
                show(forge);
            });
        }
    }

    /** Une rune d'une autre sorte remplace celles qui étaient posées. */
    private void place(Forge forge, ItemId id, int quantity) {
        int available = forge.bag().quantityOf(id);
        Optional<Item> item = inventories.of(forge.craft().client()).find(id).filter(found -> available > 0);
        if (item.isEmpty()) {
            return;
        }
        ForgeBench bench = forge.bench();
        if (workshops.isForgeable(forge.craft().skillId(), item.get().template())) {
            bench.placeItem(id);
        } else {
            int already = id.equals(bench.rune()) ? bench.runes() : 0;
            bench.placeRunes(id, (int) Math.min((long) already + quantity, available));
        }
    }

    @Override
    public void forgeOnce(CharacterId characterId) {
        synchronized (exchanges) {
            forgeOfCrafter(characterId).filter(Forge::isWorkable).filter(forge -> forge.bench().isReady())
                    .ifPresent(this::forge);
        }
    }

    @Override
    public void forgeAll(CharacterId characterId, boolean started) {
        synchronized (exchanges) {
            Optional<Forge> found = forgeOfCrafter(characterId);
            if (!started) {
                found.filter(forge -> forge.craft().loop() != null)
                        .ifPresent(forge -> endLoop(forge, GameNotification.CraftLoopEnd.INTERRUPTED));
                return;
            }
            found.filter(Forge::isWorkable).filter(forge -> forge.bench().isReady()).ifPresent(forge -> {
                CraftLoop loop = new CraftLoop(forge.bench().runes());
                forge.craft().setLoop(loop);
                room.notifyBoth(forge.craft(), new GameNotification.CraftLoopStarted(loop.total()));
                forgeOnceMore(forge);
            });
        }
    }

    /** Une rune de la série, puis la suivante un peu plus tard. */
    private void forgeOnceMore(Forge forge) {
        JointCraft craft = forge.craft();
        CraftLoop loop = craft.loop();
        Workshops.Outcome outcome = forge(forge);
        if (!(outcome instanceof Workshops.Outcome.Forged)) {
            endLoop(forge, outcome instanceof Workshops.Outcome.NoRecipe ? GameNotification.CraftLoopEnd.NO_RECIPE
                    : GameNotification.CraftLoopEnd.OUT_OF_INGREDIENTS);
            return;
        }
        room.notifyBoth(craft, new GameNotification.CraftLoopProgressed(loop.next(), loop.total()));
        if (loop.isOver()) {
            endLoop(forge, GameNotification.CraftLoopEnd.DONE);
            return;
        }
        scheduler.schedule(ExchangeService.FORGE_INTERVAL, () -> {
            synchronized (exchanges) {
                if (craft.loop() == loop && room.isStillShared(craft)) {
                    forgeOnceMore(forge);
                }
            }
        });
    }

    private void endLoop(Forge forge, GameNotification.CraftLoopEnd end) {
        forge.craft().setLoop(null);
        room.notifyBoth(forge.craft(), new GameNotification.CraftLoopEnded(end));
    }

    /** Une tentative et le paiement ont lieu ensemble, ou pas du tout. */
    private Workshops.Outcome forge(Forge forge) {
        JointCraft craft = forge.craft();
        PlayerCharacter crafter = presence.find(craft.crafter()).orElseThrow().character();
        PlayerCharacter client = presence.find(craft.client()).orElseThrow().character();
        AtomicReference<Workshops.Outcome> done = new AtomicReference<>(new Workshops.Outcome.MissingIngredients());
        if (room.stillOwns(craft, client.id())) {
            exchanges.atomically(List.of(crafter.id(), client.id()), () -> {
                done.set(workshops.craft(new Workshops.Order(crafter, craft.skillId(),
                        Map.of(client.id(), forge.bench().ingredients()), client.id(), craft.isSigned())));
                if (done.get() instanceof Workshops.Outcome.Forged) {
                    room.pay(craft, CraftPayment.ALWAYS);
                }
            });
        }
        if (done.get() instanceof Workshops.Outcome.Forged forged) {
            forge.setBag(forge.bench().replaceItem(forge.bag(), forged.item().id(), forged.item().quantity()));
            settle(craft);
        }
        room.report(craft, new JointCraftRoom.Worked(done.get(), crafter, client));
        show(forge);
        return done.get();
    }

    /** Le paiement n'est dû qu'une fois, et l'artisan ne signe plus quand il n'a plus de rune de signature. */
    private void settle(JointCraft craft) {
        if (craft.payment(CraftPayment.ALWAYS).kamas() > 0) {
            craft.setPayment(CraftPayment.ALWAYS, TradeOffer.EMPTY);
            room.tellBoth(craft, new JointCraftEvent.PaymentKamasChanged(CraftPayment.ALWAYS, 0));
        }
        if (craft.isSigned() && !workshops.hasSignatureRune(craft.crafter())) {
            craft.setSigned(false);
            room.tellBoth(craft, new JointCraftEvent.SignatureChanged(false));
        }
    }

    /** Les deux joueurs voient le sac et l'établi. */
    private void show(Forge forge) {
        Inventory inventory = inventories.of(forge.craft().client());
        List<JointCraftEvent.BagItem> bag = forge.bag().items().entrySet().stream()
                .flatMap(entry -> inventory.find(entry.getKey())
                        .map(item -> new JointCraftEvent.BagItem(item, entry.getValue())).stream()).toList();
        ForgeBench bench = forge.bench();
        room.tellBoth(forge.craft(), new JointCraftEvent.ForgeChanged(bench.isLocked(), bag,
                Optional.ofNullable(bench.item()), Optional.ofNullable(bench.rune()), bench.runes()));
    }
}
