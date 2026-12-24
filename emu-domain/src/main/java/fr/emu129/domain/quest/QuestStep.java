package fr.emu129.domain.quest;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.Breed;

/** Étape d'une quête : ses objectifs, dans l'ordre du journal, et la récompense une fois tous remplis. */
public record QuestStep(int id, List<QuestObjective> objectives, QuestReward reward) {

    public QuestStep {
        Objects.requireNonNull(reward, "reward");
        objectives = List.copyOf(objectives);
        if (objectives.isEmpty()) {
            throw new IllegalArgumentException("Step " + id + " has no objective");
        }
    }

    /** L'étape telle que la voit un personnage de cette classe. */
    public QuestStep forBreed(Breed breed) {
        return new QuestStep(id, objectives.stream().filter(objective -> objective.concerns(breed)).toList(), reward);
    }

    public Optional<QuestObjective> objective(int objectiveId) {
        return objectives.stream().filter(objective -> objective.id() == objectiveId).findFirst();
    }
}
