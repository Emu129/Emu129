package fr.emu129.application.service.bot;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.UnaryOperator;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemId;

/**
 * Les personnages des bots en jeu. Ils ne touchent jamais la base : les dépôts de personnages, d'inventaires et de sorts
 * les lisent ici, et tout disparaît avec eux.
 */
public final class BotRoster {

    /** Comme les personnages : hors de portée des numéros que donne la base. */
    private static final long FIRST_ITEM = CharacterId.FIRST_BOT;

    private final Map<CharacterId, BotProfile> profiles = new ConcurrentHashMap<>();
    private final AtomicLong nextCharacter = new AtomicLong(CharacterId.FIRST_BOT);
    private final AtomicLong nextItem = new AtomicLong(FIRST_ITEM);

    CharacterId newCharacterId() {
        return new CharacterId(nextCharacter.getAndIncrement());
    }

    ItemId newItemId() {
        return new ItemId(nextItem.getAndIncrement());
    }

    static boolean owns(ItemId item) {
        return item.value() >= FIRST_ITEM;
    }

    void add(BotProfile profile) {
        profiles.put(profile.character().id(), profile);
    }

    void remove(CharacterId id) {
        profiles.remove(id);
    }

    Optional<BotProfile> find(CharacterId id) {
        return Optional.ofNullable(profiles.get(id));
    }

    Optional<BotProfile> findByName(String name) {
        return profiles.values().stream()
                .filter(profile -> profile.character().name().value().equalsIgnoreCase(name)).findFirst();
    }

    Collection<BotProfile> all() {
        return List.copyOf(profiles.values());
    }

    /** Sans effet sur un bot déjà parti. */
    void update(CharacterId id, UnaryOperator<BotProfile> change) {
        profiles.computeIfPresent(id, (key, profile) -> change.apply(profile));
    }
}
