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
import fr.emu129.domain.job.ForgePotion;
import fr.emu129.domain.job.ForgeRune;
import fr.emu129.domain.job.Forgemagic;
import fr.emu129.domain.job.JobSkill;

/**
 * Les ateliers, comme en 1.29 : on y travaille dans un métier qu'on exerce, son outil en main, avec autant de
 * cases que son niveau le permet. Les ingrédients posés sont toujours consommés, même quand la recette n'existe
 * pas ou échoue ; une recette réussie donne l'objet et de l'expérience de métier.
 *
 * <p>Les ateliers de forgemagie améliorent un objet de leur type avec une rune ou une potion ({@link Forgemagic}) :
 * la rune ou la potion est consommée à chaque tentative, qui rapporte de l'expérience de forgemage.
 */
public final class Workshops {

    private final Jobs jobs;
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final RandomGenerator random;
    private final double forgemagicRate;
    private volatile Forgemagic forgemagic;

    /** Expérience de forgemage de chaque tentative. */
    static final int FORGE_EXPERIENCE = 10;

    public Workshops(Jobs jobs, Inventories inventories, ItemTemplateRepository templates, RandomGenerator random) {
        this(jobs, inventories, templates, random, 1);
    }

    /** @param forgemagicRate multiplicateur des chances de réussite des runes (1 : celles d'iCore) */
    public Workshops(Jobs jobs, Inventories inventories, ItemTemplateRepository templates, RandomGenerator random,
                     double forgemagicRate) {
        if (forgemagicRate <= 0) {
            throw new IllegalArgumentException("Forgemagic rate must be positive: " + forgemagicRate);
        }
        this.forgemagicRate = forgemagicRate;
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

        /**
         * Forgemagie : l'objet amélioré (ou abîmé) est rangé dans le sac sous un nouvel identifiant.
         *
         * @param replaced l'objet qui a été posé dans l'atelier
         * @param lostPower vrai si des effets ont baissé
         */
        record Forged(Item item, ItemId replaced, Forgemagic.Outcome outcome, boolean lostPower) implements Outcome {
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
        OptionalInt forgedType = jobs.catalog().forgedItemType(skillId);
        if (forgedType.isPresent()) {
            return forge(characterId, skillId, forgedType.getAsInt(), ingredients);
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

    /**
     * Forgemagie : un objet du type de l'atelier et une rune ou une potion, un exemplaire de chaque. Une
     * combinaison qui ne convient pas ne consomme rien.
     */
    private Outcome forge(CharacterId characterId, int skillId, int itemType, Map<ItemId, Integer> ingredients) {
        Inventory inventory = inventories.of(characterId);
        List<Item> placed = new ArrayList<>();
        for (Map.Entry<ItemId, Integer> ingredient : ingredients.entrySet()) {
            Optional<Item> item = inventory.find(ingredient.getKey()).filter(found -> !found.isEquipped());
            if (item.isEmpty() || ingredient.getValue() != 1) {
                return new Outcome.MissingIngredients();
            }
            placed.add(item.get());
        }
        Optional<Item> target = placed.stream().filter(item -> item.template().typeId() == itemType).findFirst();
        Optional<Item> magic = placed.stream().filter(item -> target.isEmpty() || !item.equals(target.get()))
                .findFirst();
        if (placed.size() != 2 || target.isEmpty() || magic.isEmpty()) {
            return new Outcome.NoRecipe();
        }
        JobSkill skill = jobs.catalog().skill(skillId).orElseThrow();
        int level = jobs.of(characterId).find(skill.jobId()).orElseThrow().level();
        Item item = target.get();
        int magicTemplate = magic.get().template().id();
        Optional<ForgeRune> rune = jobs.catalog().rune(magicTemplate);
        Optional<ForgePotion> potion = jobs.catalog().potion(magicTemplate);
        Forgemagic.Result result;
        if (rune.isPresent()) {
            result = forgemagic().applyRune(item.template(), item.effects(), rune.get(), random);
        } else if (potion.isPresent()) {
            Optional<List<ItemEffect>> changed = Forgemagic.withPotion(item.effects(), potion.get());
            if (changed.isEmpty()) {
                return new Outcome.NoRecipe();
            }
            boolean success = random.nextInt(100)
                    < Forgemagic.potionChance(level, item.template().level(), potion.get());
            result = success ? new Forgemagic.Result(Forgemagic.Outcome.CRITICAL_SUCCESS, changed.get(), false)
                    : new Forgemagic.Result(Forgemagic.Outcome.FAILURE, item.effects(), false);
        } else {
            return new Outcome.NoRecipe();
        }
        List<InventoryChange> consumed = new ArrayList<>(inventory.remove(magic.get().id(), 1).orElseThrow());
        consumed.addAll(inventory.remove(item.id(), 1).orElseThrow());
        Inventory before = inventories.apply(characterId, inventory, consumed);
        Inventory after = inventories.apply(characterId, before, before.add(item.template(), 1, result.effects()));
        Item forged = after.items().stream()
                .filter(stack -> stack.stacksWith(item.template(), result.effects()))
                .findFirst()
                .orElseThrow();
        jobs.gainExperience(characterId, skill.jobId(), FORGE_EXPERIENCE);
        return new Outcome.Forged(forged, item.id(), result.outcome(), result.lostPower());
    }

    private Forgemagic forgemagic() {
        Forgemagic rules = forgemagic;
        if (rules == null) {
            rules = new Forgemagic(jobs.catalog().runes(), forgemagicRate);
            forgemagic = rules;
        }
        return rules;
    }
}
