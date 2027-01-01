package fr.emu129.application.service.bot;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.BotRepository;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.world.MapPosition;

/**
 * Toute la population de bots, en jeu ou non : lue une fois dans la sauvegarde, puis tenue en mémoire. Ce qu'un bot gagne
 * ou perd est écrit aussitôt ; sa position et sa vie, qui changent sans cesse, ne le sont qu'à son départ.
 */
public final class BotRoster {

    /** Comme les personnages : hors de portée des numéros que donne la base. */
    private static final long FIRST_ITEM = CharacterId.FIRST_BOT;

    private static final int LEVELS = 10;

    private final BotRepository repository;
    private final AtomicLong nextCharacter = new AtomicLong(CharacterId.FIRST_BOT);
    private final AtomicLong nextItem = new AtomicLong(FIRST_ITEM);
    /** Le zaap où chacun se réveille après une défaite. */
    private final Map<CharacterId, MapPosition> shelters = new ConcurrentHashMap<>();
    private volatile Map<CharacterId, BotProfile> loaded;
    private volatile int highestLevel = Level.MAX;

    public BotRoster(BotRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    /** Lus au premier besoin : le monde, d'où viennent leurs objets, doit être prêt. */
    private Map<CharacterId, BotProfile> profiles() {
        if (loaded == null) {
            load();
        }
        return loaded;
    }

    private synchronized void load() {
        if (loaded != null) {
            return;
        }
        Map<CharacterId, BotProfile> found = new ConcurrentHashMap<>();
        for (BotProfile bot : repository.findAll()) {
            found.put(bot.character().id(), bot);
            nextCharacter.accumulateAndGet(bot.character().id().value() + 1, Math::max);
            bot.inventory().items().forEach(item -> nextItem.accumulateAndGet(item.id().value() + 1, Math::max));
        }
        loaded = found;
    }

    CharacterId newCharacterId() {
        profiles();
        return new CharacterId(nextCharacter.getAndIncrement());
    }

    ItemId newItemId() {
        profiles();
        return new ItemId(nextItem.getAndIncrement());
    }

    static boolean owns(ItemId item) {
        return item.value() >= FIRST_ITEM;
    }

    void add(BotProfile profile) {
        repository.add(profile);
        profiles().put(profile.character().id(), profile);
    }

    Optional<BotProfile> find(CharacterId id) {
        return Optional.ofNullable(profiles().get(id));
    }

    Optional<BotProfile> findByName(String name) {
        return profiles().values().stream()
                .filter(profile -> profile.character().name().value().equalsIgnoreCase(name)).findFirst();
    }

    public Collection<BotProfile> all() {
        return List.copyOf(profiles().values());
    }

    /** Combien sont dans chaque dizaine de niveaux, par la première de chacune : 1, 11, 21… */
    SortedMap<Integer, Long> levels() {
        return all().stream().collect(Collectors.groupingBy(
                bot -> (bot.character().level().value() - 1) / LEVELS * LEVELS + 1, TreeMap::new, Collectors.counting()));
    }

    /** Ce qui bouge sans cesse : gardé en mémoire jusqu'à {@link #save}. */
    void update(CharacterId id, UnaryOperator<PlayerCharacter> change) {
        profiles().computeIfPresent(id, (key, profile) -> profile.with(change.apply(profile.character())));
    }

    void shelter(CharacterId id, MapPosition zaap) {
        shelters.put(id, zaap);
    }

    Optional<MapPosition> shelterOf(CharacterId id) {
        return Optional.ofNullable(shelters.get(id));
    }

    /** À ce niveau, ils n'apprennent plus rien : ils sortiraient des réglages. */
    void stopLearningAt(int level) {
        highestLevel = level;
    }

    boolean isExperienceLocked(CharacterId id) {
        return find(id).filter(bot -> bot.character().level().value() < highestLevel).isEmpty();
    }

    /** Où il s'arrête, et tout ce qui le décrit. */
    void save(CharacterId id) {
        find(id).map(BotProfile::character).ifPresent(repository::updateCharacter);
    }

    void updateAndSave(CharacterId id, UnaryOperator<PlayerCharacter> change) {
        update(id, change);
        save(id);
    }

    void teach(CharacterId id, Spellbook spellbook) {
        if (profiles().computeIfPresent(id, (key, profile) -> profile.knowing(spellbook)) != null) {
            repository.updateSpellbook(id, spellbook);
        }
    }

    void practise(CharacterId id, CharacterJob job) {
        BotProfile changed = profiles().computeIfPresent(id, (key, profile) -> profile.practising(job));
        if (changed != null) {
            repository.saveJob(id, job, changed.jobs().indexOf(job.jobId()).orElseThrow());
        }
    }

    void give(CharacterId owner, Item item) {
        if (profiles().computeIfPresent(owner, (key, profile) -> {
            List<Item> items = new ArrayList<>(profile.inventory().items());
            items.add(item);
            return profile.carrying(new Inventory(items));
        }) != null) {
            repository.saveItem(owner, item);
        }
    }

    void change(ItemId id, UnaryOperator<Item> change) {
        ownerOf(id).ifPresent(owner -> {
            BotProfile changed = profiles().computeIfPresent(owner, (key, profile) -> profile.carrying(new Inventory(
                    profile.inventory().items().stream()
                            .map(item -> item.id().equals(id) ? change.apply(item) : item).toList())));
            Optional.ofNullable(changed).flatMap(profile -> profile.inventory().find(id))
                    .ifPresent(item -> repository.saveItem(owner, item));
        });
    }

    void take(ItemId id) {
        ownerOf(id).ifPresent(owner -> {
            profiles().computeIfPresent(owner, (key, profile) -> profile.carrying(new Inventory(
                    profile.inventory().items().stream().filter(item -> !item.id().equals(id)).toList())));
            repository.deleteItem(id);
        });
    }

    private Optional<CharacterId> ownerOf(ItemId id) {
        return profiles().values().stream().filter(profile -> profile.inventory().find(id).isPresent())
                .map(profile -> profile.character().id()).findFirst();
    }

    /** Personne ne les reverra : les prochains seront nouveaux. */
    void forgetEveryone() {
        repository.removeAll();
        profiles().clear();
        shelters.clear();
    }
}
