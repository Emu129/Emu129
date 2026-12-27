package fr.emu129.domain.achievement;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Un succès : il est obtenu quand tous ses objectifs sont remplis.
 *
 * @param score      points de succès qu'il rapporte
 * @param objectives ses objectifs ; un objectif n'appartient qu'à un seul succès
 * @param experience expérience à réclamer
 * @param items      objets à réclamer : quantité de chaque modèle
 * @param title      titre à réclamer
 */
public record Achievement(int id, int score, List<Objective> objectives, long experience,
                          Map<Integer, Integer> items, OptionalInt title) {

    public Achievement {
        objectives = List.copyOf(objectives);
        items = Map.copyOf(items);
        Objects.requireNonNull(title, "title");
    }

    public boolean hasReward() {
        return experience > 0 || !items.isEmpty() || title.isPresent();
    }

    public record Objective(int id, Goal goal) {
        public Objective {
            Objects.requireNonNull(goal, "goal");
        }
    }
}
