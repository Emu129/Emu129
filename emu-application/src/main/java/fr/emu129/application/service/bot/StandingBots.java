package fr.emu129.application.service.bot;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

import fr.emu129.application.port.in.exchange.MerchantUseCase;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.merchant.MerchantStand;

/** Les étals des bots, tenus par le service des vrais marchands : mêmes places, même taxe. */
public final class StandingBots implements BotStalls {

    /** Au-delà, la carte ne serait plus qu'à eux. */
    private static final int MAX_BOTS_PER_MAP = 2;
    private static final int MIN_GOODS = 3;

    private final MerchantUseCase merchants;
    private final BotAwareMerchantRepository stands;
    private final Inventories inventories;
    private final BiFunction<CharacterId, Instant, Map<ItemId, Long>> prices;

    /** @param prices ce que ce bot accepte de vendre, au prix de l'hôtel de vente */
    public StandingBots(MerchantUseCase merchants, BotAwareMerchantRepository stands, Inventories inventories,
                        BiFunction<CharacterId, Instant, Map<ItemId, Long>> prices) {
        this.merchants = Objects.requireNonNull(merchants, "merchants");
        this.stands = Objects.requireNonNull(stands, "stands");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.prices = Objects.requireNonNull(prices, "prices");
    }

    @Override
    public boolean hasGoods(CharacterId bot) {
        return inventories.of(bot).items().stream().filter(Item::canLeaveBag).limit(MIN_GOODS).count() == MIN_GOODS;
    }

    @Override
    public boolean hasRoomOn(int mapId) {
        List<MerchantStand> there = stands.standsOn(mapId);
        return there.size() < MerchantStand.MAX_PER_MAP
                && there.stream().filter(stand -> stand.owner().isBot()).count() < MAX_BOTS_PER_MAP;
    }

    @Override
    public boolean open(CharacterId bot, Instant now) {
        stands.stock(bot, prices.apply(bot, now));
        return merchants.openStand(bot) instanceof MerchantUseCase.StandOutcome.Accepted;
    }

    @Override
    public void show(CharacterId bot) {
        merchants.showStand(bot);
    }

    @Override
    public boolean isOpen(CharacterId bot) {
        return stands.standOf(bot).isPresent();
    }

    @Override
    public void close(CharacterId bot) {
        merchants.closeStand(bot);
    }
}
