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

    /** Lignes « item;numéro;raison » ou « type;numéro;raison ». */
    private static Map<Integer, String> reasons(String kind) throws IOException {
        try (InputStream file = ItemDataTest.class.getResourceAsStream("/usable-items-without-effect.csv")) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .map(line -> line.split(";", 3)).filter(line -> line[0].equals(kind))
                    .collect(Collectors.toMap(line -> Integer.parseInt(line[1]), line -> line[2]));
        }
    }
}
