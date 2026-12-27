package fr.emu129.domain.quest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.IntStream;

import fr.emu129.domain.character.Breed;

/**
 * Quête : des étapes faites l'une après l'autre. Son nom, et ceux de ses étapes, sont dans le fichier lang
 * « quests » du client.
 */
public record Quest(int id, List<QuestStep> steps) {

    public Quest {
        steps = List.copyOf(steps);
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("Quest " + id + " has no step");
        }
        Set<Integer> objectiveIds = new HashSet<>();
        steps.forEach(step -> step.objectives().forEach(objective -> {
            if (!objectiveIds.add(objective.id())) {
                throw new IllegalArgumentException("Objective " + objective.id() + " twice in quest " + id);
            }
        }));
    }

    /** La quête telle que la voit un personnage de cette classe, sans les objectifs réservés aux autres. */
    public Quest forBreed(Breed breed) {
        return new Quest(id, steps.stream().map(step -> step.forBreed(breed)).toList());
    }

    public QuestStep firstStep() {
        return steps.getFirst();
    }

    public Optional<QuestStep> step(int stepId) {
        return steps.stream().filter(step -> step.id() == stepId).findFirst();
    }

    /** L'étape qui suit celle-ci ; vide après la dernière, ou après une étape qui termine la quête. */
    public Optional<QuestStep> stepAfter(int stepId) {
        if (step(stepId).filter(QuestStep::endsQuest).isPresent()) {
            return Optional.empty();
        }
        OptionalInt index = indexOf(stepId);
        return index.isPresent() && index.getAsInt() + 1 < steps.size()
                ? Optional.of(steps.get(index.getAsInt() + 1)) : Optional.empty();
    }

    /** Étapes déjà faites avant celle-ci, de la plus récente à la plus ancienne (ordre attendu par le client). */
    public List<Integer> stepIdsBefore(int stepId) {
        List<Integer> before = new ArrayList<>(steps.subList(0, indexOf(stepId).orElse(0)).stream()
                .map(QuestStep::id).toList());
        return before.reversed();
    }

    /** Étapes qui restent après celle-ci, dans l'ordre. */
    public List<Integer> stepIdsAfter(int stepId) {
        List<Integer> after = new ArrayList<>();
        Optional<QuestStep> next = stepAfter(stepId);
        while (next.isPresent()) {
            after.add(next.get().id());
            next = stepAfter(next.get().id());
        }
        return List.copyOf(after);
    }

    /** L'étape où se trouve cet objectif. */
    public Optional<QuestStep> stepOf(int objectiveId) {
        return steps.stream().filter(step -> step.objective(objectiveId).isPresent()).findFirst();
    }

    private OptionalInt indexOf(int stepId) {
        return IntStream.range(0, steps.size()).filter(index -> steps.get(index).id() == stepId).findFirst();
    }
}
