package fr.emu129.application.port.in.guild;

import java.util.List;

import fr.emu129.domain.item.Item;

/** Ce qu'un percepteur a récolté et qu'un membre peut prendre. */
public record TaxCollectorGoods(List<Item> items, long kamas) {
    public TaxCollectorGoods {
        items = List.copyOf(items);
    }
}
