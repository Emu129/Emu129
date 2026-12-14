package fr.emu129.infrastructure.world;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Lit les lignes d'une table dans un export MySQL (mysqldump ou Navicat) : la liste des colonnes
 * vient du CREATE TABLE, les valeurs des INSERT INTO. Seul le texte est interprété, rien n'est exécuté.
 */
public final class MysqlDumpReader {

    /** Les exports de l'époque sont en latin1. */
    public static final Charset DUMP_CHARSET = StandardCharsets.ISO_8859_1;

    private final Path dump;

    public MysqlDumpReader(Path dump) {
        this.dump = Objects.requireNonNull(dump, "dump");
    }

    /** Une ligne de table, lisible par nom de colonne. */
    public record Row(Map<String, String> values) {

        public String text(String column) {
            String value = values.get(column);
            if (value == null && !values.containsKey(column)) {
                throw new IllegalArgumentException("Unknown column " + column);
            }
            return value == null ? "" : value;
        }

        public boolean has(String column) {
            return values.containsKey(column);
        }

        public int integer(String column) {
            return Integer.parseInt(text(column).trim());
        }

        public long longInteger(String column) {
            return Long.parseLong(text(column).trim());
        }
    }

    public void readTable(String table, Consumer<Row> consumer) {
        String create = "CREATE TABLE `" + table + "`";
        String insert = "INSERT INTO `" + table + "`";
        List<String> columns = null;
        try (BufferedReader reader = Files.newBufferedReader(dump, DUMP_CHARSET)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith(create)) {
                    columns = readColumns(reader);
                } else if (line.startsWith(insert)) {
                    if (columns == null) {
                        throw new IllegalStateException("INSERT before CREATE TABLE for " + table);
                    }
                    for (List<String> tuple : parseTuples(line)) {
                        consumer.accept(toRow(columns, tuple, table));
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + dump, e);
        }
    }

    private static List<String> readColumns(BufferedReader reader) throws IOException {
        List<String> columns = new ArrayList<>();
        String line;
        while ((line = reader.readLine()) != null && !line.startsWith(")")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("`")) {
                columns.add(trimmed.substring(1, trimmed.indexOf('`', 1)));
            }
        }
        return columns;
    }

    private static Row toRow(List<String> columns, List<String> tuple, String table) {
        if (tuple.size() != columns.size()) {
            throw new IllegalStateException("Row of " + table + " has " + tuple.size() + " values, expected "
                    + columns.size());
        }
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            values.put(columns.get(i), tuple.get(i));
        }
        return new Row(values);
    }

    /** Découpe « INSERT ... VALUES (...), (...); » en valeurs ; NULL devient null. */
    static List<List<String>> parseTuples(String line) {
        int start = line.indexOf("VALUES");
        if (start < 0) {
            throw new IllegalArgumentException("No VALUES in INSERT");
        }
        List<List<String>> tuples = new ArrayList<>();
        List<String> current = null;
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        boolean wasQuoted = false;
        for (int i = start + "VALUES".length(); i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '\\' && i + 1 < line.length()) {
                    value.append(unescape(line.charAt(++i)));
                } else if (c == '\'' && i + 1 < line.length() && line.charAt(i + 1) == '\'') {
                    value.append('\'');
                    i++;
                } else if (c == '\'') {
                    quoted = false;
                } else {
                    value.append(c);
                }
            } else if (c == '(' && current == null) {
                current = new ArrayList<>();
            } else if (current == null) {
                continue;
            } else if (c == '\'') {
                quoted = true;
                wasQuoted = true;
            } else if (c == ',' || c == ')') {
                current.add(finish(value, wasQuoted));
                value.setLength(0);
                wasQuoted = false;
                if (c == ')') {
                    tuples.add(current);
                    current = null;
                }
            } else if (!Character.isWhitespace(c)) {
                value.append(c);
            }
        }
        if (current != null || quoted) {
            throw new IllegalArgumentException("Unterminated INSERT");
        }
        return tuples;
    }

    private static String finish(StringBuilder value, boolean wasQuoted) {
        String text = value.toString();
        return !wasQuoted && text.equalsIgnoreCase("NULL") ? null : text;
    }

    private static char unescape(char escaped) {
        return switch (escaped) {
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case '0' -> '\0';
            case 'Z' -> (char) 26;
            default -> escaped;
        };
    }
}
