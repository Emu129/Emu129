package fr.emu129.application.service.job;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.exchange.WorkshopOpening;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.service.deed.DeedAnnouncer;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.EtherealWeapon;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.Crafting;
import fr.emu129.domain.job.Crushing;
import fr.emu129.domain.job.ForgeRune;
import fr.emu129.domain.job.Forgemagic;
import fr.emu129.domain.job.JobSkill;

/**
 * Les ateliers, comme en 1.29 : on y travaille dans un métier qu'on exerce, son outil en main, avec autant de
 * cases que son niveau le permet. Les ingrédients posés sont toujours consommés, même quand la recette n'existe
 * pas ou échoue ; une recette réussie donne l'objet et de l'expérience de métier. Une rune de signature ajoute à
 * l'objet le nom de l'artisan.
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
    private final double crushingRate;
    private final DeedAnnouncer deeds = new DeedAnnouncer();
    private volatile Forgemagic forgemagic;
    private volatile Crushing crushing;

    /** Expérience de forgemage de chaque tentative. */
    static final int FORGE_EXPERIENCE = 10;
    /** Cases d'un atelier ouvert à tous. */
    static final int OPEN_SLOTS = 8;

    public Workshops(Jobs jobs, Inventories inventories, ItemTemplateRepository templates, RandomGenerator random) {
        this(jobs, inventories, templates, random, 1, 1);
    }

    /**
     * @param forgemagicRate multiplicateur des chances de réussite des runes (1 : celles d'iCore)
     * @param crushingRate   multiplicateur des runes rendues par le concasseur
     */
    public Workshops(Jobs jobs, Inventories inventories, ItemTemplateRepository templates, RandomGenerator random,
                     double forgemagicRate, double crushingRate) {
        if (forgemagicRate <= 0) {
            throw new IllegalArgumentException("Forgemagic rate must be positive: " + forgemagicRate);
        }
        this.forgemagicRate = forgemagicRate;
        this.crushingRate = crushingRate;
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Prévient listener de ce que font les personnages, pour leurs succès. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
    }

    /**
     * Ce qu'il peut faire de cet atelier : le nombre de cases de son niveau de métier, ou pourquoi il ne peut pas
     * s'en servir.
     */
    public WorkshopOpening access(CharacterId characterId, int skillId) {
        if (skillId == Crushing.SKILL) {
            return new WorkshopOpening.Opened(skillId, Crushing.SLOTS);
        }
        if (jobs.catalog().isOpenToAll(skillId)) {
            return new WorkshopOpening.Opened(skillId, OPEN_SLOTS);
        }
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

    /** Le niveau de l'artisan dans le métier de cet atelier ; 1 s'il ne l'exerce pas. */
    public int levelFor(CharacterId crafter, int skillId) {
        return jobs.catalog().skill(skillId).flatMap(skill -> jobs.of(crafter).find(skill.jobId()))
                .map(CharacterJob::level).orElse(1);
    }

    /** Vrai pour un atelier de forgemagie, qui améliore un objet au lieu d'en fabriquer un. */
    public boolean isForge(int skillId) {
        return jobs.catalog().forgedItemType(skillId).isPresent();
    }

    /** Vrai si cet atelier de forgemagie améliore les objets de ce type. */
    public boolean isForgeable(int skillId, ItemTemplate template) {
        OptionalInt type = jobs.catalog().forgedItemType(skillId);
        return type.isPresent() && type.getAsInt() == template.typeId();
    }

    /** Vrai si cet objet peut servir dans cet atelier de forgemagie : à améliorer, ou comme rune ou potion. */
    public boolean canForgeWith(int skillId, ItemTemplate template) {
        return isForgeable(skillId, template) || jobs.catalog().rune(template.id()).isPresent()
                || jobs.catalog().potion(template.id()).isPresent();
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

        /** Concasseur : les runes obtenues, chacune la pile du sac où elle est rangée et combien y ont été ajoutées. */
        record Crushed(Map<Item, Integer> runes) implements Outcome {
            public Crushed {
                runes = Map.copyOf(runes);
            }
        }

        /**
         * Ces ingrédients ne donnent rien dans cet atelier.
         *
         * @param consumed vrai s'ils sont perdus ; un atelier de forgemagie les rend
         */
        record NoRecipe(boolean consumed) implements Outcome {
        }

        /** Il n'a plus (assez de) ces ingrédients, ou en pose trop : rien n'est consommé. */
        record MissingIngredients() implements Outcome {
        }
    }

    /**
     * Ce qu'il y a à fabriquer ou à améliorer.
     *
     * @param crafter     artisan, qui gagne l'expérience et dont le nom peut signer l'objet
     * @param ingredients quantité posée de chaque objet, par propriétaire : l'artisan, et son client s'il en a un
     * @param receiver    qui reçoit l'objet
     * @param signed      vrai pour signer avec une rune de l'artisan, en plus des ingrédients et sans prendre de case
     */
    public record Order(PlayerCharacter crafter, int skillId, Map<CharacterId, Map<ItemId, Integer>> ingredients,
                        CharacterId receiver, boolean signed) {
        public Order {
            Objects.requireNonNull(crafter, "crafter");
            Objects.requireNonNull(receiver, "receiver");
            ingredients = Map.copyOf(ingredients);
        }

        /** L'artisan travaille seul, pour lui. */
        public static Order alone(PlayerCharacter crafter, int skillId, Map<ItemId, Integer> ingredients) {
            return new Order(crafter, skillId, Map.of(crafter.id(), ingredients), crafter.id(), false);
        }
    }

    /** Un objet posé dans l'atelier. */
    private record Placed(CharacterId owner, Item item, int quantity) {

        private boolean isSignature() {
            return item.template().id() == Crafting.SIGNATURE_RUNE;
        }
    }

    /** Tente une recette ou une forgemagie. */
    public Outcome craft(Order order) {
        Outcome outcome = attempt(order);
        CharacterId crafter = order.crafter().id();
        boolean forCustomer = !order.receiver().equals(crafter);
        if (outcome instanceof Outcome.Crafted && EtherealWeapon.typeRepairedBy(order.skillId()).isEmpty()) {
            deeds.announce(crafter, new Deed.ItemCrafted(forCustomer));
            if (forCustomer) {
                deeds.announce(order.receiver(), new Deed.CrafterHired());
            }
        } else if (outcome instanceof Outcome.Forged) {
            deeds.announce(crafter, new Deed.RuneMerged());
        }
        return outcome;
    }

    private Outcome attempt(Order order) {
        CharacterId crafter = order.crafter().id();
        List<Placed> placed = placedOf(order);
        long kinds = placed.stream()
                .filter(found -> !order.signed() || !found.isSignature())
                .map(found -> found.item().template().id())
                .distinct()
                .count();
        if (placed.isEmpty() || !(access(crafter, order.skillId()) instanceof WorkshopOpening.Opened granted)
                || kinds > granted.slots()) {
            return new Outcome.MissingIngredients();
        }
        if (jobs.catalog().isOpenToAll(order.skillId())) {
            return makeWithoutJob(order, placed);
        }
        JobSkill skill = jobs.catalog().skill(order.skillId()).orElseThrow();
        int level = jobs.of(crafter).find(skill.jobId()).orElseThrow().level();
        OptionalInt repairedType = EtherealWeapon.typeRepairedBy(order.skillId());
        if (repairedType.isPresent()) {
            return repair(order, skill, level, repairedType.getAsInt(), placed);
        }
        OptionalInt forgedType = jobs.catalog().forgedItemType(order.skillId());
        return forgedType.isPresent() ? forge(order, skill, level, forgedType.getAsInt(), placed)
                : make(order, skill, level, placed);
    }

    /** Brise les objets posés dans le concasseur ; les runes vont dans le sac. */
    public Outcome crush(CharacterId characterId, Map<ItemId, Integer> items) {
        List<Placed> placed = placedOf(Map.of(characterId, items));
        if (placed.isEmpty() || placed.stream().anyMatch(found -> !Crushing.accepts(found.item().template()))) {
            return new Outcome.MissingIngredients();
        }
        Crushing rules = crushing;
        if (rules == null) {
            rules = new Crushing(jobs.catalog().runes(), crushingRate);
            crushing = rules;
        }
        Map<Integer, Integer> obtained = new TreeMap<>();
        for (Placed found : placed) {
            for (int broken = 0; broken < found.quantity(); broken++) {
                rules.crush(found.item().effects(), random)
                        .forEach((templateId, count) -> obtained.merge(templateId, count, Integer::sum));
            }
        }
        consume(placed);
        Map<Item, Integer> runes = new LinkedHashMap<>();
        obtained.forEach((templateId, count) -> templates.findById(templateId)
                .ifPresent(rune -> runes.put(handOver(characterId, rune, count, rune.roll(random)), count)));
        if (!runes.isEmpty()) {
            deeds.announce(characterId, new Deed.RunesCrushed(runes.values().stream().mapToInt(count -> count).sum()));
        }
        return runes.isEmpty() ? new Outcome.NoRecipe(true) : new Outcome.Crushed(runes);
    }

    /** Vrai s'il a de quoi signer ce qu'il fabrique. */
    public boolean hasSignatureRune(CharacterId crafter) {
        return signatureRune(crafter).isPresent();
    }

    private Optional<Item> signatureRune(CharacterId crafter) {
        return inventories.of(crafter).items().stream()
                .filter(item -> item.template().id() == Crafting.SIGNATURE_RUNE && item.canLeaveBag()).findFirst();
    }

    /** Les ingrédients d'une commande, et la rune de l'artisan s'il signe. */
    private List<Placed> placedOf(Order order) {
        List<Placed> placed = placedOf(order.ingredients());
        if (order.signed() && !placed.isEmpty() && placed.stream().noneMatch(Placed::isSignature)) {
            Optional<Item> rune = signatureRune(order.crafter().id());
            if (rune.isEmpty()) {
                return List.of();
            }
            placed.add(new Placed(order.crafter().id(), rune.get(), 1));
        }
        return placed;
    }

    /** Les objets posés ; vide si l'un d'eux n'est plus dans le sac de son propriétaire, ou plus en assez grand nombre. */
    private List<Placed> placedOf(Map<CharacterId, Map<ItemId, Integer>> ingredients) {
        List<Placed> placed = new ArrayList<>();
        for (Map.Entry<CharacterId, Map<ItemId, Integer>> side : ingredients.entrySet()) {
            Inventory inventory = inventories.of(side.getKey());
            for (Map.Entry<ItemId, Integer> ingredient : side.getValue().entrySet()) {
                int quantity = ingredient.getValue();
                Optional<Item> item = inventory.find(ingredient.getKey())
                        .filter(found -> found.canLeaveBag() && quantity > 0 && found.quantity() >= quantity);
                if (item.isEmpty()) {
                    return List.of();
                }
                placed.add(new Placed(side.getKey(), item.get(), quantity));
            }
        }
        return placed;
    }

    private void consume(List<Placed> placed) {
        placed.stream().map(Placed::owner).distinct().forEach(owner -> {
            Inventory inventory = inventories.of(owner);
            List<InventoryChange> consumed = new ArrayList<>();
            placed.stream().filter(found -> found.owner().equals(owner)).forEach(found ->
                    consumed.addAll(inventory.remove(found.item().id(), found.quantity()).orElseThrow()));
            inventories.apply(owner, inventory, consumed);
        });
    }

    /** Range l'objet dans le sac ; renvoie la pile où il se trouve. */
    private Item handOver(CharacterId receiver, ItemTemplate template, int quantity, List<ItemEffect> effects) {
        Inventory before = inventories.of(receiver);
        return inventories.apply(receiver, before, before.add(template, quantity, effects)).items().stream()
                .filter(stack -> stack.stacksWith(template, effects))
                .findFirst()
                .orElseThrow();
    }

    /** Une recette d'un atelier ouvert à tous : elle réussit toujours et n'apprend aucun métier. */
    private Outcome makeWithoutJob(Order order, List<Placed> placed) {
        Optional<ItemTemplate> template = recipeOf(order, quantities(placed));
        consume(placed);
        return template.<Outcome>map(found -> new Outcome.Crafted(
                handOver(order.receiver(), found, 1, found.roll(random)))).orElseGet(() -> new Outcome.NoRecipe(true));
    }

    private static Map<Integer, Integer> quantities(List<Placed> placed) {
        Map<Integer, Integer> byTemplate = new HashMap<>();
        placed.stream().filter(found -> !found.isSignature())
                .forEach(found -> byTemplate.merge(found.item().template().id(), found.quantity(), Integer::sum));
        return byTemplate;
    }

    private Optional<ItemTemplate> recipeOf(Order order, Map<Integer, Integer> byTemplate) {
        OptionalInt recipe = jobs.catalog().recipe(order.skillId(), byTemplate);
        return recipe.isPresent() ? templates.findById(recipe.getAsInt()) : Optional.empty();
    }

    /** Une recette ; la rune de signature n'en fait pas partie. */
    private Outcome make(Order order, JobSkill skill, int level, List<Placed> placed) {
        Map<Integer, Integer> byTemplate = quantities(placed);
        consume(placed);
        Optional<ItemTemplate> template = recipeOf(order, byTemplate);
        if (template.isEmpty()) {
            return new Outcome.NoRecipe(true);
        }
        if (random.nextInt(100) >= Crafting.successChance(level, byTemplate.size())) {
            return new Outcome.Failed(template.get().id());
        }
        List<ItemEffect> effects = template.get().roll(random);
        if (placed.stream().anyMatch(Placed::isSignature)) {
            effects = signed(effects, ItemEffect.CRAFTED_BY, order.crafter());
        }
        Item stack = handOver(order.receiver(), template.get(), 1, effects);
        jobs.gainExperience(order.crafter().id(), skill.jobId(), Crafting.experience(level, byTemplate.size()));
        return new Outcome.Crafted(stack);
    }

    /** Le nom de l'artisan, à la place d'une signature du même genre. */
    private static List<ItemEffect> signed(List<ItemEffect> effects, int signatureEffectId, PlayerCharacter crafter) {
        List<ItemEffect> signed = new ArrayList<>(effects.stream()
                .filter(effect -> effect.effectId() != signatureEffectId).toList());
        signed.add(ItemEffect.signature(signatureEffectId, crafter.name().value()));
        return signed;
    }

    /**
     * Réparation : une arme éthérée du type de l'atelier et une potion à sa matière. La potion est toujours consommée ;
     * une réparation ratée laisse l'arme comme elle était. Une combinaison qui ne convient pas ne consomme rien.
     */
    private Outcome repair(Order order, JobSkill skill, int level, int weaponType, List<Placed> stacks) {
        List<Placed> placed = stacks.stream().map(stack -> new Placed(stack.owner(), stack.item(), 1)).toList();
        Optional<Placed> weapon = placed.stream().filter(found -> found.item().template().typeId() == weaponType)
                .findFirst();
        Optional<Placed> potion = placed.stream()
                .filter(found -> EtherealWeapon.isRepairPotion(found.item().template().id())).findFirst();
        if (placed.size() != 2 || weapon.isEmpty() || potion.isEmpty()
                || !EtherealWeapon.canRepair(weapon.get().item(), potion.get().item().template().id())) {
            return new Outcome.NoRecipe(false);
        }
        Item broken = weapon.get().item();
        if (random.nextInt(100) >= Crafting.successChance(level, placed.size())) {
            consume(List.of(potion.get()));
            return new Outcome.Failed(broken.template().id());
        }
        List<ItemEffect> effects = EtherealWeapon.repaired(broken, potion.get().item().template().id(), random);
        consume(placed);
        Item repaired = handOver(order.receiver(), broken.template(), 1, effects);
        jobs.gainExperience(order.crafter().id(), skill.jobId(), Crafting.experience(level, placed.size()));
        return new Outcome.Crafted(repaired);
    }

    /**
     * Forgemagie : un objet du type de l'atelier et une rune ou une potion, avec une rune de signature si l'artisan
     * veut signer une réussite. Une tentative n'use qu'un exemplaire de chaque ; une combinaison qui ne convient pas
     * ne consomme rien.
     */
    private Outcome forge(Order order, JobSkill skill, int level, int itemType, List<Placed> stacks) {
        List<Placed> placed = stacks.stream().map(stack -> new Placed(stack.owner(), stack.item(), 1)).toList();
        Optional<Placed> target = placed.stream().filter(found -> found.item().template().typeId() == itemType)
                .findFirst();
        List<Placed> magic = placed.stream()
                .filter(found -> !found.isSignature() && !target.equals(Optional.of(found))).toList();
        if (target.isEmpty() || magic.size() != 1) {
            return new Outcome.NoRecipe(false);
        }
        Item item = target.get().item();
        Optional<Forgemagic.Result> forged = applyMagic(item, magic.getFirst().item().template().id(), level);
        if (forged.isEmpty()) {
            return new Outcome.NoRecipe(false);
        }
        Forgemagic.Result result = forged.get();
        boolean signature = placed.stream().anyMatch(Placed::isSignature)
                && result.outcome() != Forgemagic.Outcome.FAILURE;
        List<ItemEffect> effects = signature ? signed(result.effects(), ItemEffect.MODIFIED_BY, order.crafter())
                : result.effects();
        consume(placed);
        Item changed = handOver(order.receiver(), item.template(), 1, effects);
        jobs.gainExperience(order.crafter().id(), skill.jobId(), FORGE_EXPERIENCE);
        return new Outcome.Forged(changed, item.id(), result.outcome(), result.lostPower());
    }

    /** Passe la rune ou la potion ; vide si ce n'en est pas une, ou si elle ne convient pas à l'objet. */
    private Optional<Forgemagic.Result> applyMagic(Item item, int magicTemplate, int level) {
        Optional<ForgeRune> rune = jobs.catalog().rune(magicTemplate);
        if (rune.isPresent()) {
            return Optional.of(forgemagic().applyRune(item.template(), item.effects(), rune.get(), random));
        }
        return jobs.catalog().potion(magicTemplate).flatMap(potion ->
                Forgemagic.withPotion(item.effects(), potion).map(changed -> {
                    boolean success = random.nextInt(100)
                            < Forgemagic.potionChance(level, item.template().level(), potion);
                    return success ? new Forgemagic.Result(Forgemagic.Outcome.CRITICAL_SUCCESS, changed, false)
                            : new Forgemagic.Result(Forgemagic.Outcome.FAILURE, item.effects(), false);
                }));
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
