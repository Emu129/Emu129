package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;

/**
 * Les marchands, bots compris. Le magasin d'un bot, c'est son sac : seuls ses prix et son étal s'ajoutent, en mémoire. Ils
 * disparaissent donc avec lui, sans jamais rien laisser dans la sauvegarde des joueurs.
 */
public final class BotAwareMerchantRepository implements MerchantRepository {

    private final MerchantRepository players;
    private final BotRoster bots;
    private final Map<CharacterId, Map<ItemId, Long>> prices = new ConcurrentHashMap<>();
    private final Map<CharacterId, MerchantStand> stands = new ConcurrentHashMap<>();

    public BotAwareMerchantRepository(MerchantRepository players, BotRoster bots) {
        this.players = Objects.requireNonNull(players, "players");
        this.bots = Objects.requireNonNull(bots, "bots");
    }

    /** Ce que ce bot propose, et à quel prix l'exemplaire. */
    void stock(CharacterId bot, Map<ItemId, Long> unitPrices) {
        prices.put(bot, Map.copyOf(unitPrices));
    }

    @Override
    public Shop shopOf(CharacterId owner) {
        if (!owner.isBot()) {
            return players.shopOf(owner);
        }
        Map<ItemId, Long> asked = prices.getOrDefault(owner, Map.of());
        return new Shop(bots.find(owner).stream().flatMap(bot -> bot.inventory().items().stream())
                .filter(item -> item.canLeaveBag() && asked.containsKey(item.id())).limit(Shop.MAX_ITEMS)
                .map(item -> new ShopItem(item, asked.get(item.id()))).toList());
    }

    @Override
    public ShopItem add(CharacterId owner, ItemDraft draft, long unitPrice) {
        if (owner.isBot()) {
            throw new IllegalArgumentException("The shop of a bot is its bag");
        }
        return players.add(owner, draft, unitPrice);
    }

    @Override
    public void update(ItemId id, int quantity, long unitPrice) {
        if (BotRoster.owns(id)) {
            bots.change(id, item -> new Item(id, item.template(), quantity, item.slot(), item.effects()));
        } else {
            players.update(id, quantity, unitPrice);
        }
    }

    @Override
    public void remove(ItemId id) {
        if (BotRoster.owns(id)) {
            bots.take(id);
        } else {
            players.remove(id);
        }
    }

    @Override
    public Optional<MerchantStand> standOf(CharacterId owner) {
        return owner.isBot() ? Optional.ofNullable(stands.get(owner)) : players.standOf(owner);
    }

    @Override
    public List<MerchantStand> standsOn(int mapId) {
        return Stream.concat(players.standsOn(mapId).stream(),
                stands.values().stream().filter(stand -> stand.position().mapId() == mapId)).toList();
    }

    @Override
    public void openStand(MerchantStand stand) {
        if (stand.owner().isBot()) {
            stands.put(stand.owner(), stand);
        } else {
            players.openStand(stand);
        }
    }

    @Override
    public void closeStand(CharacterId owner) {
        if (owner.isBot()) {
            stands.remove(owner);
            prices.remove(owner);
        } else {
            players.closeStand(owner);
        }
    }

    /** Un bot est toujours là pour encaisser. */
    @Override
    public void addEarnings(CharacterId owner, long kamas) {
        if (owner.isBot()) {
            bots.updateAndSave(owner, seller -> seller.withKamas(seller.kamas().plus(kamas)));
        } else {
            players.addEarnings(owner, kamas);
        }
    }

    @Override
    public long takeEarnings(CharacterId owner) {
        return owner.isBot() ? 0 : players.takeEarnings(owner);
    }
}
