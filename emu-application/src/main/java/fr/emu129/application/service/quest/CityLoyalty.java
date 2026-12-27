package fr.emu129.application.service.quest;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.Specialization;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.quest.CityQuest;
import fr.emu129.domain.quest.OrderQuest;
import fr.emu129.domain.quest.QuestProgress;

/**
 * Ce que valent les quêtes de sa cité : un niveau d'alignement, ou un rang dans un ordre. Une quête de cité ne se fait
 * qu'une fois : celui qui revient y retrouve le niveau des quêtes qu'il a terminées. Les épreuves des ordres, elles, se
 * refont après avoir quitté l'ordre ou la cité.
 */
public final class CityLoyalty {

    private final List<CityQuest> quests;
    private final List<OrderQuest> trials;
    private final CharacterQuestRepository progress;
    private final Allegiances allegiances;

    public CityLoyalty(QuestRepository quests, CharacterQuestRepository progress, Allegiances allegiances) {
        this.quests = List.copyOf(quests.findCityQuests());
        this.trials = List.copyOf(quests.findOrderQuests());
        this.progress = Objects.requireNonNull(progress, "progress");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
    }

    /** Il vient de faire quelque chose : terminer une quête de sa cité lui en rapporte le niveau ou le rang. */
    public void witness(CharacterId id, Deed deed) {
        if (deed instanceof Deed.QuestFinished finished) {
            quests.stream().filter(quest -> quest.questId() == finished.questId())
                    .forEach(quest -> allegiances.raiseLevel(id, quest.alignment(), quest.level()));
            trials.stream().filter(trial -> trial.questId() == finished.questId())
                    .forEach(trial -> allegiances.change(id, current -> promoted(current, trial)));
        }
    }

    /** Un rang s'obtient dans sa cité, et jamais pour redescendre. */
    private static Allegiance promoted(Allegiance current, OrderQuest trial) {
        Specialization before = Specialization.of(current.specialization());
        Specialization gained = Specialization.of(trial.specialization());
        boolean ofHisCity = gained.order().filter(order -> order.alignment() == current.alignment()).isPresent();
        return ofHisCity && gained.rank() == before.rank() + 1 && (before.rank() == 0
                || before.order().equals(gained.order())) ? current.specializing(trial.specialization()) : current;
    }

    /**
     * Son camp, son honneur ou son ordre vient de changer : son niveau reprend où ses quêtes l'avaient laissé, et qui n'a
     * plus d'ordre oublie les épreuves terminées pour pouvoir les refaire, et celles que son maître lui avait confiées.
     */
    public void changed(CharacterId id) {
        if (Specialization.of(allegiances.of(id).specialization()).order().isEmpty()) {
            progress.load(id).stream()
                    .filter(quest -> trials.stream().anyMatch(trial -> trial.questId() == quest.questId()
                            && (quest.finished() || Specialization.of(trial.specialization()).rank() > 1)))
                    .forEach(quest -> progress.forget(id, quest.questId()));
        }
        Alignment alignment = allegiances.of(id).alignment();
        if (quests.stream().noneMatch(quest -> quest.alignment() == alignment)) {
            return;
        }
        Set<Integer> finished = progress.load(id).stream().filter(QuestProgress::finished)
                .map(QuestProgress::questId).collect(Collectors.toSet());
        quests.stream().filter(quest -> quest.alignment() == alignment && finished.contains(quest.questId()))
                .mapToInt(CityQuest::level).max()
                .ifPresent(level -> allegiances.raiseLevel(id, alignment, level));
    }
}
