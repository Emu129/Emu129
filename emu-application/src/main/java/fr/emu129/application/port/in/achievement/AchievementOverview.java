package fr.emu129.application.port.in.achievement;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Où un personnage en est de ses succès.
 *
 * @param score   total de ses points de succès
 * @param earned  succès obtenus
 * @param started progression des objectifs commencés des autres, par succès puis par objectif
 */
public record AchievementOverview(int score, List<Earned> earned, Map<Integer, Map<Integer, Integer>> started) {

    public AchievementOverview {
        earned = List.copyOf(earned);
        started = Map.copyOf(started);
    }

    /** @param rewardAvailable vrai si sa récompense attend d'être reçue */
    public record Earned(int achievementId, Instant at, boolean rewardAvailable) {
        public Earned {
            Objects.requireNonNull(at, "at");
        }
    }
}
