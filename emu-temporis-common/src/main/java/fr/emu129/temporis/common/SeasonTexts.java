package fr.emu129.temporis.common;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Les textes d'une saison, rangés à côté de son plugin comme ceux du jeu dans lang/text :
 * {@code lang/<fichier>_<langue>.txt}.
 */
public final class SeasonTexts {

    private SeasonTexts() {
    }

    /** @return le contenu du fichier, vide si la saison n'en a pas */
    public static String read(Class<?> season, String file, String language) {
        try (InputStream input = season.getResourceAsStream("lang/" + file + "_" + language + ".txt")) {
            if (input == null) {
                return "";
            }
            String text = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            return text.endsWith("\n") ? text : text + "\n";
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the texts of " + season.getName(), exception);
        }
    }
}
