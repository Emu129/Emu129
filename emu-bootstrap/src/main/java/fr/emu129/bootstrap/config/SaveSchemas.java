package fr.emu129.bootstrap.config;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Ce que contient une base de sauvegarde, et les schémas PostgreSQL qu'on y range. */
final class SaveSchemas {

    private static final DateTimeFormatter ARCHIVE = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    /** PostgreSQL coupe sans rien dire un nom plus long. */
    private static final int LONGEST_NAME = 63;

    private final SaveLocation location;
    private final JdbcTemplate jdbc;

    SaveSchemas(SaveLocation location) {
        this.location = location;
        this.jdbc = new JdbcTemplate(new DriverManagerDataSource(location.url(), location.username(),
                location.password()));
    }

    JdbcTemplate jdbc() {
        return jdbc;
    }

    boolean hasTable(String table) {
        String query = location.isPostgreSql()
                ? "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = current_schema() AND table_name = ?"
                : "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = ?";
        return jdbc.queryForObject(query, Integer.class, table) > 0;
    }

    /** Le schéma de cette adresse ; celui par défaut quand elle n'en nomme pas. */
    String name() {
        return jdbc.queryForObject("SELECT current_schema()", String.class);
    }

    boolean exists(String schema) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = ?",
                Integer.class, schema) > 0;
    }

    boolean isEmpty(String schema) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ?",
                Integer.class, schema) == 0;
    }

    List<String> tables(String schema) {
        return jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema = ? "
                + "AND table_type = 'BASE TABLE' ORDER BY table_name", String.class, schema);
    }

    /** Met un schéma de côté sous un autre nom, sans rien effacer. */
    String archive(String schema) {
        String suffix = "_archive_" + ARCHIVE.format(LocalDateTime.now());
        String archive = schema.substring(0, Math.min(schema.length(), LONGEST_NAME - suffix.length())) + suffix;
        rename(schema, archive);
        return archive;
    }

    void rename(String schema, String name) {
        jdbc.execute("ALTER SCHEMA " + quoted(schema) + " RENAME TO " + quoted(name));
    }

    static String quoted(String name) {
        return '"' + name.replace("\"", "\"\"") + '"';
    }
}
