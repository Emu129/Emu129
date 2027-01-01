package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.BotRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.BaseCharacteristics;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.job.JobOptions;
import fr.emu129.domain.world.MapPosition;

/** La population de bots, dans ses propres tables. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcBotRepository implements BotRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcBotRepository.class);
    private static final String FIELD = ",";
    private static final int EFFECT_FIELDS = 4;

    private final JdbcClient jdbc;
    private final ItemTemplateRepository templates;

    public JdbcBotRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.templates = Objects.requireNonNull(templates, "templates");
    }

    @Override
    public List<BotProfile> findAll() {
        Map<Long, List<SpellSlot>> spells = new HashMap<>();
        jdbc.sql("SELECT bot_id, spell_id, level, position FROM bot_spells ORDER BY bot_id, spell_id").query(row -> {
            spells.computeIfAbsent(row.getLong("bot_id"), id -> new ArrayList<>())
                    .add(new SpellSlot(row.getInt("spell_id"), row.getInt("level"), row.getInt("position")));
        });
        Map<Long, List<Item>> items = findItems();
        Map<Long, List<CharacterJob>> jobs = new HashMap<>();
        jdbc.sql("SELECT bot_id, job_id, level, experience FROM bot_jobs ORDER BY bot_id, position").query(row -> {
            jobs.computeIfAbsent(row.getLong("bot_id"), id -> new ArrayList<>()).add(new CharacterJob(
                    row.getInt("job_id"), row.getInt("level"), row.getLong("experience"), JobOptions.DEFAULT));
        });
        return jdbc.sql("SELECT * FROM bot_characters ORDER BY id").query(JdbcBotRepository::toCharacter).list().stream()
                .map(bot -> new BotProfile(bot, new Inventory(items.getOrDefault(bot.id().value(), List.of())),
                        new Spellbook(spells.getOrDefault(bot.id().value(), List.of())),
                        new CharacterJobs(jobs.getOrDefault(bot.id().value(), List.of()))))
                .toList();
    }

    private Map<Long, List<Item>> findItems() {
        List<StoredItem> stored = jdbc.sql("""
                        SELECT id, bot_id, template_id, quantity, position, effects FROM bot_items ORDER BY id""")
                .query((row, rowNumber) -> {
                    int position = row.getInt("position");
                    Optional<EquipmentSlot> slot = row.wasNull() ? Optional.empty() : EquipmentSlot.fromPosition(position);
                    return new StoredItem(row.getLong("id"), row.getLong("bot_id"), row.getInt("template_id"),
                            row.getInt("quantity"), slot, row.getString("effects"));
                })
                .list();
        Map<Integer, ItemTemplate> known = templates.findByIds(
                stored.stream().map(StoredItem::templateId).distinct().toList());
        Map<Long, List<Item>> items = new HashMap<>();
        for (StoredItem item : stored) {
            ItemTemplate template = known.get(item.templateId());
            if (template == null) {
                LOGGER.warn("Item {} of bot {} ignored: template {} is not in the world database",
                        item.id(), item.owner(), item.templateId());
            } else {
                items.computeIfAbsent(item.owner(), id -> new ArrayList<>()).add(new Item(new ItemId(item.id()), template,
                        item.quantity(), item.slot(), effects(item.effects())));
            }
        }
        return items;
    }

    @Override
    public void add(BotProfile bot) {
        PlayerCharacter character = bot.character();
        jdbc.sql("""
                        INSERT INTO bot_characters (name, breed, gender, level, experience, characteristic_points,
                                                    spell_points, color_1, color_2, color_3, kamas, map_id, cell_id,
                                                    strength, vitality, wisdom, chance, agility, intelligence, life_lost,
                                                    id)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")
                .params(columnsOf(character)).update();
        insertSpells(character.id(), bot.spellbook());
        bot.inventory().items().forEach(item -> saveItem(character.id(), item));
        List<CharacterJob> jobs = bot.jobs().all();
        jobs.forEach(job -> saveJob(character.id(), job, jobs.indexOf(job)));
    }

    @Override
    public void updateCharacter(PlayerCharacter bot) {
        jdbc.sql("""
                        UPDATE bot_characters SET name = ?, breed = ?, gender = ?, level = ?, experience = ?,
                                                  characteristic_points = ?, spell_points = ?, color_1 = ?, color_2 = ?,
                                                  color_3 = ?, kamas = ?, map_id = ?, cell_id = ?, strength = ?,
                                                  vitality = ?, wisdom = ?, chance = ?, agility = ?, intelligence = ?,
                                                  life_lost = ?
                        WHERE id = ?""")
                .params(columnsOf(bot)).update();
    }

    /** Dans l'ordre des deux requêtes ci-dessus, le numéro en dernier. */
    private static List<Object> columnsOf(PlayerCharacter bot) {
        BaseCharacteristics base = bot.baseCharacteristics();
        List<Object> columns = new ArrayList<>(List.of(bot.name().value(), bot.breed().id(), bot.gender().id(),
                bot.level().value(), bot.progress().experience(), bot.progress().characteristicPoints(),
                bot.progress().spellPoints()));
        // Nulles quand ce sont celles de la classe : List.of ne les accepterait pas.
        columns.add(toColumn(bot.colors().primary()));
        columns.add(toColumn(bot.colors().secondary()));
        columns.add(toColumn(bot.colors().tertiary()));
        columns.addAll(List.of(bot.kamas().amount(), bot.position().mapId(), bot.position().cellId(),
                base.get(Characteristic.STRENGTH), base.get(Characteristic.VITALITY), base.get(Characteristic.WISDOM),
                base.get(Characteristic.CHANCE), base.get(Characteristic.AGILITY), base.get(Characteristic.INTELLIGENCE),
                bot.lifeLost(), bot.id().value()));
        return columns;
    }

    @Override
    public void updateSpellbook(CharacterId bot, Spellbook spellbook) {
        jdbc.sql("DELETE FROM bot_spells WHERE bot_id = ?").param(bot.value()).update();
        insertSpells(bot, spellbook);
    }

    private void insertSpells(CharacterId bot, Spellbook spellbook) {
        for (SpellSlot slot : spellbook.slots()) {
            jdbc.sql("INSERT INTO bot_spells (bot_id, spell_id, level, position) VALUES (?, ?, ?, ?)")
                    .params(bot.value(), slot.spellId(), slot.level(), slot.position()).update();
        }
    }

    @Override
    public void saveJob(CharacterId bot, CharacterJob job, int position) {
        jdbc.sql("""
                        INSERT INTO bot_jobs (bot_id, job_id, position, level, experience) VALUES (?, ?, ?, ?, ?)
                        ON CONFLICT (bot_id, job_id) DO UPDATE SET level = excluded.level,
                                                                   experience = excluded.experience""")
                .params(bot.value(), job.jobId(), position, job.level(), job.experience()).update();
    }

    @Override
    public void saveItem(CharacterId owner, Item item) {
        jdbc.sql("""
                        INSERT INTO bot_items (id, bot_id, template_id, quantity, position, effects)
                        VALUES (?, ?, ?, ?, ?, ?)
                        ON CONFLICT (id) DO UPDATE SET quantity = excluded.quantity, position = excluded.position,
                                                       effects = excluded.effects""")
                .params(item.id().value(), owner.value(), item.template().id(), item.quantity(),
                        item.slot().map(EquipmentSlot::position).orElse(null), toColumn(item.effects()))
                .update();
    }

    @Override
    public void deleteItem(ItemId item) {
        jdbc.sql("DELETE FROM bot_items WHERE id = ?").param(item.value()).update();
    }

    @Override
    public void removeAll() {
        jdbc.sql("DELETE FROM bot_items").update();
        jdbc.sql("DELETE FROM bot_spells").update();
        jdbc.sql("DELETE FROM bot_jobs").update();
        jdbc.sql("DELETE FROM bot_quests").update();
        jdbc.sql("DELETE FROM bot_characters").update();
    }

    private static String toColumn(List<ItemEffect> effects) {
        return effects.stream().map(effect -> effect.effectId() + FIELD + effect.min() + FIELD + effect.max() + FIELD
                + effect.text()).collect(Collectors.joining("\n"));
    }

    private static List<ItemEffect> effects(String column) {
        return column.lines().map(line -> line.split(FIELD, EFFECT_FIELDS)).map(fields -> new ItemEffect(
                Integer.parseInt(fields[0]), Integer.parseInt(fields[1]), Integer.parseInt(fields[2]), fields[3])).toList();
    }

    private static Integer toColumn(Color color) {
        return color.rgb().isPresent() ? color.rgb().getAsInt() : null;
    }

    private static Color color(ResultSet row, String column) throws SQLException {
        int rgb = row.getInt(column);
        return row.wasNull() ? Color.DEFAULT : Color.of(rgb);
    }

    private static PlayerCharacter toCharacter(ResultSet row, int rowNumber) throws SQLException {
        Map<Characteristic, Integer> base = new EnumMap<>(Characteristic.class);
        for (Characteristic characteristic : Characteristic.values()) {
            base.put(characteristic, row.getInt(characteristic.name().toLowerCase(Locale.ROOT)));
        }
        long id = row.getLong("id");
        return new PlayerCharacter(new CharacterId(id), new AccountId(id), new CharacterName(row.getString("name")),
                Breed.fromId(row.getInt("breed")).orElseThrow(() -> new SQLException("Unknown breed")),
                Gender.fromId(row.getInt("gender")).orElseThrow(() -> new SQLException("Unknown gender")),
                new Level(row.getInt("level")),
                new Progress(row.getLong("experience"), row.getInt("characteristic_points"), row.getInt("spell_points")),
                new Colors(color(row, "color_1"), color(row, "color_2"), color(row, "color_3")),
                new Kamas(row.getLong("kamas")), new MapPosition(row.getInt("map_id"), row.getInt("cell_id")),
                BaseCharacteristics.of(base), row.getInt("life_lost"), Energy.FULL);
    }

    private record StoredItem(long id, long owner, int templateId, int quantity, Optional<EquipmentSlot> slot,
                              String effects) {
    }
}
