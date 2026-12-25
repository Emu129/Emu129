package fr.emu129.network.game;

import java.util.List;
import java.util.Optional;

import fr.emu129.application.port.in.exchange.MerchantUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.world.MapActor;

/** Mode marchand dont le test choisit les réponses ; refusé par défaut. */
final class FakeMerchants implements MerchantUseCase {

    Optional<Shop> shop = Optional.empty();
    OfferOutcome offer = new OfferOutcome.Refused();
    WithdrawalOutcome withdrawal = new WithdrawalOutcome.NotOrganizing();
    StandOutcome stand = new StandOutcome.Refused(StandRefusal.BUSY);
    List<MapActor> merchants = List.of();
    boolean shown;

    @Override
    public Optional<Shop> organize(CharacterId characterId) {
        return shop;
    }

    @Override
    public OfferOutcome offer(CharacterId characterId, long itemId, int quantity, long unitPrice) {
        return offer;
    }

    @Override
    public WithdrawalOutcome withdraw(CharacterId characterId, long itemId, int quantity) {
        return withdrawal;
    }

    @Override
    public StandOutcome quote(CharacterId characterId) {
        return stand;
    }

    @Override
    public StandOutcome openStand(CharacterId characterId) {
        return stand;
    }

    @Override
    public void showStand(CharacterId ownerId) {
        shown = true;
    }

    @Override
    public void closeStand(CharacterId ownerId) {
        shown = false;
    }

    @Override
    public void collectEarnings(CharacterId ownerId) {
        // Rien à toucher.
    }

    @Override
    public List<MapActor> merchantsAround(CharacterId characterId) {
        return merchants;
    }

    @Override
    public Optional<Shop> visit(CharacterId characterId, long merchantId) {
        return shop;
    }

    @Override
    public boolean buy(CharacterId characterId, long itemId, int quantity) {
        return false;
    }

    @Override
    public boolean isVisiting(CharacterId characterId) {
        return false;
    }
}
