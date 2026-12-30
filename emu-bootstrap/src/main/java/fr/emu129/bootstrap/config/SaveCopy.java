package fr.emu129.bootstrap.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static fr.emu129.bootstrap.config.SaveSchemas.quoted;

/**
 * Recopie une famille de tables d'un schéma PostgreSQL vers un nouveau. L'ancien n'est que lu. La copie se fait sous un
 * nom provisoire et ne prend le sien qu'une fois finie et comparée : interrompue, elle recommence au démarrage suivant.
 */
final class SaveCopy {

    private static final Logger LOGGER = LoggerFactory.getLogger(SaveCopy.class);
    private static final String MARK = "Copy in progress (EMU129-408)";

    private final Flyway template;
    private final SaveTables tables;
    private final SaveLocation from;
    private final SaveLocation to;

    SaveCopy(Flyway template, SaveTables tables, SaveLocation from, SaveLocation to) {
        this.template = template;
        this.tables = tables;
        this.from = from;
        this.to = to;
    }

    /** Le schéma d'arrivée ne doit pas exister. */
    void run() {
        SaveSchemas source = new SaveSchemas(from);
        String sourceName = source.name();
        String draft = to.schema() + "_copy";
        discardUnfinished(source, draft);
        source.jdbc().execute("CREATE SCHEMA " + quoted(draft));
        source.jdbc().execute("COMMENT ON SCHEMA " + quoted(draft) + " IS '" + MARK + "'");
        boolean former = !source.hasTable(tables.history());
        if (former) {
            SaveTables.formerMigrations(template, from).load().migrate();
        } else {
            tables.migrations(template, from).load().migrate();
        }
        SaveLocation draftLocation = to.inSchema(draft);
        tables.migrations(template, draftLocation).target(former ? SaveTables.FIRST_VERSION : "latest").load().migrate();

        DriverManagerDataSource database = new DriverManagerDataSource(to.url(), to.username(), to.password());
        new TransactionTemplate(new DataSourceTransactionManager(database)).executeWithoutResult(status -> {
            JdbcTemplate jdbc = new JdbcTemplate(database);
            List<String> ordered = parentsFirst(jdbc, draft);
            // Les lignes de départ d'une base neuve laissent la place à celles d'avant.
            ordered.reversed().forEach(table -> jdbc.update("DELETE FROM " + quoted(draft) + "." + quoted(table)));
            ordered.forEach(table -> copy(jdbc, sourceName, draft, table));
            jdbc.execute("COMMENT ON SCHEMA " + quoted(draft) + " IS NULL");
            jdbc.execute("ALTER SCHEMA " + quoted(draft) + " RENAME TO " + quoted(to.schema()));
        });
        LOGGER.info("Schema {} filled from {}, which is kept as it was", to.schema(), sourceName);
    }

    private static void discardUnfinished(SaveSchemas source, String draft) {
        if (!source.exists(draft)) {
            return;
        }
        String mark = source.jdbc().queryForObject(
                "SELECT obj_description(oid, 'pg_namespace') FROM pg_namespace WHERE nspname = ?", String.class, draft);
        if (!MARK.equals(mark)) {
            throw new IllegalStateException("Schema " + draft + " is in the way of a copy, and is not one: rename it");
        }
        source.jdbc().execute("DROP SCHEMA " + quoted(draft) + " CASCADE");
    }

    private void copy(JdbcTemplate jdbc, String source, String draft, String table) {
        List<String> names = jdbc.queryForList("SELECT column_name FROM information_schema.columns "
                + "WHERE table_schema = ? AND table_name = ? ORDER BY ordinal_position", String.class, draft, table);
        String columns = names.stream().map(SaveSchemas::quoted).collect(Collectors.joining(", "));
        String old = quoted(source) + "." + quoted(table);
        String copy = quoted(draft) + "." + quoted(table);
        int rows = jdbc.update("INSERT INTO " + copy + " (" + columns + ") SELECT " + columns + " FROM " + old);
        if (!contentOf(jdbc, old, columns).equals(contentOf(jdbc, copy, columns))) {
            throw new IllegalStateException("The copy of " + old + " differs from it: nothing was changed");
        }
        for (String column : names) {
            keepNextNumber(jdbc, old, copy, column);
        }
        LOGGER.info("Copied {}: {} rows", table, rows);
    }

    /** Nombre de lignes et empreinte de leur contenu, sans dépendre de leur ordre. */
    private static Map<String, Object> contentOf(JdbcTemplate jdbc, String table, String columns) {
        return jdbc.queryForMap("SELECT COUNT(*) AS row_count, COALESCE(SUM(hashtextextended(line::text, 0)::numeric), 0) "
                + "AS digest FROM (SELECT " + columns + " FROM " + table + ") AS line");
    }

    /** Un identifiant déjà donné, même à un personnage effacé, ne ressert pas. */
    private static void keepNextNumber(JdbcTemplate jdbc, String old, String copy, String column) {
        String oldSequence = sequenceOf(jdbc, old, column);
        String newSequence = sequenceOf(jdbc, copy, column);
        if (oldSequence != null && newSequence != null) {
            jdbc.queryForList("SELECT setval(CAST(? AS regclass), last_value, is_called) FROM " + oldSequence, newSequence);
        }
    }

    private static String sequenceOf(JdbcTemplate jdbc, String table, String column) {
        return jdbc.queryForObject("SELECT pg_get_serial_sequence(?, ?)", String.class, table, column);
    }

    /** Une table passe après celles que citent ses clés étrangères. */
    private List<String> parentsFirst(JdbcTemplate jdbc, String schema) {
        Map<String, Set<String>> parents = new HashMap<>();
        jdbc.query("""
                SELECT child.relname AS child, parent.relname AS parent FROM pg_constraint link
                JOIN pg_class child ON child.oid = link.conrelid JOIN pg_class parent ON parent.oid = link.confrelid
                JOIN pg_namespace space ON space.oid = link.connamespace
                WHERE link.contype = 'f' AND space.nspname = ? AND child.oid <> parent.oid""",
                row -> {
                    parents.computeIfAbsent(row.getString("child"), key -> new HashSet<>()).add(row.getString("parent"));
                }, schema);
        List<String> left = new ArrayList<>(new SaveSchemas(to.inSchema(schema)).tables(schema));
        left.remove(tables.history());
        List<String> ordered = new ArrayList<>();
        while (!left.isEmpty()) {
            List<String> ready = left.stream()
                    .filter(table -> ordered.containsAll(parents.getOrDefault(table, Set.of()))).toList();
            if (ready.isEmpty()) {
                throw new IllegalStateException("These tables refer to each other: " + left);
            }
            ordered.addAll(ready);
            left.removeAll(ready);
        }
        return ordered;
    }
}
