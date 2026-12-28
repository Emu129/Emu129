package fr.emu129.application.service.exchange;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.exchange.TradeOffer;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.npc.NpcBarter;

/** Table de troc ouverte auprès d'un PNJ : ce que le joueur y a posé, et ce que le PNJ propose en face. */
final class Bartering implements ExchangeService.Activity {

    private final int npcActorId;
    private final List<NpcBarter> barters;
    private TradeOffer offer = TradeOffer.EMPTY;
    private Optional<Item> proposed = Optional.empty();

    Bartering(int npcActorId, List<NpcBarter> barters) {
        this.npcActorId = npcActorId;
        this.barters = List.copyOf(barters);
    }

    int npcActorId() {
        return npcActorId;
    }

    TradeOffer offer() {
        return offer;
    }

    void place(TradeOffer changed) {
        offer = changed;
    }

    /** Ce que le PNJ propose en ce moment ; vide tant que le compte n'y est pas. */
    Optional<Item> proposed() {
        return proposed;
    }

    void propose(Optional<Item> item) {
        proposed = item;
    }

    /**
     * Le troc que paie exactement ce qui est posé, et combien de fois. Quand plusieurs conviennent, c'est le plus cher :
     * Agrid Shakoku donne son amulette pour 100 ailes de Moskito d'un coup, et non dix haches.
     */
    Optional<Deal> deal(Inventory inventory) {
        Map<Integer, Integer> offered = new HashMap<>();
        offer.items().forEach((id, quantity) -> inventory.find(id)
                .ifPresent(item -> offered.merge(item.template().id(), quantity, Integer::sum)));
        Deal best = null;
        int fewest = Integer.MAX_VALUE;
        for (NpcBarter barter : barters) {
            OptionalInt times = barter.timesPaidBy(offered);
            if (times.isPresent() && times.getAsInt() < fewest) {
                fewest = times.getAsInt();
                best = new Deal(barter.itemTemplateId(), barter.quantity() * fewest);
            }
        }
        return Optional.ofNullable(best);
    }

    record Deal(int itemTemplateId, int quantity) {
    }
}
