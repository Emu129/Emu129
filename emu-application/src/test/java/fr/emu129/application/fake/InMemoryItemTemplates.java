package fr.emu129.application.fake;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.item.ItemTemplate;

public final class InMemoryItemTemplates implements ItemTemplateRepository {

    private final Map<Integer, ItemTemplate> templates = new TreeMap<>();

    public InMemoryItemTemplates save(ItemTemplate... added) {
        for (ItemTemplate template : added) {
            templates.put(template.id(), template);
        }
        return this;
    }

    @Override
    public Optional<ItemTemplate> findById(int id) {
        return Optional.ofNullable(templates.get(id));
    }

    @Override
    public List<ItemTemplate> findByName(String fragment, int limit) {
        String wanted = fragment.toLowerCase(Locale.ROOT);
        return templates.values().stream()
                .filter(template -> template.name().toLowerCase(Locale.ROOT).contains(wanted))
                .limit(limit)
                .toList();
    }
}
