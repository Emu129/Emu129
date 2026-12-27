package fr.emu129.application.service.exchange;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.HouseChestRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.house.HouseChest;
import fr.emu129.domain.item.Item;

/**
 * Le contenu des coffres des maisons. Il partage le verrou et les règles d'exclusion de {@link ExchangeService} : deux
 * joueurs devant le même coffre ne prennent pas deux fois le même objet, et rien n'y bouge pendant une vente.
 */
public final class HouseChests {

    private final ExchangeService exchanges;
    private final HouseChestRepository chests;
    private final Inventories inventories;

    public HouseChests(ExchangeService exchanges, HouseChestRepository chests, Inventories inventories) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.chests = Objects.requireNonNull(chests, "chests");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    /**
     * Ouvre le coffre : tant qu'il l'est, le joueur y dépose et y prend comme en banque.
     *
     * @return vide s'il est occupé
     */
    public Optional<Bank> open(CharacterId characterId, HouseChest chest) {
        synchronized (exchanges) {
            if (exchanges.isBusy(characterId)) {
                return Optional.empty();
            }
            Vault vault = new HouseVault(chests, chest.id(), chest.houseId());
            exchanges.begin(characterId, new ExchangeService.Storing(vault));
            return Optional.of(vault.load());
        }
    }

    /** Ferme le coffre de maison que ce joueur a ouvert, s'il en a ouvert un. */
    public void close(CharacterId characterId) {
        synchronized (exchanges) {
            exchanges.activityOf(characterId, ExchangeService.Storing.class)
                    .filter(storing -> storing.vault() instanceof HouseVault)
                    .ifPresent(storing -> exchanges.leave(characterId));
        }
    }

    /**
     * L'acheteur paie la maison. Le vendeur reçoit le prix dans son coffre en banque, avec tout ce que contenaient ceux
     * de la maison, qui repartent vides et sans code.
     *
     * @param seller   vide pour une maison abandonnée
     * @param transfer enregistre le nouveau propriétaire, en même temps que le paiement
     * @return faux, sans que rien ne change, si l'acheteur n'a pas assez de kamas
     */
    public boolean settle(CharacterId buyer, long price, int houseId, Optional<AccountId> seller, Runnable transfer) {
        synchronized (exchanges) {
            Optional<Kamas> purse = inventories.kamasOf(buyer).filter(kamas -> kamas.amount() >= price);
            if (purse.isEmpty()) {
                return false;
            }
            closeAll(houseId);
            exchanges.atomically(List.of(buyer), () -> {
                inventories.setKamas(buyer, purse.get().minus(price));
                seller.ifPresent(account -> {
                    long total = price;
                    for (HouseChest chest : chests.findByHouse(houseId)) {
                        Bank content = chests.loadContent(chest.id());
                        for (Item item : content.items().items()) {
                            exchanges.storeInBank(account, item.template(), item.quantity(), item.effects());
                        }
                        total += content.kamas().amount();
                    }
                    exchanges.creditBank(account, total);
                });
                chests.deleteByHouse(houseId);
                transfer.run();
            });
            return true;
        }
    }

    private void closeAll(int houseId) {
        exchanges.occupiedWith(ExchangeService.Storing.class).forEach((viewer, storing) -> {
            if (storing.vault() instanceof HouseVault vault && vault.houseId() == houseId) {
                exchanges.leave(viewer);
            }
        });
    }
}
