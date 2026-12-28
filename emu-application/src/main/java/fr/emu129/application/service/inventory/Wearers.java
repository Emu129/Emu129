package fr.emu129.application.service.inventory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.MarriageRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.CivilStatus;
import fr.emu129.domain.item.Wearer;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.quest.QuestProgress;

/**
 * Ce que les conditions regardent d'un joueur : sa fiche, ses quêtes en cours (Qa) et leurs objectifs remplis (Qo),
 * ses métiers (PJ, Pj), son mariage (PR), son rang (PX), la sous-zone où il se trouve (PB) et sa monture (Pq).
 *
 * @param subAreas sous-zone d'une carte, vide si on ne la connaît pas
 * @param mounts   a-t-il une monture équipée
 */
public record Wearers(CharacterQuestRepository quests, Optional<Jobs> jobs, Optional<MarriageRepository> marriages,
                      IntFunction<OptionalInt> subAreas, Predicate<CharacterId> mounts) {

    public Wearers {
        Objects.requireNonNull(quests, "quests");
        Objects.requireNonNull(jobs, "jobs");
        Objects.requireNonNull(marriages, "marriages");
        Objects.requireNonNull(subAreas, "subAreas");
        Objects.requireNonNull(mounts, "mounts");
    }

    /** Là où personne n'a de métier ni de conjoint. */
    public Wearers(CharacterQuestRepository quests) {
        this(quests, Optional.empty(), Optional.empty(), mapId -> OptionalInt.empty(), id -> false);
    }

    public Wearer of(OnlinePlayer player) {
        CharacterId id = player.character().id();
        List<QuestProgress> all = quests.load(id);
        List<QuestProgress> ongoing = all.stream().filter(QuestProgress::ongoing).toList();
        return Wearer.of(player.character()).withQuests(
                ongoing.stream().map(QuestProgress::questId).collect(Collectors.toUnmodifiableSet()),
                ongoing.stream().flatMap(quest -> quest.completedObjectives().stream())
                        .collect(Collectors.toUnmodifiableSet()),
                all.stream().filter(QuestProgress::finished).map(QuestProgress::questId)
                        .collect(Collectors.toUnmodifiableSet()))
                .withCivilStatus(civilStatus(id, player));
    }

    private CivilStatus civilStatus(CharacterId id, OnlinePlayer player) {
        Map<Integer, Integer> levels = jobs.map(known -> known.of(id).all().stream()
                .collect(Collectors.toMap(CharacterJob::jobId, CharacterJob::level))).orElse(Map.of());
        return new CivilStatus(levels, jobs.map(known -> known.currentJob(id)).orElse(OptionalInt.empty()),
                marriages.flatMap(couples -> couples.findSpouse(id)).isPresent(), player.gameMaster(),
                subAreas.apply(player.mapId()), mounts.test(id));
    }
}
