package fr.emu129.infrastructure.persistence;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.guild.GuildEstate;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.PetDiet;
import fr.emu129.domain.item.PetFood;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.world.Appearance;

/**
 * Modèles d'objets de la base monde, avec leur panoplie, gardés en mémoire une fois lus : ils ne changent pas en
 * cours de route.
 */
public final class JdbcItemTemplateRepository implements ItemTemplateRepository {

    private static final String SELECT = """
            SELECT t.id, t.name, t.type_id, y.super_type_id, t.level, t.weight, t.price, c.expression,
                   h.template_id AS two_handed_id
            FROM item_templates t JOIN item_types y ON y.id = t.type_id
            LEFT JOIN item_template_conditions c ON c.template_id = t.id
            LEFT JOIN two_handed_weapons h ON h.template_id = t.id""";

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcItemTemplateRepository.class);

    private final JdbcTemplate jdbc;
    private final Map<Integer, ItemTemplate> cache = new ConcurrentHashMap<>();
    /** Objets d'apparat, lus au premier besoin. */
    private volatile Set<Integer> cosmetics;
    private volatile Set<Integer> targetables;
    private volatile ItemSets itemSets;
    private volatile Map<Integer, PetDiet> petDiets;

    public JdbcItemTemplateRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<ItemTemplate> findById(int id) {
        return Optional.ofNullable(findByIds(Set.of(id)).get(id));
    }

    @Override
    public List<ItemTemplate> findSoldBy(int npcTemplateId) {
        List<Integer> ids = jdbc.queryForList(
                "SELECT item_template_id FROM npc_sales WHERE npc_template_id = ? ORDER BY position",
                Integer.class, npcTemplateId);
        Map<Integer, ItemTemplate> found = findByIds(ids);
        return ids.stream().map(found::get).filter(Objects::nonNull).toList();
    }

    @Override
    public List<NpcBarter> findBartersOf(int npcTemplateId) {
        Map<Integer, Map<Integer, Integer>> costs = new HashMap<>();
        jdbc.query("""
                SELECT c.position, c.item_template_id, c.quantity FROM npc_barter_costs c
                WHERE c.npc_template_id = ?""", row -> {
            costs.computeIfAbsent(row.getInt("position"), barter -> new HashMap<>())
                    .put(row.getInt("item_template_id"), row.getInt("quantity"));
        }, npcTemplateId);
        return jdbc.query("""
                        SELECT position, item_template_id, quantity FROM npc_barters
                        WHERE npc_template_id = ? ORDER BY position""",
                (row, rowNumber) -> new NpcBarter(row.getInt("item_template_id"), row.getInt("quantity"),
                        costs.getOrDefault(row.getInt("position"), Map.of())), npcTemplateId);
    }

    @Override
    public Optional<ItemSet> findSet(int setId) {
        return Optional.ofNullable(itemSets().byId().get(setId));
    }

    @Override
    public List<ItemSet> findSetsNamed(String text) {
        return itemSets().byId().values().stream().filter(set -> set.isNamed(text))
                .sorted(Comparator.comparingInt(ItemSet::id)).toList();
    }

    /** Tous les modèles, par identifiant croissant. Lecture entière de la base : à garder par l'appelant. */
    public List<ItemTemplate> findAll() {
        return load("");
    }

    /** Modèles trouvés, par identifiant ; les inconnus sont absents. */
    public Map<Integer, ItemTemplate> findByIds(Collection<Integer> ids) {
        Map<Integer, ItemTemplate> found = new HashMap<>();
        List<Integer> missing = new ArrayList<>();
        for (Integer id : ids) {
            ItemTemplate cached = cache.get(id);
            if (cached == null) {
                missing.add(id);
            } else {
                found.put(id, cached);
            }
        }
        if (!missing.isEmpty()) {
            List<ItemTemplate> loaded = load(" WHERE t.id IN (" + SqlLists.placeholders(missing) + ")",
                    missing.toArray());
            loaded.forEach(template -> {
                cache.put(template.id(), template);
                found.put(template.id(), template);
            });
        }
        return found;
    }

    /** Panoplies dont cet objet fait partie. */
    @Override
    public List<ItemSet> findSetsContaining(int templateId) {
        return Optional.ofNullable(itemSets().byTemplate().get(templateId)).stream().toList();
    }

    @Override
    public boolean isCosmetic(int templateId) {
        Set<Integer> loaded = cosmetics;
        if (loaded == null) {
            loaded = Set.copyOf(jdbc.queryForList("SELECT template_id FROM item_cosmetics", Integer.class));
            cosmetics = loaded;
        }
        return loaded.contains(templateId);
    }

    @Override
    public boolean isTargetable(int templateId) {
        Set<Integer> loaded = targetables;
        if (loaded == null) {
            loaded = Set.copyOf(jdbc.queryForList("SELECT template_id FROM item_targetables", Integer.class));
            targetables = loaded;
        }
        return loaded.contains(templateId);
    }

    @Override
    public List<UseAction> findUseActions(int templateId) {
        Map<Integer, Integer> surprises = new HashMap<>();
        jdbc.query("SELECT gift_template_id, weight FROM item_surprises WHERE template_id = ?",
                row -> { surprises.put(row.getInt("gift_template_id"), row.getInt("weight")); }, templateId);
        List<UseAction> actions = jdbc.query("SELECT action, first_value, second_value FROM item_use_actions "
                        + "WHERE template_id = ? ORDER BY position",
                (row, rowNumber) -> useAction(templateId, row.getString("action"), row.getInt("first_value"),
                        row.getInt("second_value")), templateId)
                .stream().flatMap(Optional::stream).toList();
        List<UseAction> reading = jdbc.query("SELECT d.id, d.version, d.quest_id FROM item_documents i "
                        + "JOIN documents d ON d.id = i.document_id WHERE i.item_template_id = ?",
                (row, rowNumber) -> new UseAction.ReadDocument(JdbcDocumentRepository.document(row)), templateId);
        Stream<UseAction> surprise = surprises.isEmpty() ? Stream.empty() : Stream.of(new UseAction.GiveOneOf(surprises));
        return Stream.of(actions.stream(), reading.stream(), surprise).flatMap(Function.identity()).toList();
    }

    /** Action lue ; une action inconnue ou invalide est ignorée. */
    private static Optional<UseAction> useAction(int templateId, String action, int first, int second) {
        try {
            return Optional.of(switch (action) {
                case "TELEPORT" -> new UseAction.Teleport(first, second);
                case "LEARN_SPELL" -> new UseAction.LearnSpell(first);
                case "FORGET_SPELL" -> new UseAction.ForgetSpellLevel(first);
                case "FORGET_JOB" -> new UseAction.ForgetJob(first);
                case "CHANGE_LOOK" -> new UseAction.ChangeLook(first);
                case "CAMOUFLAGE" -> new UseAction.Camouflage(first,
                        second == 0 ? Appearance.End.STEP : Appearance.End.FIGHT);
                case "REVEAL_CAMOUFLAGED" -> new UseAction.RevealCamouflaged();
                case "STAND_GUARD" -> new UseAction.StandGuard(first);
                case "SHARE_CRAFT_POSITION" -> new UseAction.ShareCraftPosition(first);
                case "RETURN_HOME" -> new UseAction.ReturnHome();
                case "OPEN_GUILD_HOUSES" -> new UseAction.OpenGuildEstates(GuildEstate.HOUSES);
                case "OPEN_GUILD_PARKS" -> new UseAction.OpenGuildEstates(GuildEstate.MOUNT_PARKS);
                case "MARK_TARGET" -> new UseAction.MarkTarget(first, second);
                case "PLACE_PRISM" -> new UseAction.PlacePrism();
                case "RETURN_TO_PRISM" -> new UseAction.ReturnToPrism();
                case "GO_TO_VILLAGE" -> new UseAction.GoToVillage(first);
                case "GIVE_ITEM" -> new UseAction.GiveItem(first, second);
                case "GAIN_JOB_EXPERIENCE" -> new UseAction.GainJobExperience(first, second);
                case "ENHANCE_PET" -> new UseAction.EnhancePet(first);
                case "LEARN_JOB" -> new UseAction.LearnJob(first);
                case "DISGUISE" -> new UseAction.Disguise(Breed.fromId(first)
                        .orElseThrow(() -> new IllegalArgumentException("unknown breed " + first)));
                case "HATCH_MONSTER" -> new UseAction.HatchMonster(first, second);
                case "CALL_MOUNT" -> new UseAction.CallMount();
                case "CHAMELEON_MOUNT" -> new UseAction.MakeMountChameleon();
                case "DIVORCE" -> new UseAction.Divorce();
                case "REVIVE" -> new UseAction.Revive(first);
                case "REVIVE_ALLIES" -> new UseAction.ReviveAllies(first);
                case "HEAL_ALLIES" -> new UseAction.HealAllies(first);
                case "FREE_SOUL" -> new UseAction.FreeSoul();
                case "FREE_SOULS" -> new UseAction.FreeSouls();
                case "FIREWORK" -> new UseAction.LaunchFirework(first, second);
                default -> throw new IllegalArgumentException("unknown action " + action);
            });
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Item template {}: use action ignored ({})", templateId, e.getMessage());
            return Optional.empty();
        }
    }

    private ItemSets itemSets() {
        ItemSets loaded = itemSets;
        if (loaded == null) {
            loaded = loadSets();
            itemSets = loaded;
        }
        return loaded;
    }

    private Map<Integer, PetDiet> petDiets() {
        Map<Integer, PetDiet> loaded = petDiets;
        if (loaded == null) {
            loaded = loadPetDiets();
            petDiets = loaded;
        }
        return loaded;
    }

    private Map<Integer, PetDiet> loadPetDiets() {
        Map<Integer, List<PetFood>> foods = new HashMap<>();
        jdbc.query("SELECT pet_template_id, effect_id, kind, food_id, quantity FROM pet_foods "
                        + "ORDER BY pet_template_id, kind, food_id",
                (RowCallbackHandler) row -> foods.computeIfAbsent(row.getInt("pet_template_id"),
                        id -> new ArrayList<>()).add(new PetFood(row.getInt("effect_id"),
                        PetFood.Kind.valueOf(row.getString("kind")), row.getInt("food_id"), row.getInt("quantity"))));
        Map<Integer, PetDiet> diets = new HashMap<>();
        jdbc.query("SELECT template_id, power, min_meal_hours, max_meal_hours, ghost_template_id, "
                        + "certificate_template_id FROM pets",
                (RowCallbackHandler) row -> {
                    int id = row.getInt("template_id");
                    int maxHours = row.getInt("max_meal_hours");
                    int ghost = row.getInt("ghost_template_id");
                    int certificate = row.getInt("certificate_template_id");
                    diets.put(id, new PetDiet(row.getInt("power"),
                            maxHours == 0 ? Optional.empty() : Optional.of(new PetDiet.MealTimes(
                                    Duration.ofHours(row.getInt("min_meal_hours")), Duration.ofHours(maxHours))),
                            ghost == 0 ? OptionalInt.empty() : OptionalInt.of(ghost),
                            certificate == 0 ? OptionalInt.empty() : OptionalInt.of(certificate),
                            foods.getOrDefault(id, List.of())));
                });
        return Map.copyOf(diets);
    }

    private record ItemSets(Map<Integer, ItemSet> byId, Map<Integer, ItemSet> byTemplate) {
    }

    private ItemSets loadSets() {
        Map<Integer, String> names = new LinkedHashMap<>();
        jdbc.query("SELECT id, name FROM item_sets ORDER BY id",
                (RowCallbackHandler) row -> names.put(row.getInt("id"), row.getString("name")));
        Map<Integer, List<Integer>> templates = new HashMap<>();
        jdbc.query("SELECT set_id, item_template_id FROM item_set_items ORDER BY set_id, position",
                (RowCallbackHandler) row -> templates.computeIfAbsent(row.getInt("set_id"), id -> new ArrayList<>())
                        .add(row.getInt("item_template_id")));
        Map<Integer, Map<Integer, List<ItemEffect>>> bonuses = new HashMap<>();
        jdbc.query("SELECT set_id, item_count, effect_id, value FROM item_set_bonuses "
                        + "ORDER BY set_id, item_count, position",
                (RowCallbackHandler) row -> bonuses.computeIfAbsent(row.getInt("set_id"), id -> new HashMap<>())
                        .computeIfAbsent(row.getInt("item_count"), count -> new ArrayList<>())
                        .add(ItemEffect.fixed(row.getInt("effect_id"), row.getInt("value"))));
        Map<Integer, ItemSet> byId = new HashMap<>();
        Map<Integer, ItemSet> byTemplate = new HashMap<>();
        names.forEach((id, name) -> {
            ItemSet set = new ItemSet(id, name, templates.getOrDefault(id, List.of()),
                    bonuses.getOrDefault(id, Map.of()));
            byId.put(id, set);
            set.templateIds().forEach(template -> byTemplate.put(template, set));
        });
        LOGGER.debug("{} item sets loaded", names.size());
        return new ItemSets(Map.copyOf(byId), Map.copyOf(byTemplate));
    }

    /** Conditions lues ; une expression illisible est ignorée (l'objet n'a plus que son niveau requis). */
    private static ItemConditions conditions(int templateId, String expression) {
        if (expression == null) {
            return ItemConditions.NONE;
        }
        try {
            return ItemConditions.parse(expression);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Item template {}: unreadable conditions ignored ({})", templateId, e.getMessage());
            return ItemConditions.NONE;
        }
    }

    private List<ItemTemplate> load(String where, Object... arguments) {
        Map<Integer, List<ItemEffect>> effects = new HashMap<>();
        jdbc.query("SELECT template_id, effect_id, min_value, max_value FROM item_template_effects "
                        + "WHERE template_id IN (SELECT t.id FROM item_templates t" + where + ") "
                        + "ORDER BY template_id, position",
                (RowCallbackHandler) row -> effects.computeIfAbsent(row.getInt("template_id"), id -> new ArrayList<>())
                        .add(new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"),
                                row.getInt("max_value"))),
                arguments);
        Map<Integer, PetDiet> petDiets = petDiets();
        Map<Integer, ItemSet> sets = itemSets().byTemplate();
        Map<Integer, ItemTemplate> templates = new LinkedHashMap<>();
        jdbc.query(SELECT + where + " ORDER BY t.id",
                (RowCallbackHandler) row -> {
                    int id = row.getInt("id");
                    templates.put(id, new ItemTemplate(id, row.getString("name"), row.getInt("type_id"),
                            ItemSuperType.fromId(row.getInt("super_type_id")).orElse(ItemSuperType.OTHER),
                            row.getInt("level"), row.getInt("weight"), row.getInt("price"), effects.getOrDefault(id, List.of()),
                            conditions(id, row.getString("expression")),
                            Optional.ofNullable(sets.get(id)), Optional.ofNullable(petDiets.get(id)),
                            row.getInt("two_handed_id") > 0));
                },
                arguments);
        return List.copyOf(templates.values());
    }
}
