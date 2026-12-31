package fr.emu129.application.port.in.shop;

import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/** Des emplacements de personnage en plus sur ce serveur, vendus en ogrines. */
public interface CharacterSlotsUseCase {

    /**
     * @param slots  personnages que le compte peut avoir aujourd'hui
     * @param bought emplacements déjà achetés
     * @param most   emplacements qu'un compte peut acheter
     */
    record Offer(long price, int slots, int bought, int most) {
    }

    /** @return vide si ce serveur n'en vend pas */
    Optional<Offer> offerTo(AccountId accountId);

    ShopReceipt buy(AccountId accountId);
}
