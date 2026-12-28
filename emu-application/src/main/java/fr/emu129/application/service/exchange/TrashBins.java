package fr.emu129.application.service.exchange;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;

import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

/** Les poubelles des villes : chacun y jette et y fouille ce qu'il veut. Leur contenu disparaît avec le serveur. */
public final class TrashBins {

    /** Loin des numéros des sacs, pour que le client ne confonde pas les objets des deux côtés de la fenêtre. */
    private static final long FIRST_ITEM_ID = 1_500_000_000L;

    private final ExchangeService exchanges;
    private final AtomicLong nextItemId = new AtomicLong(FIRST_ITEM_ID);
    private final Map<MapPosition, TrashVault> bins = new HashMap<>();

    public TrashBins(ExchangeService exchanges) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
    }

    /**
     * Ouvre la poubelle : tant qu'elle l'est, le joueur y dépose et y prend comme en banque.
     *
     * @return vide s'il est occupé
     */
    public Optional<Bank> open(CharacterId characterId, MapPosition position) {
        synchronized (exchanges) {
            if (exchanges.isBusy(characterId)) {
                return Optional.empty();
            }
            Vault vault = bins.computeIfAbsent(position, bin -> new TrashVault());
            exchanges.begin(characterId, new ExchangeService.Storing(vault));
            return Optional.of(vault.load());
        }
    }

    private final class TrashVault implements Vault {

        private final Map<ItemId, Item> items = new TreeMap<>(Comparator.comparingLong(ItemId::value));
        private Kamas kamas = Kamas.ZERO;

        @Override
        public Bank load() {
            return new Bank(new Inventory(List.copyOf(items.values())), kamas);
        }

        @Override
        public Item add(ItemDraft draft) {
            Item item = new Item(new ItemId(nextItemId.getAndIncrement()), draft.template(), draft.quantity(),
                    Optional.empty(), draft.effects());
            items.put(item.id(), item);
            return item;
        }

        @Override
        public void updateQuantity(ItemId id, int quantity) {
            items.computeIfPresent(id, (key, item) -> new Item(key, item.template(), quantity, Optional.empty(),
                    item.effects()));
        }

        @Override
        public void delete(ItemId id) {
            items.remove(id);
        }

        @Override
        public void updateKamas(Kamas updated) {
            kamas = updated;
        }
    }
}
