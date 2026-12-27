package fr.emu129.application.port.out;

import java.util.List;
import java.util.Map;

import fr.emu129.domain.achievement.Achievement;

/** Les succès que connaît le client. */
public interface AchievementCatalog {

    List<Achievement> all();

    /** Leurs noms, par numéro ; un succès sans nom est absent. */
    default Map<Integer, String> names() {
        return Map.of();
    }
}
