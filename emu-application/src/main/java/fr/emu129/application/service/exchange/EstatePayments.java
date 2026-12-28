package fr.emu129.application.service.exchange;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;

/** Paie un bien au compte en banque de son vendeur, sous le verrou d'{@link ExchangeService}. */
public final class EstatePayments {

    private final ExchangeService exchanges;
    private final Inventories inventories;

    public EstatePayments(ExchangeService exchanges, Inventories inventories) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    /**
     * @param seller   vide pour un bien sans propriétaire
     * @param transfer enregistre le nouveau propriétaire, en même temps que le paiement
     * @return faux, sans que rien ne change, si l'acheteur n'a pas assez de kamas
     */
    public boolean settle(CharacterId buyer, long price, Optional<AccountId> seller, Runnable transfer) {
        synchronized (exchanges) {
            Optional<Kamas> purse = inventories.kamasOf(buyer).filter(kamas -> kamas.amount() >= price);
            purse.ifPresent(kamas -> exchanges.atomically(List.of(buyer), () -> {
                inventories.setKamas(buyer, kamas.minus(price));
                seller.ifPresent(account -> exchanges.creditBank(account, price));
                transfer.run();
            }));
            return purse.isPresent();
        }
    }
}
