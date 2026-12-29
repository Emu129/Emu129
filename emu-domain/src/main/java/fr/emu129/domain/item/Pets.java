package fr.emu129.domain.item;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * La vie des familiers : repas, monstres dévorés, oublis, défaites, mort et résurrection. L'état d'un familier est dans
 * ses effets, comme le client 1.29.1 les lit : points de vie (800), corpulence (806), dernier repas (807 et 808) et
 * monstres dévorés (717). Chaque opération décrit les changements d'inventaire, sans rien modifier.
 */
public final class Pets {

    public static final int LIFE_EFFECT = 800;
    public static final int CORPULENCE_EFFECT = 806;
    public static final int LAST_FOOD_EFFECT = 807;
    public static final int LAST_MEAL_EFFECT = LivingItem.LAST_MEAL_EFFECT;
    /** Monstres dévorés, par espèce. Rangé comme un bonus de sort : l'espèce, puis l'espèce plus le nombre. */
    public static final int DEVOURED_EFFECT = 717;

    /** « Capacités accrues » : une potion Eupéoh lui permet de dépasser d'un dixième ses maximums. */
    public static final int ENHANCED_EFFECT = 940;
    private static final int ENHANCED_PERCENT = 110;

    /** Poudre d'Eniripsa : rend un point de vie au familier porté. */
    public static final int HEALING_POWDER = 2239;
    /** Poudre de résurrection : ramène un fantôme à la vie, auprès de ceux qui savent s'en servir. */
    public static final int RESURRECTION_POWDER = 8012;
    /**
     * Doro le Blak et Oshima, à qui le client propose « Ressusciter un familier », et Oshimo, qui le fait par son
     * échange contre une poudre d'Eniripsa.
     */
    private static final Map<Integer, Integer> RESURRECTION_NPCS = Map.of(1076, RESURRECTION_POWDER,
            753, RESURRECTION_POWDER, 297, HEALING_POWDER);

    static final int MAX_LIFE = 10;
    /** Il faut trois repas pour gagner un cran de bonus. */
    static final int MEALS_PER_GAIN = 3;

    private Pets() {
    }

    /** Corpulence, dans l'effet 806. */
    public enum Corpulence {
        NORMAL, FAT, LEAN;

        public static Corpulence of(ItemEffect effect) {
            return effect.min() == FAT.ordinal() ? FAT : effect.min() == LEAN.ordinal() ? LEAN : NORMAL;
        }
    }

    /** Ce que le joueur apprend de son familier. */
    public enum Reaction {
        HAPPY, ENJOYED, NOT_HUNGRY, INDIGESTION, RECOVERED, SLIMMED, STUFFED_WHILE_LEAN,
        FORGOTTEN, FORGOTTEN_WHILE_FAT, FORGOTTEN_WHILE_LEAN, DIED
    }

    /** Des changements d'inventaire et les réactions à montrer, dans l'ordre. */
    public record Outcome(List<InventoryChange> changes, List<Reaction> reactions) {

        static final Outcome NOTHING = new Outcome(List.of(), List.of());

        public Outcome {
            changes = List.copyOf(changes);
            reactions = List.copyOf(reactions);
        }
    }

    public static boolean resurrectsPets(int npcTemplateId) {
        return RESURRECTION_NPCS.containsKey(npcTemplateId);
    }

    /** Modèle de la poudre que demande ce PNJ pour ressusciter un familier. */
    public static int resurrectionPowder(int npcTemplateId) {
        return RESURRECTION_NPCS.get(npcTemplateId);
    }

    public static int monsterOf(ItemEffect devoured) {
        return devoured.min();
    }

    public static int countOf(ItemEffect devoured) {
        return devoured.max() - devoured.min();
    }

    /** Le familier porté, si on sait l'élever. */
    public static Optional<Item> worn(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.PET).filter(pet -> pet.template().diet().isPresent());
    }

    /**
     * Donne un exemplaire d'un objet du sac au familier porté : une ressource qu'il aime, ou de la poudre d'Eniripsa.
     * Celui qui n'a jamais faim mange toute la pile, tant qu'elle lui profite.
     *
     * @return vide s'il n'en veut pas : la ressource reste dans le sac
     */
    public static Optional<Outcome> feed(Inventory inventory, ItemId foodId, Instant now,
                                         LivingItems.TemplateLookup templates) {
        Optional<Item> pet = worn(inventory);
        Optional<Item> food = inventory.find(foodId).filter(Item::canLeaveBag);
        if (pet.isEmpty() || food.isEmpty()) {
            return Optional.empty();
        }
        State state = new State(pet.get());
        ItemTemplate given = food.get().template();
        int eaten = 1;
        if (given.id() == HEALING_POWDER) {
            if (!state.mortal() || state.life >= state.maxLife()) {
                return Optional.empty();
            }
            state.life++;
            state.reactions.add(Reaction.ENJOYED);
        } else {
            Optional<PetFood> meal = state.diet.mealOf(given);
            if (meal.isEmpty()) {
                return Optional.empty();
            }
            if (state.diet.mealTimes().isEmpty()) {
                eaten = state.feast(meal.get(), food.get().quantity());
                if (eaten == 0) {
                    return Optional.empty();
                }
            } else {
                state.eat(given.id(), meal.get(), now);
            }
        }
        List<InventoryChange> changes = new ArrayList<>(inventory.remove(foodId, eaten).orElseThrow());
        changes.addAll(state.changes(templates));
        return Optional.of(new Outcome(changes, state.reactions));
    }

    /**
     * Ce familier rend les ressources qui l'ont fait grandir, et perd les bonus qu'elles lui ont donnés. Seul celui qui
     * n'a jamais faim s'en souvient : chacune lui a donné un cran.
     *
     * @return vide s'il n'a rien à rendre
     */
    public static List<InventoryChange> giveBack(Inventory inventory, Item pet, LivingItems.TemplateLookup templates) {
        Optional<PetDiet> diet = pet.template().diet().filter(known -> known.mealTimes().isEmpty());
        if (diet.isEmpty()) {
            return List.of();
        }
        List<ItemEffect> effects = new ArrayList<>(pet.effects());
        List<InventoryChange> changes = new ArrayList<>();
        for (PetFood food : diet.get().foods()) {
            Optional<ItemTemplate> given = food.kind() == PetFood.Kind.ITEM ? templates.find(food.foodId()) : Optional.empty();
            int meals = value(effects, food.effectId()).orElse(0) / PetDiet.gainOf(food.effectId());
            if (given.isPresent() && meals > 0) {
                effects.removeIf(effect -> effect.effectId() == food.effectId());
                changes.addAll(inventory.add(given.get(), meals, given.get().effects()));
            }
        }
        if (!changes.isEmpty()) {
            changes.addFirst(new InventoryChange.EffectsChanged(pet.id(), effects));
        }
        return changes;
    }

    /** Le familier porté est de cette espèce, et n'a pas encore reçu sa dose d'Eupéoh. */
    public static boolean canBeEnhanced(Inventory inventory, int petTemplateId) {
        return worn(inventory).filter(pet -> pet.template().id() == petTemplateId && !enhanced(pet.effects()))
                .isPresent();
    }

    /** Donne sa dose d'Eupéoh au familier porté : ses maximums montent d'un dixième, pour toujours. */
    public static List<InventoryChange> enhance(Inventory inventory, int petTemplateId) {
        if (!canBeEnhanced(inventory, petTemplateId)) {
            return List.of();
        }
        Item pet = worn(inventory).orElseThrow();
        List<ItemEffect> effects = new ArrayList<>(pet.effects());
        effects.add(ItemEffect.fixed(ENHANCED_EFFECT, 1));
        return List.of(new InventoryChange.EffectsChanged(pet.id(), effects));
    }

    private static boolean enhanced(List<ItemEffect> effects) {
        return effects.stream().anyMatch(effect -> effect.effectId() == ENHANCED_EFFECT);
    }

    /** Le familier porté dévore l'âme des monstres vaincus, s'il aime ces espèces. */
    public static Outcome devour(Inventory inventory, Map<Integer, Integer> defeated) {
        Optional<Item> pet = worn(inventory);
        if (pet.isEmpty()) {
            return Outcome.NOTHING;
        }
        State state = new State(pet.get());
        boolean devoured = false;
        for (PetFood food : state.diet.foods()) {
            int count = defeated.getOrDefault(food.foodId(), 0);
            if (food.kind() == PetFood.Kind.MONSTER && count > 0) {
                state.devour(food, count);
                devoured = true;
            }
        }
        return devoured ? new Outcome(List.of(new InventoryChange.EffectsChanged(pet.get().id(), state.effects())),
                List.of()) : Outcome.NOTHING;
    }

    /** Son maître a perdu un combat : le familier porté perd un point de vie, et meurt au dernier. */
    public static Outcome loseFight(Inventory inventory, LivingItems.TemplateLookup templates) {
        Optional<Item> pet = worn(inventory);
        if (pet.isEmpty() || pet.get().template().diet().orElseThrow().ghostTemplateId().isEmpty()) {
            return Outcome.NOTHING;
        }
        State state = new State(pet.get());
        state.hurt();
        return new Outcome(state.changes(templates), state.reactions);
    }

    /**
     * Au retour de son maître : les familiers oubliés en pâtissent (une seule fois, quelle que soit la durée de
     * l'absence), et celui qu'il porte lui fait la fête si tout va bien.
     */
    public static Outcome welcome(Inventory inventory, Instant now, LivingItems.TemplateLookup templates) {
        List<InventoryChange> changes = new ArrayList<>();
        List<Reaction> reactions = new ArrayList<>();
        for (Item item : inventory.items()) {
            if (item.template().diet().isEmpty()) {
                continue;
            }
            State state = new State(item);
            if (state.forgotten(now)) {
                state.starve(now);
                changes.addAll(state.changes(templates));
                reactions.addAll(state.reactions);
            } else if (item.slot().isPresent()) {
                reactions.add(Reaction.HAPPY);
            }
        }
        return new Outcome(changes, reactions);
    }

    /** Le familier que redevient ce fantôme, avec les bonus qu'il avait et un point de vie ; vide si ce n'en est pas un. */
    public static Optional<ItemDraft> revived(Item ghost, LivingItems.TemplateLookup templates) {
        return value(ghost.effects(), ItemEffect.GHOST_OF).stream().boxed().findFirst().flatMap(templates::find)
                .map(template -> {
                    List<ItemEffect> effects = new ArrayList<>(ghost.effects().stream()
                            .filter(effect -> !Set.of(ItemEffect.GHOST_OF, LIFE_EFFECT, CORPULENCE_EFFECT,
                                    LAST_MEAL_EFFECT, ItemEffect.PET_MEALS).contains(effect.effectId())).toList());
                    effects.add(ItemEffect.fixed(LIFE_EFFECT, 1));
                    return new ItemDraft(template, 1, Optional.empty(), effects);
                });
    }

    private static OptionalInt value(List<ItemEffect> effects, int effectId) {
        return effects.stream().filter(effect -> effect.effectId() == effectId).mapToInt(ItemEffect::min).findFirst();
    }

    /** Un familier en train de changer. */
    private static final class State {

        private final Item item;
        private final PetDiet diet;
        private final List<ItemEffect> effects;
        private final List<Reaction> reactions = new ArrayList<>();
        private int life;
        private Corpulence corpulence;
        private int meals;

        private State(Item item) {
            this.item = item;
            this.diet = item.template().diet().orElseThrow();
            this.effects = new ArrayList<>(item.effects());
            this.life = value(effects, LIFE_EFFECT).orElse(MAX_LIFE);
            this.corpulence = effects.stream().filter(effect -> effect.effectId() == CORPULENCE_EFFECT)
                    .map(Corpulence::of).findFirst().orElse(Corpulence.NORMAL);
            this.meals = value(effects, ItemEffect.PET_MEALS).orElse(0);
        }

        private boolean mortal() {
            return diet.ghostTemplateId().isPresent();
        }

        private int maxLife() {
            return value(item.template().effects(), LIFE_EFFECT).orElse(MAX_LIFE);
        }

        private Optional<Duration> fasting(Instant now) {
            return value(effects, LAST_MEAL_EFFECT).stream().boxed().findFirst()
                    .map(minutes -> Duration.between(Instant.ofEpochSecond(minutes * 60L), now));
        }

        /** Un familier qui n'a encore jamais mangé n'attend rien. */
        private boolean forgotten(Instant now) {
            return diet.mealTimes().isPresent()
                    && fasting(now).filter(time -> time.compareTo(diet.mealTimes().get().max()) > 0).isPresent();
        }

        private void starve(Instant now) {
            switch (corpulence) {
                case NORMAL -> {
                    corpulence = Corpulence.LEAN;
                    reactions.add(Reaction.FORGOTTEN);
                }
                case FAT -> {
                    corpulence = Corpulence.NORMAL;
                    weaken();
                    reactions.add(Reaction.FORGOTTEN_WHILE_FAT);
                }
                default -> {
                    reactions.add(Reaction.FORGOTTEN_WHILE_LEAN);
                    hurt();
                }
            }
            ateAt(now);
        }

        private void eat(int foodTemplateId, PetFood food, Instant now) {
            if (forgotten(now)) {
                starve(now);
                reactions.clear();
                if (life <= 0) {
                    reactions.add(Reaction.DIED);
                    return;
                }
            }
            boolean hungry = fasting(now).map(time -> time.compareTo(diet.mealTimes().orElseThrow().min()) >= 0)
                    .orElse(true);
            boolean digested = true;
            if (corpulence == Corpulence.LEAN) {
                corpulence = Corpulence.NORMAL;
                reactions.add(hungry ? Reaction.RECOVERED : Reaction.STUFFED_WHILE_LEAN);
            } else if (hungry) {
                reactions.add(corpulence == Corpulence.FAT ? Reaction.SLIMMED : Reaction.ENJOYED);
                corpulence = Corpulence.NORMAL;
            } else if (corpulence == Corpulence.NORMAL) {
                corpulence = Corpulence.FAT;
                reactions.add(Reaction.NOT_HUNGRY);
            } else {
                digested = false;
                reactions.add(Reaction.INDIGESTION);
                hurt();
            }
            ateAt(now);
            set(ItemEffect.fixed(LAST_FOOD_EFFECT, foodTemplateId));
            if (digested && ++meals >= MEALS_PER_GAIN) {
                meals = 0;
                strengthen(food.effectId(), 1);
            }
        }

        private void devour(PetFood food, int count) {
            int before = effects.stream()
                    .filter(effect -> effect.effectId() == DEVOURED_EFFECT && monsterOf(effect) == food.foodId())
                    .mapToInt(Pets::countOf).findFirst().orElse(0);
            int after = before + count;
            effects.removeIf(effect -> effect.effectId() == DEVOURED_EFFECT && monsterOf(effect) == food.foodId());
            effects.add(new ItemEffect(DEVOURED_EFFECT, food.foodId(), food.foodId() + after));
            strengthen(food.effectId(), after / food.quantity() - before / food.quantity());
        }

        /** Il n'a jamais faim : chaque ressource lui donne un cran, et il laisse celles qui ne lui apporteraient rien. */
        private int feast(PetFood food, int offered) {
            int gain = PetDiet.gainOf(food.effectId());
            int eaten = Math.min(offered, room(food.effectId()) / gain);
            if (eaten > 0) {
                strengthen(food.effectId(), eaten);
                reactions.add(Reaction.ENJOYED);
            }
            return eaten;
        }

        /** Ce que ce bonus peut encore gagner, sans dépasser son maximum ni la puissance du familier. */
        private int room(int effectId) {
            int room = raised(diet.power()) - effects.stream().filter(effect -> diet.raises(effect.effectId()))
                    .mapToInt(effect -> effect.min() * PetDiet.weightOf(effect.effectId())).sum();
            int current = value(effects, effectId).orElse(0);
            int highest = item.template().effects().stream().filter(effect -> effect.effectId() == effectId)
                    .mapToInt(effect -> raised(effect.max())).findFirst().orElse(Integer.MAX_VALUE);
            return Math.max(0, Math.min(highest - current, room / PetDiet.weightOf(effectId)));
        }

        /** Monte un bonus de quelques crans, autant qu'il le peut encore. */
        private void strengthen(int effectId, int steps) {
            int gained = Math.min(steps * PetDiet.gainOf(effectId), room(effectId));
            if (gained > 0) {
                set(ItemEffect.fixed(effectId, value(effects, effectId).orElse(0) + gained));
            }
        }

        private int raised(int highest) {
            return enhanced(effects) ? highest * ENHANCED_PERCENT / 100 : highest;
        }

        /** Il perd un cran de son bonus le plus haut. */
        private void weaken() {
            effects.stream().filter(effect -> diet.raises(effect.effectId()))
                    .max(Comparator.comparingInt(ItemEffect::min))
                    .ifPresent(best -> {
                        int left = best.min() - PetDiet.gainOf(best.effectId());
                        effects.remove(best);
                        if (left > 0) {
                            effects.add(ItemEffect.fixed(best.effectId(), left));
                        }
                    });
        }

        private void hurt() {
            if (mortal() && --life <= 0) {
                life = 0;
                reactions.add(Reaction.DIED);
            }
        }

        private void ateAt(Instant now) {
            set(ItemEffect.fixed(LAST_MEAL_EFFECT, Math.toIntExact(now.getEpochSecond() / 60)));
        }

        /** Remplace cet effet à sa place, ou l'ajoute à la fin. */
        private void set(ItemEffect effect) {
            for (int index = 0; index < effects.size(); index++) {
                if (effects.get(index).effectId() == effect.effectId()) {
                    effects.set(index, effect);
                    return;
                }
            }
            effects.add(effect);
        }

        private List<ItemEffect> effects() {
            if (mortal()) {
                set(ItemEffect.fixed(LIFE_EFFECT, life));
            }
            if (diet.mealTimes().isPresent()) {
                set(ItemEffect.fixed(CORPULENCE_EFFECT, corpulence.ordinal()));
                set(ItemEffect.fixed(ItemEffect.PET_MEALS, meals));
            }
            return effects;
        }

        /** Le familier dans son nouvel état ; mort, son fantôme prend sa place dans le sac. */
        private List<InventoryChange> changes(LivingItems.TemplateLookup templates) {
            List<ItemEffect> after = effects();
            Optional<ItemTemplate> ghost = life > 0 ? Optional.empty()
                    : templates.find(diet.ghostTemplateId().orElseThrow());
            if (ghost.isEmpty()) {
                return List.of(new InventoryChange.EffectsChanged(item.id(), after));
            }
            set(ItemEffect.fixed(ItemEffect.GHOST_OF, item.template().id()));
            return List.of(new InventoryChange.Deleted(item.id()), new InventoryChange.Created(
                    new ItemDraft(ghost.get(), item.quantity(), Optional.empty(), after)));
        }
    }
}
