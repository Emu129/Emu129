package fr.emu129.application.service.shop;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.shop.CharacterSlotsUseCase;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.application.port.in.shop.ShopReceipt.Outcome;
import fr.emu129.application.port.out.CharacterSlotStore;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineReason;

/** Combien de personnages un compte peut avoir sur ce serveur, et la vente d'emplacements en plus. */
public final class CharacterSlots implements CharacterSlotsUseCase {

    private final CharacterSlotStore store;
    private final OgrineTill till;
    private final int included;
    private final long price;
    private final int most;

    /**
     * @param included emplacements de tout compte
     * @param price    en ogrines ; 0 : pas en vente
     * @param most     emplacements qu'un compte peut acheter
     */
    public CharacterSlots(CharacterSlotStore store, OgrineTill till, int included, long price, int most) {
        this.store = Objects.requireNonNull(store, "store");
        this.till = Objects.requireNonNull(till, "till");
        this.included = included;
        this.price = price;
        this.most = most;
    }

    /** Le nombre de personnages que ce compte peut avoir ; ce qui est acheté reste, même quand la vente s'arrête. */
    public int of(AccountId accountId) {
        return included + store.boughtBy(accountId);
    }

    @Override
    public Optional<Offer> offerTo(AccountId accountId) {
        return isForSale() ? Optional.of(new Offer(price, of(accountId), store.boughtBy(accountId), most))
                : Optional.empty();
    }

    /** Un achat à la fois : deux clics ne dépassent pas la limite. */
    @Override
    public synchronized ShopReceipt buy(AccountId accountId) {
        if (!isForSale()) {
            return receipt(Outcome.NOT_FOR_SALE, accountId);
        }
        if (store.boughtBy(accountId) >= most) {
            return receipt(Outcome.NO_MORE_SLOTS, accountId);
        }
        boolean paid = till.sell(accountId, price, OgrineReason.CHARACTER_SERVICE, "Emplacement de personnage",
                () -> store.addOne(accountId));
        return receipt(paid ? Outcome.DONE : Outcome.NOT_ENOUGH_OGRINES, accountId);
    }

    private boolean isForSale() {
        return price > 0 && most > 0;
    }

    private ShopReceipt receipt(Outcome outcome, AccountId accountId) {
        return new ShopReceipt(outcome, till.balance(accountId));
    }
}
