package fr.emu129.domain.item;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Une panoplie du client : son nom et ses objets, dans l'ordre du client. Ses bonus ne sont pas encore
 * appliqués.
 *
 * @param templateIds modèles des objets de la panoplie
 */
public record ItemSet(int id, String name, List<Integer> templateIds) {

    public ItemSet {
        Objects.requireNonNull(name, "name");
        templateIds = List.copyOf(templateIds);
    }

    /** Le nom contient ce texte, sans tenir compte des majuscules ni des accents. */
    public boolean isNamed(String text) {
        return simplified(name).contains(simplified(text));
    }

    private static String simplified(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .strip();
    }
}
