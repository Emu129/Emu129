package fr.emu129.application.service.encyclopedia;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.encyclopedia.BrowseEncyclopediaUseCase;
import fr.emu129.application.port.out.EncyclopediaSource;
import fr.emu129.application.port.out.EncyclopediaSource.DropRow;
import fr.emu129.application.port.out.EncyclopediaSource.DungeonRow;
import fr.emu129.application.port.out.EncyclopediaSource.EffectRow;
import fr.emu129.application.port.out.EncyclopediaSource.GradeRow;
import fr.emu129.application.port.out.EncyclopediaSource.IngredientRow;
import fr.emu129.application.port.out.EncyclopediaSource.ItemRow;
import fr.emu129.application.port.out.EncyclopediaSource.ItemTypeRow;
import fr.emu129.application.port.out.EncyclopediaSource.MonsterRow;
import fr.emu129.application.port.out.EncyclopediaSource.SetRow;
import fr.emu129.application.port.out.EncyclopediaSource.Snapshot;
import fr.emu129.application.port.out.EncyclopediaSource.SpawnRow;
import fr.emu129.application.port.out.EncyclopediaTexts;

/**
 * L'encyclopédie, tirée de la base monde au premier besoin puis gardée en mémoire : la base monde ne change pas
 * tant que le serveur tourne.
 */
public final class EncyclopediaService implements BrowseEncyclopediaUseCase {

    private static final String UNCLASSIFIED = "Non classé";
    /** Familles de types (super types du client) dans l'ordre des menus. */
    private static final Map<Integer, String> CATEGORIES = Map.ofEntries(
            Map.entry(1, "Équipements"), Map.entry(3, "Équipements"), Map.entry(4, "Équipements"),
            Map.entry(5, "Équipements"), Map.entry(7, "Équipements"), Map.entry(10, "Équipements"),
            Map.entry(11, "Équipements"), Map.entry(13, "Équipements"),
            Map.entry(2, "Armes"), Map.entry(8, "Armes"),
            Map.entry(12, "Familiers et montures"), Map.entry(21, "Familiers et montures"),
            Map.entry(6, "Consommables"), Map.entry(16, "Consommables"), Map.entry(17, "Consommables"),
            Map.entry(18, "Consommables"), Map.entry(19, "Consommables"),
            Map.entry(9, "Ressources"));
    private static final List<String> CATEGORY_ORDER = List.of("Équipements", "Armes", "Familiers et montures",
            "Consommables", "Ressources", "Divers");

    private final EncyclopediaSource source;
    private final EncyclopediaTexts texts;
    private volatile Index index;

    public EncyclopediaService(EncyclopediaSource source, EncyclopediaTexts texts) {
        this.source = Objects.requireNonNull(source, "source");
        this.texts = Objects.requireNonNull(texts, "texts");
    }

    @Override
    public Filters filters() {
        Index current = index();
        return new Filters(current.families, current.typeViews);
    }

    @Override
    public Page<MonsterSummary> monsters(String query, String family, int page) {
        Index current = index();
        Predicate<MonsterSummary> named = named(query, MonsterSummary::name);
        Predicate<MonsterSummary> inFamily = family == null || family.isBlank() ? monster -> true
                : monster -> monster.family().equals(family);
        return page(current.monsterSummaries.stream().filter(named.and(inFamily)).toList(), page);
    }

    @Override
    public Optional<MonsterSheet> monster(int id) {
        Index current = index();
        MonsterRow monster = current.monsters.get(id);
        if (monster == null) {
            return Optional.empty();
        }
        List<Grade> grades = monster.grades().stream().map(EncyclopediaService::grade).toList();
        List<Drop> drops = current.dropsByMonster.getOrDefault(id, List.of()).stream()
                .map(drop -> drop(current, drop))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(Drop::percent).reversed())
                .toList();
        return Optional.of(new MonsterSheet(monster.id(), monster.name(), image(monster),
                family(monster.id()), monster.minKamas(),
                monster.maxKamas(), grades, drops, current.areasByMonster.getOrDefault(id, List.of()),
                links(current, dungeon -> dungeon.bosses().contains(id))));
    }

    @Override
    public Page<ItemSummary> items(String query, Integer typeId, int minLevel, int maxLevel, int page) {
        Index current = index();
        Predicate<ItemRow> filter = named(query, ItemRow::name);
        if (typeId != null) {
            filter = filter.and(item -> item.typeId() == typeId);
        }
        int lowest = Math.max(0, minLevel);
        int highest = maxLevel <= 0 ? Integer.MAX_VALUE : maxLevel;
        filter = filter.and(item -> item.level() >= lowest && item.level() <= highest);
        return page(current.sortedItems.stream().filter(filter).map(item -> summary(current, item)).toList(), page);
    }

    @Override
    public Optional<ItemSheet> item(int id) {
        Index current = index();
        ItemRow item = current.items.get(id);
        if (item == null) {
            return Optional.empty();
        }
        List<String> effects = effects(item.effects());
        List<String> conditions = ItemConditionText.lines(item.condition(),
                other -> Optional.ofNullable(current.items.get(other)).map(ItemRow::name).orElse("l'objet " + other));
        Link set = Optional.ofNullable(current.setByItem.get(id)).map(row -> new Link(row.id(), row.name(), ""))
                .orElse(null);
        Recipe recipe = null;
        List<IngredientRow> ingredients = current.recipes.getOrDefault(id, List.of());
        if (!ingredients.isEmpty()) {
            recipe = new Recipe(current.recipeJobs.getOrDefault(id, ""), ingredients.stream()
                    .filter(ingredient -> current.items.containsKey(ingredient.ingredientId()))
                    .map(ingredient -> new Ingredient(ingredient.ingredientId(),
                            current.items.get(ingredient.ingredientId()).name(),
                            itemImage(ingredient.ingredientId()), ingredient.quantity()))
                    .toList());
        }
        List<Link> usedIn = current.usedIn.getOrDefault(id, List.of()).stream()
                .map(current.items::get).filter(Objects::nonNull)
                .sorted(Comparator.comparing(ItemRow::level).thenComparing(row -> simplified(row.name())))
                .map(row -> new Link(row.id(), row.name(), itemImage(row.id())))
                .toList();
        List<Drop> droppedBy = current.dropsByItem.getOrDefault(id, List.of()).stream()
                .map(drop -> drop(current, drop))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(Drop::percent).reversed())
                .toList();
        return Optional.of(new ItemSheet(item.id(), item.name(), itemImage(id), typeName(current, item),
                item.level(), item.weight(), item.price(), texts.itemDescription(id).orElse(""), effects, conditions, set,
                recipe, usedIn, droppedBy, links(current, dungeon -> dungeon.keyItemId() == id)));
    }

    @Override
    public Page<ItemSetSummary> sets(String query, int page) {
        Index current = index();
        return page(current.setSummaries.stream().filter(named(query, ItemSetSummary::name)).toList(), page);
    }

    @Override
    public Optional<ItemSetSheet> set(int id) {
        Index current = index();
        SetRow set = current.sets.get(id);
        if (set == null) {
            return Optional.empty();
        }
        List<ItemSummary> items = set.itemIds().stream().map(current.items::get).filter(Objects::nonNull)
                .map(item -> summary(current, item)).toList();
        List<SetBonus> bonuses = new TreeMap<>(set.bonuses()).entrySet().stream()
                .map(entry -> new SetBonus(entry.getKey(), effects(entry.getValue())))
                .filter(bonus -> !bonus.effects().isEmpty())
                .toList();
        return Optional.of(new ItemSetSheet(set.id(), set.name(), setLevel(current, set), items, bonuses));
    }

    @Override
    public Page<DungeonSummary> dungeons(String query, int page) {
        Index current = index();
        Predicate<DungeonRow> named = named(query, dungeon -> Stream.concat(Stream.of(dungeon.name()),
                monsters(current, dungeon.bosses()).stream().map(DungeonMonster::name))
                .collect(Collectors.joining("\n")));
        return page(current.dungeons.stream().filter(named).map(dungeon -> new DungeonSummary(dungeon.id(),
                dungeon.name(), dungeon.level(), monsters(current, dungeon.bosses()))).toList(), page);
    }

    @Override
    public Optional<DungeonSheet> dungeon(int id) {
        Index current = index();
        return current.dungeons.stream().filter(dungeon -> dungeon.id() == id).findFirst().map(dungeon -> {
            Optional<ItemSheet> key = item(dungeon.keyItemId());
            return new DungeonSheet(id, dungeon.name(), dungeon.level(), dungeon.freeOrder(),
                    key.map(item -> new Link(item.id(), item.name(), item.image())).orElse(null),
                    key.map(ItemSheet::recipe).orElse(null),
                    new Place(dungeon.entrance().x(), dungeon.entrance().y(), dungeon.entrance().area()),
                    monsters(current, dungeon.bosses()),
                    dungeon.rooms().stream().map(room -> monsters(current, room)).toList(),
                    dungeon.bosses().stream().flatMap(boss -> monster(boss).stream())
                            .flatMap(boss -> boss.drops().stream()).toList());
        });
    }

    /** Les donjons qui conviennent, du plus facile au plus dur. */
    private static List<Link> links(Index index, Predicate<DungeonRow> wanted) {
        return index.dungeons.stream().filter(wanted)
                .map(dungeon -> new Link(dungeon.id(), dungeon.name(), "")).toList();
    }

    /** Du plus fort au plus faible. */
    private static List<DungeonMonster> monsters(Index index, List<Integer> ids) {
        return ids.stream().map(index.monsters::get).filter(Objects::nonNull)
                .map(monster -> new DungeonMonster(monster.id(), monster.name().strip(), image(monster),
                        monster.grades().stream().mapToInt(GradeRow::level).min().orElse(0),
                        monster.grades().stream().mapToInt(GradeRow::level).max().orElse(0)))
                .sorted(Comparator.comparingInt(DungeonMonster::maxLevel).reversed()
                        .thenComparing(monster -> simplified(monster.name())))
                .toList();
    }

    private Index index() {
        Index current = index;
        if (current == null) {
            synchronized (this) {
                current = index;
                if (current == null) {
                    current = new Index(source.load());
                    index = current;
                }
            }
        }
        return current;
    }

    private String family(int monsterId) {
        return texts.monsterFamily(monsterId).filter(name -> !name.isBlank()).orElse(UNCLASSIFIED);
    }

    private List<String> effects(List<EffectRow> rows) {
        return rows.stream().map(row -> texts.effect(row.effectId(), row.min(), row.max()))
                .flatMap(Optional::stream).toList();
    }

    private static Grade grade(GradeRow row) {
        return new Grade(row.grade(), row.level(), row.life(), row.actionPoints(), row.movementPoints(),
                row.initiative(), row.experience(), List.of(row.resistNeutral(), row.resistEarth(),
                row.resistFire(), row.resistWater(), row.resistAir()), row.dodgeActionPoints(),
                row.dodgeMovementPoints());
    }

    private Drop drop(Index index, DropRow row) {
        ItemRow item = index.items.get(row.itemId());
        MonsterRow monster = index.monsters.get(row.monsterId());
        if (item == null || monster == null) {
            return null;
        }
        return new Drop(item.id(), item.name(), itemImage(item.id()), monster.id(), monster.name(),
                image(monster), row.percent(), row.threshold(), row.maxPerFight());
    }

    private ItemSummary summary(Index index, ItemRow item) {
        return new ItemSummary(item.id(), item.name(), typeName(index, item), item.level(), itemImage(item.id()));
    }

    private String itemImage(int itemId) {
        return texts.itemImage(itemId).orElse("");
    }

    private static String image(MonsterRow monster) {
        return monster.gfxId() > 0 ? "artworks/" + monster.gfxId() : "";
    }

    private static String typeName(Index index, ItemRow item) {
        ItemTypeRow type = index.types.get(item.typeId());
        return type == null ? "" : type.name();
    }

    private static int setLevel(Index index, SetRow set) {
        return set.itemIds().stream().map(index.items::get).filter(Objects::nonNull).mapToInt(ItemRow::level)
                .max().orElse(0);
    }

    private static <T> Predicate<T> named(String query, Function<T, String> name) {
        if (query == null || query.isBlank()) {
            return value -> true;
        }
        String wanted = simplified(query);
        return value -> simplified(name.apply(value)).contains(wanted);
    }

    private static <T> Page<T> page(List<T> all, int page) {
        int pageCount = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.min(Math.max(1, page), pageCount);
        int from = (current - 1) * PAGE_SIZE;
        return new Page<>(all.subList(from, Math.min(all.size(), from + PAGE_SIZE)), current, pageCount,
                all.size());
    }

    static String simplified(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .strip();
    }

    private static String category(int superTypeId) {
        return CATEGORIES.getOrDefault(superTypeId, "Divers");
    }

    /** Ce que la base monde contient, rangé pour répondre vite. */
    private final class Index {

        final Map<Integer, MonsterRow> monsters = new LinkedHashMap<>();
        final Map<Integer, ItemRow> items = new LinkedHashMap<>();
        final Map<Integer, ItemTypeRow> types = new LinkedHashMap<>();
        final Map<Integer, SetRow> sets = new LinkedHashMap<>();
        final Map<Integer, SetRow> setByItem = new LinkedHashMap<>();
        final Map<Integer, List<DropRow>> dropsByMonster;
        final Map<Integer, List<DropRow>> dropsByItem;
        final Map<Integer, List<IngredientRow>> recipes;
        final Map<Integer, List<Integer>> usedIn;
        final Map<Integer, String> recipeJobs;
        final Map<Integer, List<String>> areasByMonster;
        final List<MonsterSummary> monsterSummaries;
        final List<ItemRow> sortedItems;
        final List<ItemSetSummary> setSummaries;
        final List<String> families;
        final List<ItemTypeView> typeViews;
        final List<DungeonRow> dungeons;

        Index(Snapshot snapshot) {
            snapshot.monsters().forEach(monster -> monsters.put(monster.id(), monster));
            snapshot.items().forEach(item -> items.put(item.id(), item));
            snapshot.itemTypes().forEach(type -> types.put(type.id(), type));
            snapshot.sets().forEach(set -> {
                sets.put(set.id(), set);
                set.itemIds().forEach(item -> setByItem.putIfAbsent(item, set));
            });
            dropsByMonster = snapshot.drops().stream().collect(Collectors.groupingBy(DropRow::monsterId));
            dropsByItem = snapshot.drops().stream().collect(Collectors.groupingBy(DropRow::itemId));
            recipes = snapshot.ingredients().stream().collect(Collectors.groupingBy(IngredientRow::itemId));
            usedIn = snapshot.ingredients().stream().collect(Collectors.groupingBy(IngredientRow::ingredientId,
                    Collectors.mapping(IngredientRow::itemId, Collectors.toList())));
            recipeJobs = snapshot.recipeJobs();
            Map<Integer, LinkedHashSet<String>> areas = new LinkedHashMap<>();
            snapshot.spawns().stream()
                    .sorted(Comparator.comparing((SpawnRow spawn) -> simplified(spawn.subAreaName())))
                    .forEach(spawn -> areas.computeIfAbsent(spawn.monsterId(), key -> new LinkedHashSet<>())
                            .add(spawn.subAreaName()));
            areasByMonster = areas.entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));

            monsterSummaries = monsters.values().stream()
                    .filter(monster -> !monster.grades().isEmpty())
                    .map(monster -> new MonsterSummary(monster.id(), monster.name(), family(monster.id()),
                            monster.grades().stream().mapToInt(GradeRow::level).min().orElse(0),
                            monster.grades().stream().mapToInt(GradeRow::level).max().orElse(0),
                            image(monster)))
                    .sorted(Comparator.comparing((MonsterSummary monster) -> simplified(monster.name()))
                            .thenComparingInt(MonsterSummary::id))
                    .toList();
            families = monsterSummaries.stream().map(MonsterSummary::family).distinct()
                    .sorted(Comparator.comparing(EncyclopediaService::simplified)).toList();

            sortedItems = items.values().stream()
                    .sorted(Comparator.comparingInt(ItemRow::level).thenComparing(item -> simplified(item.name()))
                            .thenComparingInt(ItemRow::id))
                    .toList();
            Map<Integer, Long> counts = items.values().stream()
                    .collect(Collectors.groupingBy(ItemRow::typeId, Collectors.counting()));
            typeViews = types.values().stream()
                    .filter(type -> counts.containsKey(type.id()))
                    .map(type -> new ItemTypeView(type.id(), type.name(), category(type.superTypeId()),
                            counts.get(type.id()).intValue()))
                    .sorted(Comparator.comparingInt((ItemTypeView type) -> CATEGORY_ORDER.indexOf(type.category()))
                            .thenComparing(type -> simplified(type.name())))
                    .toList();

            dungeons = snapshot.dungeons().stream()
                    .sorted(Comparator.comparing((DungeonRow dungeon) -> dungeon.level() == 0)
                            .thenComparingInt(DungeonRow::level)
                            .thenComparing(dungeon -> simplified(dungeon.name())))
                    .toList();

            List<ItemSetSummary> summaries = new ArrayList<>();
            for (SetRow set : sets.values()) {
                List<Integer> known = set.itemIds().stream().filter(items::containsKey).toList();
                if (!known.isEmpty()) {
                    summaries.add(new ItemSetSummary(set.id(), set.name(), known.size(), setLevel(this, set),
                            known.stream().map(item -> itemImage(item)).filter(image -> !image.isEmpty()).toList()));
                }
            }
            summaries.sort(Comparator.comparingInt(ItemSetSummary::level)
                    .thenComparing(set -> simplified(set.name())));
            setSummaries = List.copyOf(summaries);
        }
    }
}
