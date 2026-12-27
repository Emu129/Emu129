package fr.emu129.application.service.item;

import java.util.Objects;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.item.Wearer;
import fr.emu129.domain.quest.QuestProgress;

/** Ce que les conditions des objets regardent d'un joueur : sa fiche, et ses quêtes en cours (Qa). */
public record Wearers(CharacterQuestRepository quests) {

    public Wearers {
        Objects.requireNonNull(quests, "quests");
    }

    public Wearer of(OnlinePlayer player) {
        return player.character().wearer().withOngoingQuests(quests.load(player.character().id()).stream()
                .filter(QuestProgress::ongoing)
                .map(QuestProgress::questId)
                .collect(Collectors.toUnmodifiableSet()));
    }
}
