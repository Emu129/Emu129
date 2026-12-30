package fr.emu129.domain.world;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Objects;

/**
 * Une carte et les zones qui la contiennent, de la plus précise à la plus large :
 * sous-zone (« Le village »), zone (« Amakna »), super-zone (« Continent Amaknien »).
 */
public record MapPlace(GameMap map, String subArea, String area, String superArea) {

    /** Super-zone d'Incarnam. */
    private static final String BEGINNER_SUPER_AREA = "Zone de départ";

    private static final String DUTY_FREE_SUPER_AREA = "Duty Free";

    public MapPlace {
        Objects.requireNonNull(map, "map");
        Objects.requireNonNull(subArea, "subArea");
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(superArea, "superArea");
    }

    /** Incarnam, où commencent les nouveaux personnages. */
    public boolean inBeginnerArea() {
        return superArea.equals(BEGINNER_SUPER_AREA);
    }

    /** La zone des vendeurs où mène « !shop ». */
    public boolean inDutyFree() {
        return superArea.equals(DUTY_FREE_SUPER_AREA);
    }

    /** Vrai si l'un des trois noms contient le texte, sans tenir compte des majuscules ni des accents. */
    public boolean isIn(String zone) {
        String wanted = simplified(zone);
        return !wanted.isEmpty() && (simplified(subArea).contains(wanted) || simplified(area).contains(wanted)
                || simplified(superArea).contains(wanted));
    }

    /** Pour la console : « Amakna, Le village ». */
    public String label() {
        String visibleSubArea = subArea.startsWith("//") ? subArea.substring(2) : subArea;
        return visibleSubArea.equalsIgnoreCase(area) ? area : area + ", " + visibleSubArea;
    }

    private static String simplified(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace("/", "")
                .toLowerCase(Locale.ROOT)
                .strip();
    }
}
