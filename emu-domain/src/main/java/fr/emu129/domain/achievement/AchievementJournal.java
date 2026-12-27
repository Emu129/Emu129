package fr.emu129.domain.achievement;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/** Les succès d'un personnage : ceux qu'il a obtenus, et où il en est des objectifs des autres. */
public final class AchievementJournal {

    private final Map<Integer, Earned> earned;
    private final Map<Integer, Integer> progress;

    /**
     * @param earned   succès obtenus, par numéro
     * @param progress progression de chaque objectif commencé, par numéro d'objectif
     */
    public AchievementJournal(Map<Integer, Earned> earned, Map<Integer, Integer> progress) {
        this.earned = new TreeMap<>(earned);
        this.progress = new HashMap<>(progress);
    }

    public Map<Integer, Earned> earned() {
        return Map.copyOf(earned);
    }

    public Optional<Earned> find(int achievementId) {
        return Optional.ofNullable(earned.get(achievementId));
    }

    public int progressOf(int objectiveId) {
        return progress.getOrDefault(objectiveId, 0);
    }

    /** Total de ses points de succès. */
    public int score(Collection<Achievement> achievements) {
        return achievements.stream().filter(achievement -> earned.containsKey(achievement.id()))
                .mapToInt(Achievement::score).sum();
    }

    /**
     * Fait avancer les objectifs que ce fait concerne. Un succès obtenu et les points qu'il rapporte sont à leur tour
     * des faits, qui peuvent en faire obtenir d'autres.
     *
     * @return ce qui a changé, dans l'ordre
     */
    public Changes witness(Collection<Achievement> achievements, Deed deed, Instant now) {
        List<Advanced> advanced = new ArrayList<>();
        List<Achievement> completed = new ArrayList<>();
        Deque<Deed> deeds = new ArrayDeque<>(List.of(deed));
        while (!deeds.isEmpty()) {
            Deed current = deeds.poll();
            for (Achievement achievement : achievements) {
                if (!earned.containsKey(achievement.id()) && advance(achievement, current, advanced)) {
                    earned.put(achievement.id(), new Earned(now, !achievement.hasReward()));
                    completed.add(achievement);
                    deeds.add(new Deed.AchievementEarned(achievement.id()));
                    deeds.add(new Deed.PointsReached(score(achievements)));
                }
            }
        }
        return new Changes(advanced, completed);
    }

    /** @return vrai si un objectif a avancé et que tous sont remplis */
    private boolean advance(Achievement achievement, Deed deed, List<Advanced> advanced) {
        boolean moved = false;
        for (Achievement.Objective objective : achievement.objectives()) {
            int before = progressOf(objective.id());
            int after = Math.min(objective.goal().target(), objective.goal().after(before, deed));
            if (after > before) {
                progress.put(objective.id(), after);
                advanced.add(new Advanced(achievement.id(), objective.id(), after));
                moved = true;
            }
        }
        return moved && achievement.objectives().stream()
                .allMatch(objective -> progressOf(objective.id()) >= objective.goal().target());
    }

    /**
     * Marque la récompense de ce succès comme reçue.
     *
     * @return faux s'il ne l'a pas obtenu, ou s'il l'a déjà reçue
     */
    public boolean claim(int achievementId) {
        Earned found = earned.get(achievementId);
        if (found == null || found.claimed()) {
            return false;
        }
        earned.put(achievementId, new Earned(found.at(), true));
        return true;
    }

    /** @param claimed vrai si sa récompense a été reçue, ou s'il n'en a pas */
    public record Earned(Instant at, boolean claimed) {
        public Earned {
            Objects.requireNonNull(at, "at");
        }
    }

    /** Un objectif qui vient d'avancer. */
    public record Advanced(int achievementId, int objectiveId, int progress) {
    }

    /**
     * @param advanced  objectifs qui ont avancé
     * @param completed succès obtenus
     */
    public record Changes(List<Advanced> advanced, List<Achievement> completed) {
        public Changes {
            advanced = List.copyOf(advanced);
            completed = List.copyOf(completed);
        }

        public boolean isEmpty() {
            return advanced.isEmpty();
        }
    }
}
