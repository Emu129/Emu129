package fr.emu129.application.service.event;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.EventRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.calendar.LuckyMask;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;

/** Les masques d'événement, posés sur une coiffe : ils attirent des cadeaux et s'usent à chaque combat. */
public final class LuckyMasks {

    private final WorldEvents events;
    private final Map<Integer, LuckyMask> masks;
    private final Inventories inventories;
    private final Gifts gifts;
    private final PresenceRegistry presence;
    private final RandomGenerator random;

    public LuckyMasks(WorldEvents events, EventRepository repository, Inventories inventories, Gifts gifts,
                      PresenceRegistry presence, RandomGenerator random) {
        this.events = Objects.requireNonNull(events, "events");
        this.masks = repository.findMasks().stream()
                .collect(Collectors.toUnmodifiableMap(LuckyMask::templateId, Function.identity()));
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Un joueur a vaincu des monstres : son masque attire peut-être un cadeau. */
    public void defeated(CharacterId winner, Map<Integer, Integer> species) {
        inventories.of(winner).items().stream().filter(Item::isEquipped).map(Item::appearance)
                .flatMapToInt(OptionalInt::stream).mapToObj(masks::get).filter(Objects::nonNull)
                .filter(mask -> events.isRunning(mask.event()) && random.nextInt(mask.oneIn()) == 0).findFirst()
                .ifPresent(mask -> gifts.giveItem(winner, mask.giftTemplateId(), 1, false).ifPresent(gift ->
                        tell(winner, "Votre masque a attiré un présent : " + gift.name() + ".")));
    }

    /** Le joueur a fini un combat, hors défi : son masque s'use, et finit par se désagréger. */
    public void fightFought(CharacterId owner) {
        Inventory inventory = inventories.of(owner);
        List<InventoryChange> worn = inventory.wearCosmetics();
        if (worn.isEmpty()) {
            return;
        }
        Inventory after = inventories.apply(owner, inventory, worn);
        worn.stream().map(InventoryChange.EffectsChanged.class::cast)
                .filter(change -> after.find(change.itemId()).filter(item -> item.appearance().isEmpty()).isPresent())
                .forEach(change -> tell(owner, "Trop usé, votre masque se désagrège."));
    }

    private void tell(CharacterId id, String text) {
        presence.find(id).ifPresent(player -> player.connection().notify(new ChatNotification.Information(text)));
    }
}
