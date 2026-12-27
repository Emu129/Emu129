package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.achievement.Achievement;

/** Les succès que connaît le client. */
public interface AchievementCatalog {

    List<Achievement> all();
}
