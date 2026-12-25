package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import fr.emu129.application.port.in.exchange.AuctionOpening;
import fr.emu129.application.port.in.exchange.AuctionUseCase;
import fr.emu129.domain.auction.AuctionLine;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.character.CharacterId;

/** Hôtels de vente dont le test choisit les réponses ; fermés par défaut. */
final class FakeAuctions implements AuctionUseCase {

    AuctionOpening opening = new AuctionOpening.Refused("test");
    SaleOutcome sale = new SaleOutcome.Refused(SaleRefusal.NOT_SELLING);
    WithdrawalOutcome withdrawal = WithdrawalOutcome.NOT_SELLING;
    PurchaseOutcome purchase = PurchaseOutcome.NOT_BUYING;
    Optional<List<Integer>> templates = Optional.empty();
    Optional<List<AuctionLine>> lines = Optional.empty();
    final List<AuctionNotice> notices = new ArrayList<>();

    @Override
    public AuctionOpening open(CharacterId characterId, int npcActorId, boolean selling) {
        return opening;
    }

    @Override
    public SaleOutcome sell(CharacterId characterId, long itemId, int lotRank, long price) {
        return sale;
    }

    @Override
    public WithdrawalOutcome withdraw(CharacterId characterId, long listingId) {
        return withdrawal;
    }

    @Override
    public Optional<List<Integer>> browseType(CharacterId characterId, int itemTypeId) {
        return templates;
    }

    @Override
    public Optional<List<AuctionLine>> browseTemplate(CharacterId characterId, int templateId) {
        return lines;
    }

    @Override
    public OptionalLong averagePrice(CharacterId characterId, int templateId) {
        return OptionalLong.empty();
    }

    @Override
    public PurchaseOutcome buy(CharacterId characterId, int lineId, int lotRank, long price) {
        return purchase;
    }

    @Override
    public List<AuctionNotice> takeNotices(CharacterId characterId) {
        return notices;
    }

    @Override
    public int returnExpiredListings() {
        return 0;
    }
}
