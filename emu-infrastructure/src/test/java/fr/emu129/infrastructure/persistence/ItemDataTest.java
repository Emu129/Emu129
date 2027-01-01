package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.ItemUse;
import fr.emu129.domain.item.LivingItem;

/**
 * Les objets des données ne demandent rien que le serveur ne sache faire ou n'ait écarté pour une raison écrite.
 * Les objets utilisables qui ne font rien, et pourquoi : {@code usable-items-without-effect.csv}.
 */
class ItemDataTest {

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource(new SQLiteConfig());
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
    }

    @Test
    void everyItemConditionIsCheckedOrKnownAsNotApplicable() {
        List<String> expressions = jdbc.queryForList("SELECT expression FROM item_template_conditions", String.class);

        assertThat(expressions).isNotEmpty()
                .allSatisfy(expression -> assertThat(ItemConditions.parse(expression).unknownCriteria()).isEmpty());
    }

    @Test
    void everyUsableItemDoesSomethingOrHasAReasonNotTo() throws IOException {
        Map<Integer, String> reasonsByItem = reasons("item");
        Map<Integer, String> reasonsByType = reasons("type");
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);
        List<Integer> idle = jdbc.queryForList("""
                SELECT item.id FROM item_templates item JOIN item_types type ON type.id = item.type_id
                WHERE type.super_type_id IN (6, 19) ORDER BY item.id""", Integer.class).stream()
                .map(id -> templates.findById(id).orElseThrow())
                .filter(item -> !templates.isCosmetic(item.id()))
                .filter(item -> ItemUse.of(item, item.effects(), templates.findUseActions(item.id())).isEmpty())
                .filter(item -> !reasonsByType.containsKey(item.typeId()))
                .map(ItemTemplate::id).toList();

        assertThat(idle).as("usable items doing nothing").containsExactlyInAnyOrderElementsOf(reasonsByItem.keySet());
    }

    @Test
    void everyRecordedUseActionIsUnderstood() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);
        Map<Integer, Integer> recorded = new HashMap<>();
        jdbc.query("SELECT template_id, COUNT(*) AS actions FROM item_use_actions GROUP BY template_id",
                row -> { recorded.put(row.getInt("template_id"), row.getInt("actions")); });

        assertThat(recorded).isNotEmpty().allSatisfy((id, actions) ->
                assertThat(templates.findUseActions(id)).hasSizeGreaterThanOrEqualTo(actions));
    }

    /** Le client prend tout objet qui a l'un de ces effets pour un objet vivant, et ne dessine plus son icône. */
    @Test
    void onlyLivingItemsCarryLivingEffects() {
        List<String> impostors = jdbc.queryForList("""
                SELECT DISTINCT item.id || ' ' || item.name FROM item_templates item
                JOIN item_template_effects effect ON effect.template_id = item.id
                WHERE item.type_id <> ? AND effect.effect_id BETWEEN 970 AND 974""", String.class,
                LivingItem.LIVING_ITEM_TYPE);

        assertThat(impostors).isEmpty();
    }

    /** Une ressource déjà possédée redevient comme neuve, et reste favorite ; un Obvijevan garde son état (EMU129-464). */
    @Test
    void ownedResourcesLoseTheirLivingEffects() {
        SQLiteDataSource save = new SQLiteDataSource(new SQLiteConfig());
        save.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        Flyway.configure().dataSource(save).locations("classpath:db/server/sqlite").target("9").load().migrate();
        JdbcTemplate owned = new JdbcTemplate(save);
        owned.update("INSERT INTO bank_items (id, account_id, template_id, quantity) VALUES (1, 1, 3001, 4), (2, 1, 9233, 1)");
        owned.update("""
                INSERT INTO bank_item_effects (item_id, position, effect_id, min_value, max_value) VALUES
                (1, 0, 971, 1, 1), (1, 1, 972, 1, 1), (1, 2, 973, 11, 11), (1, 3, 974, 1, 1), (1, 4, 2155, 1, 1),
                (2, 0, 972, 1, 1)""");

        Flyway.configure().dataSource(save).locations("classpath:db/server/sqlite").load().migrate();

        assertThat(owned.queryForList("SELECT item_id || ':' || effect_id FROM bank_item_effects ORDER BY item_id",
                String.class)).containsExactly("1:2155", "2:972");
    }

    /** Lignes « item;numéro;raison » ou « type;numéro;raison ». */
    private static Map<Integer, String> reasons(String kind) throws IOException {
        try (InputStream file = ItemDataTest.class.getResourceAsStream("/usable-items-without-effect.csv")) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .map(line -> line.split(";", 3)).filter(line -> line[0].equals(kind))
                    .collect(Collectors.toMap(line -> Integer.parseInt(line[1]), line -> line[2]));
        }
    }
}
