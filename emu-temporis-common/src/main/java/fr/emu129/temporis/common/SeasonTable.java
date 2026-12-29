package fr.emu129.temporis.common;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Le format de données commun à toutes les saisons : un fichier CSV rangé à côté du plugin, séparé par des
 * points-virgules. La première ligne nomme les colonnes ; celles qui commencent par {@code #} sont des commentaires.
 */
public final class SeasonTable {

    private static final String SEPARATOR = ";";
    private static final String COMMENT = "#";

    private SeasonTable() {
    }

    /** @return une ligne par entrée, dans l'ordre du fichier : ses valeurs d'après le nom de leur colonne */
    public static List<Map<String, String>> read(Class<?> season, String file) {
        try (InputStream input = season.getResourceAsStream(file)) {
            if (input == null) {
                throw new IllegalArgumentException("No season table " + file + " next to " + season.getName());
            }
            return parse(file, new String(input.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the season table " + file, exception);
        }
    }

    private static List<Map<String, String>> parse(String file, String text) {
        List<String> lines = text.lines().filter(line -> !line.isBlank() && !line.startsWith(COMMENT)).toList();
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("The season table " + file + " has no column");
        }
        String[] columns = lines.getFirst().split(SEPARATOR, -1);
        return lines.stream().skip(1).map(line -> row(file, columns, line)).toList();
    }

    private static Map<String, String> row(String file, String[] columns, String line) {
        String[] values = line.split(SEPARATOR, -1);
        if (values.length != columns.length) {
            throw new IllegalArgumentException(file + " expects " + columns.length + " values: " + line);
        }
        Map<String, String> row = new LinkedHashMap<>();
        for (int column = 0; column < columns.length; column++) {
            row.put(columns[column], values[column]);
        }
        return row;
    }
}
