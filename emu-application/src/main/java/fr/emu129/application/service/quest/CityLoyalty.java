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
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.quest.CityQuest;
import fr.emu129.domain.quest.QuestProgress;

/**
 * Le niveau d'alignement que valent les quêtes de sa cité. Une quête ne se fait qu'une fois : celui qui revient dans une
 * cité y retrouve le niveau des quêtes qu'il y a terminées.
 */
public final class CityLoyalty {

    private final List<CityQuest> quests;
    private final CharacterQuestRepository progress;
    private final Allegiances allegiances;

    public CityLoyalty(QuestRepository quests, CharacterQuestRepository progress, Allegiances allegiances) {
        this.quests = List.copyOf(quests.findCityQuests());
        this.progress = Objects.requireNonNull(progress, "progress");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
    }

    /** Il vient de faire quelque chose : terminer une quête de sa cité lui en rapporte le niveau. */
    public void witness(CharacterId id, Deed deed) {
        if (deed instanceof Deed.QuestFinished finished) {
            quests.stream().filter(quest -> quest.questId() == finished.questId())
                    .forEach(quest -> allegiances.raiseLevel(id, quest.alignment(), quest.level()));
        }
    }

    /** Il vient de rejoindre un camp : son niveau reprend où ses quêtes l'avaient laissé. */
    public void joined(CharacterId id) {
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
