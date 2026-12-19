package fr.emu129.application.service.job;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.exchange.WorkshopOpening;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.Crafting;
import fr.emu129.domain.job.JobSkill;

/**
 * Les ateliers, comme en 1.29 : on y travaille dans un métier qu'on exerce, son outil en main, avec autant de
 * cases que son niveau le permet. Les ingrédients posés sont toujours consommés, même quand la recette n'existe
 * pas ou échoue ; une recette réussie donne l'objet et de l'expérience de métier.
 */
public final class Workshops {

    private final Jobs jobs;
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final RandomGenerator random;

    public Workshops(Jobs jobs, Inventories inventories, ItemTemplateRepository templates, RandomGenerator random) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Ce qu'il peut faire de cet atelier : le nombre de cases de son niveau de métier, ou pourquoi il ne peut pas
     * s'en servir.
     */
    public WorkshopOpening access(CharacterId characterId, int skillId) {
        Optional<JobSkill> skill = jobs.catalog().skill(skillId).filter(found -> !found.isHarvest());
        if (skill.isEmpty()) {
            return new WorkshopOpening.Refused(WorkshopOpening.Reason.NOT_A_WORKSHOP);
        }
        Optional<CharacterJob> job = jobs.of(characterId).find(skill.get().jobId());
        if (job.isEmpty()) {
            return new WorkshopOpening.Refused(WorkshopOpening.Reason.JOB_REQUIRED);
        }
        if (!jobs.currentJob(characterId).equals(OptionalInt.of(skill.get().jobId()))) {
            return new WorkshopOpening.Refused(WorkshopOpening.Reason.TOOL_REQUIRED);
        }
        return new WorkshopOpening.Opened(skillId, Crafting.slots(job.get().level()));
    }

    /** Issue d'une recette. */
    public sealed interface Outcome {
        /** L'objet est fabriqué ; item est la pile du sac où il a été rangé. */
        record Crafted(Item item) implements Outcome {
        }

        /** La recette existe mais a échoué : les ingrédients sont perdus. */
        record Failed(int templateId) implements Outcome {
        }

        /** Ces ingrédients ne donnent rien dans cet atelier : ils sont perdus. */
        record NoRecipe() implements Outcome {
        }

        /** Il n'a plus (assez de) ces ingrédients, ou en pose trop : rien n'est consommé. */
        record MissingIngredients() implements Outcome {
        }
    }

    /**
     * Tente une recette avec ces ingrédients du sac.
     *
     * @param ingredients quantité posée de chaque objet du sac
     */
    public Outcome craft(CharacterId characterId, int skillId, Map<ItemId, Integer> ingredients) {
        if (!(access(characterId, skillId) instanceof WorkshopOpening.Opened granted) || ingredients.isEmpty()
                || ingredients.size() > granted.slots()) {
            return new Outcome.MissingIngredients();
        }
        Inventory inventory = inventories.of(characterId);
        Map<Integer, Integer> byTemplate = new HashMap<>();
        List<InventoryChange> consumed = new ArrayList<>();
        for (Map.Entry<ItemId, Integer> ingredient : ingredients.entrySet()) {
            Optional<Item> item = inventory.find(ingredient.getKey()).filter(found -> !found.isEquipped());
            if (item.isEmpty() || ingredient.getValue() <= 0 || item.get().quantity() < ingredient.getValue()) {
                return new Outcome.MissingIngredients();
            }
            byTemplate.merge(item.get().template().id(), ingredient.getValue(), Integer::sum);
            consumed.addAll(inventory.remove(ingredient.getKey(), ingredient.getValue()).orElseThrow());
        }
        inventories.apply(characterId, inventory, consumed);

        JobSkill skill = jobs.catalog().skill(skillId).orElseThrow();
        int level = jobs.of(characterId).find(skill.jobId()).orElseThrow().level();
        OptionalInt recipe = jobs.catalog().recipe(skillId, byTemplate);
        Optional<ItemTemplate> template = recipe.isPresent() ? templates.findById(recipe.getAsInt())
                : Optional.empty();
        if (template.isEmpty()) {
            return new Outcome.NoRecipe();
        }
        if (random.nextInt(100) >= Crafting.successChance(level, ingredients.size())) {
            return new Outcome.Failed(template.get().id());
        }
        List<ItemEffect> effects = template.get().roll(random);
        Inventory before = inventories.of(characterId);
        Inventory after = inventories.apply(characterId, before, before.add(template.get(), 1, effects));
        Item stack = after.items().stream()
                .filter(item -> item.stacksWith(template.get(), effects))
                .findFirst()
                .orElseThrow();
        jobs.gainExperience(characterId, skill.jobId(), Crafting.experience(level, ingredients.size()));
        return new Outcome.Crafted(stack);
    }
}
