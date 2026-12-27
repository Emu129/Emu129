package fr.emu129.application.service.item;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.item.Wearer;
import fr.emu129.domain.quest.QuestProgress;

/** Ce que les conditions regardent d'un joueur : sa fiche, ses quêtes en cours (Qa) et leurs objectifs remplis (Qo). */
public record Wearers(CharacterQuestRepository quests) {

    public Wearers {
        Objects.requireNonNull(quests, "quests");
    }

    public Wearer of(OnlinePlayer player) {
        List<QuestProgress> all = quests.load(player.character().id());
        List<QuestProgress> ongoing = all.stream().filter(QuestProgress::ongoing).toList();
        return player.character().wearer().withQuests(
                ongoing.stream().map(QuestProgress::questId).collect(Collectors.toUnmodifiableSet()),
                ongoing.stream().flatMap(quest -> quest.completedObjectives().stream())
                        .collect(Collectors.toUnmodifiableSet()),
                all.stream().filter(QuestProgress::finished).map(QuestProgress::questId)
                        .collect(Collectors.toUnmodifiableSet()));
    }
}
