package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcTokenSale;

public final class InMemoryItemTemplates implements ItemTemplateRepository {

    private final Map<Integer, ItemTemplate> templates = new TreeMap<>();
    private final Map<Integer, List<ItemTemplate>> sales = new HashMap<>();
    private final Map<Integer, List<NpcTokenSale>> tokenSales = new HashMap<>();
    private final Map<Integer, List<NpcBarter>> barters = new HashMap<>();
    private final Map<Integer, ItemSet> sets = new TreeMap<>();
    private final Map<Integer, List<UseAction>> useActions = new HashMap<>();
    private final Map<Integer, UseRule> useRules = new HashMap<>();
    private final Set<Integer> cosmetics = new HashSet<>();
    private final Set<Integer> targetables = new HashSet<>();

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

    public InMemoryItemTemplates saveSet(ItemSet set) {
        sets.put(set.id(), set);
        return this;
    }

    /** Pour préparer un test : ce que fait le modèle, en plus de ses effets, quand on l'utilise. */
    public InMemoryItemTemplates useActions(int templateId, UseAction... actions) {
        useActions.put(templateId, List.of(actions));
        return this;
    }

    /** Pour préparer un test : où s'utilise ce modèle, et ce qu'on répond sinon. */
    public InMemoryItemTemplates useRule(int templateId, UseRule rule) {
        useRules.put(templateId, rule);
        return this;
    }

    @Override
    public Optional<UseRule> findUseRule(int templateId) {
        return Optional.ofNullable(useRules.get(templateId));
    }

    /** Pour préparer un test : ces modèles sont des objets d'apparat. */
    public InMemoryItemTemplates cosmetics(int... templateIds) {
        for (int id : templateIds) {
            cosmetics.add(id);
        }
        return this;
    }

    /** Pour préparer un test : ces modèles s'utilisent aussi sur un autre joueur. */
    public InMemoryItemTemplates targetables(int... templateIds) {
        for (int id : templateIds) {
            targetables.add(id);
        }
        return this;
    }

    @Override
    public boolean isTargetable(int templateId) {
        return targetables.contains(templateId);
    }

    @Override
    public boolean isCosmetic(int templateId) {
        return cosmetics.contains(templateId);
    }

    @Override
    public List<UseAction> findUseActions(int templateId) {
        return useActions.getOrDefault(templateId, List.of());
    }

    @Override
    public Optional<ItemSet> findSet(int setId) {
        return Optional.ofNullable(sets.get(setId));
    }

    @Override
    public List<ItemSet> findSetsContaining(int templateId) {
        return sets.values().stream().filter(set -> set.templateIds().contains(templateId)).toList();
    }

    @Override
    public List<ItemSet> findSetsNamed(String text) {
        return sets.values().stream().filter(set -> set.isNamed(text)).toList();
    }

    @Override
    public List<ItemTemplate> findSoldBy(int npcTemplateId) {
        return List.copyOf(sales.getOrDefault(npcTemplateId, List.of()));
    }

    /** Pour préparer un test : ce PNJ vend aussi cela contre des jetons. */
    public InMemoryItemTemplates sellForTokens(int npcTemplateId, NpcTokenSale... offered) {
        tokenSales.put(npcTemplateId, List.of(offered));
        return this;
    }

    @Override
    public List<NpcTokenSale> findTokenSalesOf(int npcTemplateId) {
        return tokenSales.getOrDefault(npcTemplateId, List.of());
    }

    /** Pour préparer un test : ce PNJ propose ces trocs. */
    public InMemoryItemTemplates barter(int npcTemplateId, NpcBarter... offered) {
        barters.put(npcTemplateId, List.of(offered));
        return this;
    }

    @Override
    public List<NpcBarter> findBartersOf(int npcTemplateId) {
        return barters.getOrDefault(npcTemplateId, List.of());
    }

    @Override
    public Optional<ItemTemplate> findById(int id) {
        return Optional.ofNullable(templates.get(id));
    }
}
