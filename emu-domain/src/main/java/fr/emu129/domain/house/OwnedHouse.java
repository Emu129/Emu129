package fr.emu129.domain.house;

import java.util.Objects;

import fr.emu129.domain.account.AccountId;

/**
 * La maison d'un joueur : elle appartient à son compte, donc à tous ses personnages.
 *
 * @param salePrice prix demandé ; 0 si elle n'est pas à vendre
 * @param code      code de ses portes
 */
public record OwnedHouse(int houseId, AccountId owner, long salePrice, AccessCode code) {

    /** Au-delà, un acheteur ne pourrait pas en réunir le prix. */
    public static final long MAX_SALE_PRICE = 1_000_000_000L;

    public OwnedHouse {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(code, "code");
        if (salePrice < 0 || salePrice > MAX_SALE_PRICE) {
            throw new IllegalArgumentException("Invalid sale price " + salePrice);
        }
    }

    /** Tout juste achetée : ni à vendre, ni verrouillée. */
    public static OwnedHouse boughtBy(AccountId buyer, int houseId) {
        return new OwnedHouse(houseId, buyer, 0, AccessCode.NONE);
    }

    public boolean forSale() {
        return salePrice > 0;
    }

    public OwnedHouse withSalePrice(long price) {
        return new OwnedHouse(houseId, owner, price, code);
    }

    public OwnedHouse withCode(AccessCode changed) {
        return new OwnedHouse(houseId, owner, salePrice, changed);
    }
}
