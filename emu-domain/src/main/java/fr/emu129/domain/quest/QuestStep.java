package fr.emu129.domain.quest;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.Breed;

/**
 * Étape d'une quête : ses objectifs, dans l'ordre du journal, et la récompense une fois tous remplis.
 *
 * @param endsQuest la quête s'arrête là, même si d'autres étapes suivent : elles attendent qui aura fait un autre choix
 */
public record QuestStep(int id, List<QuestObjective> objectives, QuestReward reward, boolean endsQuest) {

    public QuestStep {
        Objects.requireNonNull(reward, "reward");
        objectives = List.copyOf(objectives);
        if (objectives.isEmpty()) {
            throw new IllegalArgumentException("Step " + id + " has no objective");
        }
    }

    public QuestStep(int id, List<QuestObjective> objectives, QuestReward reward) {
        this(id, objectives, reward, false);
    }

    /** L'étape telle que la voit un personnage de cette classe. */
    public QuestStep forBreed(Breed breed) {
        return new QuestStep(id, objectives.stream().filter(objective -> objective.concerns(breed)).toList(), reward,
                endsQuest);
    }

    public Optional<QuestObjective> objective(int objectiveId) {
        return objectives.stream().filter(objective -> objective.id() == objectiveId).findFirst();
    }
}
