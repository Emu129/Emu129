package fr.emu129.application.service.exchange;

import java.util.HashMap;
import java.util.Map;

import fr.emu129.domain.guild.TaxCollectorId;

/** Un joueur relève la collecte d'un percepteur : ce qu'il a déjà pris. */
final class TaxCollection implements ExchangeService.Activity {

    private final TaxCollectorId collectorId;
    private final Map<Integer, Integer> takenItems = new HashMap<>();
    private long takenKamas;

    TaxCollection(TaxCollectorId collectorId) {
        this.collectorId = collectorId;
    }

    TaxCollectorId collectorId() {
        return collectorId;
    }

    Map<Integer, Integer> takenItems() {
        return Map.copyOf(takenItems);
    }

    long takenKamas() {
        return takenKamas;
    }

    void take(int templateId, int quantity) {
        takenItems.merge(templateId, quantity, Integer::sum);
    }

    void takeKamas(long amount) {
        takenKamas += amount;
    }

    boolean tookSomething() {
        return takenKamas > 0 || !takenItems.isEmpty();
    }
}
