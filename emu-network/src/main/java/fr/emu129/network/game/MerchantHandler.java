package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.exchange.MerchantUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ActorView;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.MerchantResponse;

/** Les messages du mode marchand, pour le personnage en jeu. */
final class MerchantHandler {

    private static final String NOTHING_TO_SELL_MESSAGE_ID = "123";
    private static final String CELL_TAKEN_MESSAGE_ID = "124";
    private static final String MAP_FULL_MESSAGE_ID = "125";
    private static final String SHOP_FULL_MESSAGE_ID = "166";
    private static final String TAX_TOO_HIGH_MESSAGE_ID = "176";
    private static final String IN_PARK_MESSAGE_ID = "1219";
    private static final Logger LOGGER = LoggerFactory.getLogger(MerchantHandler.class);

    private final MessageSink sink;
    private final MerchantUseCase merchants;
    private final CharacterId characterId;

    MerchantHandler(MessageSink sink, MerchantUseCase merchants, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.merchants = Objects.requireNonNull(merchants, "merchants");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    /** ER6 : garnir son magasin ; faux si le joueur est occupé. */
    boolean organize() {
        Optional<Shop> shop = merchants.organize(characterId);
        shop.ifPresent(content -> {
            sink.send(new MerchantResponse.ShopOpened());
            sink.send(InGameMapper.toShopContent(content));
            if (content.items().isEmpty()) {
                sink.send(new MerchantResponse.ShopItemRemoved(MerchantResponse.ShopContent.EMPTY_SHOP_ITEM_ID));
            }
        });
        return shop.isPresent();
    }

    /** ER4 : l'étal d'un marchand de la carte ; faux s'il ne s'ouvre pas. */
    boolean visit(long merchantId) {
        Optional<Shop> shop = merchants.visit(characterId, merchantId);
        shop.ifPresent(content -> {
            sink.send(new MerchantResponse.StandOpened(merchantId));
            sink.send(InGameMapper.toShopContent(content));
        });
        return shop.isPresent();
    }

    void offer(GameRequest.PricedItemOffer offer) {
        switch (merchants.offer(characterId, offer.itemId(), offer.quantity(), offer.price())) {
            case MerchantUseCase.OfferOutcome.Placed placed ->
                    sink.send(new MerchantResponse.ShopItemChanged(InGameMapper.toShopItem(placed.item())));
            case MerchantUseCase.OfferOutcome.Full full -> inform(SHOP_FULL_MESSAGE_ID, "");
            case MerchantUseCase.OfferOutcome.Refused refused ->
                    LOGGER.debug("Shop offer of {} refused: {}", characterId.value(), offer);
        }
    }

    /** Reprend un objet ; faux si le joueur n'a pas son magasin ouvert. */
    boolean withdraw(long itemId, int quantity) {
        return switch (merchants.withdraw(characterId, itemId, quantity)) {
            case MerchantUseCase.WithdrawalOutcome.Withdrawn withdrawn -> {
                sink.send(withdrawn.remaining()
                        .<MerchantResponse>map(left ->
                                new MerchantResponse.ShopItemChanged(InGameMapper.toShopItem(left)))
                        .orElseGet(() -> new MerchantResponse.ShopItemRemoved(itemId)));
                yield true;
            }
            case MerchantUseCase.WithdrawalOutcome.UnknownItem unknown -> true;
            case MerchantUseCase.WithdrawalOutcome.NotOrganizing closed -> false;
        };
    }

    /** Eq : le client affiche la taxe et demande confirmation. */
    void quote(boolean inPark) {
        if (inPark) {
            inform(IN_PARK_MESSAGE_ID, "");
            return;
        }
        switch (merchants.quote(characterId)) {
            case MerchantUseCase.StandOutcome.Accepted accepted -> sink.send(new MerchantResponse.StandQuote(
                    accepted.value(), Shop.TAX_PER_THOUSAND, accepted.tax()));
            case MerchantUseCase.StandOutcome.Refused refused -> explain(refused.reason());
        }
    }

    /** EQ : vrai si l'étal est ouvert ; le joueur doit alors quitter le jeu. */
    boolean start(boolean inPark) {
        if (inPark) {
            inform(IN_PARK_MESSAGE_ID, "");
            return false;
        }
        return switch (merchants.openStand(characterId)) {
            case MerchantUseCase.StandOutcome.Accepted accepted -> true;
            case MerchantUseCase.StandOutcome.Refused refused -> {
                explain(refused.reason());
                yield false;
            }
        };
    }

    private void explain(MerchantUseCase.StandRefusal reason) {
        switch (reason) {
            case NOTHING_TO_SELL -> inform(NOTHING_TO_SELL_MESSAGE_ID, "");
            case CELL_TAKEN -> inform(CELL_TAKEN_MESSAGE_ID, "");
            case MAP_FULL -> inform(MAP_FULL_MESSAGE_ID, String.valueOf(MerchantStand.MAX_PER_MAP));
            case TAX_TOO_HIGH -> inform(TAX_TOO_HIGH_MESSAGE_ID, "");
            default -> LOGGER.debug("Merchant mode refused to {}: {}", characterId.value(), reason);
        }
    }

    private void inform(String messageId, String parameters) {
        sink.send(new ChatResponse.InfoMessage(messageId, parameters));
    }

    List<ActorView> merchantsAround() {
        return merchants.merchantsAround(characterId).stream().<ActorView>map(InGameMapper::toMerchant).toList();
    }
}
