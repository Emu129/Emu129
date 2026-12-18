package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemTemplate;

public final class InMemoryItemTemplates implements ItemTemplateRepository {

    private final Map<Integer, ItemTemplate> templates = new TreeMap<>();
    private final Map<Integer, List<ItemTemplate>> sales = new HashMap<>();

    public InMemoryItemTemplates save(ItemTemplate... added) {
        for (ItemTemplate template : added) {
            templates.put(template.id(), template);
        }
        return this;
    }

    /** Le PNJ de ce modèle vend ces objets, dans l'ordre (ils sont aussi enregistrés comme modèles). */
    public InMemoryItemTemplates sell(int npcTemplateId, ItemTemplate... sold) {
        save(sold);
        sales.computeIfAbsent(npcTemplateId, id -> new ArrayList<>()).addAll(List.of(sold));
        return this;
    }

    @Override
    public List<ItemTemplate> findSoldBy(int npcTemplateId) {
        return List.copyOf(sales.getOrDefault(npcTemplateId, List.of()));
    }

    @Override
    public Optional<ItemTemplate> findById(int id) {
        return Optional.ofNullable(templates.get(id));
    }

    @Override
    public Optional<ItemSet> findItemSet(int id) {
        return templates.values().stream().flatMap(template -> template.itemSet().stream())
                .filter(set -> set.id() == id).findFirst();
    }
}
