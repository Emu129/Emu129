package fr.emu129.application.service.npc;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.in.npc.TalkToNpcUseCase;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;

/**
 * Suit la conversation de chaque joueur : seule une réponse proposée par la question en cours est acceptée.
 * Les effets d'une réponse s'enchaînent dans l'ordre : dons d'objets ou de kamas, métier appris, puis question
 * suivante, téléportation, ouverture du coffre en banque ou fermeture. Un maître de métier qui ne peut pas
 * apprendre son métier au joueur le lui dit (question 336) au lieu de poursuivre. Une réponse sans effet ferme simplement le
 * dialogue.
 *
 * <p>Les quêtes changent l'accueil d'un PNJ selon où en est le joueur ; une réponse peut commencer une quête,
 * remplir un objectif ou donner de l'expérience avant d'enchaîner.
 */
public final class TalkToNpcService implements TalkToNpcUseCase {

    /** « Désolé, je ne peux pas vous apprendre ce métier… » */
    static final int JOB_REFUSED_QUESTION = 336;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final NpcRepository npcs;
    private final TeleportUseCase teleport;
    private final Gifts gifts;
    private final BankRepository banks;
    private final Optional<Jobs> jobs;
    private final Optional<Quests> quests;
    private final Map<CharacterId, Conversation> conversations = new ConcurrentHashMap<>();

    public TalkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                            NpcRepository npcs, TeleportUseCase teleport, Gifts gifts, BankRepository banks) {
        this(presence, maps, populations, npcs, teleport, gifts, banks, Optional.empty());
    }

    /** @param jobs métiers, appris chez les maîtres de métier ; vide pour aucun */
    public TalkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                            NpcRepository npcs, TeleportUseCase teleport, Gifts gifts, BankRepository banks,
                            Optional<Jobs> jobs) {
        this(presence, maps, populations, npcs, teleport, gifts, banks, jobs, Optional.empty());
    }

    /**
     * @param jobs   métiers, appris chez les maîtres de métier ; vide pour aucun
     * @param quests quêtes, qui changent les dialogues ; vide pour aucune
     */
    public TalkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                            NpcRepository npcs, TeleportUseCase teleport, Gifts gifts, BankRepository banks,
                            Optional<Jobs> jobs, Optional<Quests> quests) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.quests = Objects.requireNonNull(quests, "quests");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.banks = Objects.requireNonNull(banks, "banks");
    }

    @Override
    public DialogStep startDialog(CharacterId characterId, int npcActorId) {
        conversations.remove(characterId);
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new DialogStep.Refused("not in game");
        }
        Optional<Npc> npc = maps.findById(player.get().mapId())
                .map(populations::of)
                .flatMap(population -> population.npcs().stream()
                        .filter(found -> found.actorId() == npcActorId)
                        .findFirst());
        if (npc.isEmpty()) {
            return new DialogStep.Refused("no NPC " + npcActorId + " on map " + player.get().mapId());
        }
        if (!npc.get().template().talks()) {
            return new DialogStep.Refused("NPC " + npc.get().template().id() + " has no dialog");
        }
        int templateId = npc.get().template().id();
        int greeting = quests.map(known -> known.greetingFor(characterId, templateId))
                .filter(OptionalInt::isPresent)
                .map(OptionalInt::getAsInt)
                .orElse(npc.get().template().greetingQuestionId());
        return ask(player.get(), npcActorId, greeting);
    }

    @Override
    public DialogStep answer(CharacterId characterId, int questionId, int answerId) {
        Conversation conversation = conversations.get(characterId);
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (conversation == null || player.isEmpty() || conversation.question().id() != questionId
                || !conversation.question().answers().contains(answerId)) {
            conversations.remove(characterId);
            return new DialogStep.Refused("unexpected answer " + answerId + " to question " + questionId);
        }
        Optional<NpcAnswer> answer = npcs.findAnswer(answerId);
        if (answer.isEmpty()) {
            conversations.remove(characterId);
            return new DialogStep.Ended();
        }
        for (AnswerAction action : answer.get().actions()) {
            switch (action) {
                case AnswerAction.AskQuestion next -> {
                    return ask(player.get(), conversation.npcActorId(), next.questionId());
                }
                case AnswerAction.Teleport destination -> {
                    conversations.remove(characterId);
                    TeleportResult result = teleport.teleport(characterId, destination.destination().mapId(),
                            OptionalInt.of(destination.destination().cellId()));
                    return result instanceof TeleportResult.Teleported teleported
                            ? new DialogStep.Teleported(teleported)
                            : new DialogStep.Ended();
                }
                case AnswerAction.OpenBank bank -> {
                    conversations.remove(characterId);
                    return new DialogStep.BankRequested();
                }
                case AnswerAction.EndDialog end -> {
                    conversations.remove(characterId);
                    return new DialogStep.Ended();
                }
                case AnswerAction.GiveItem gift -> gifts.giveItem(characterId, gift.templateId(), gift.quantity(), false);
                case AnswerAction.GiveKamas gift -> gifts.giveKamas(characterId, gift.amount());
                case AnswerAction.GiveExperience gift ->
                        quests.ifPresent(known -> known.giveExperience(characterId, gift.amount()));
                case AnswerAction.StartQuest start -> quests.ifPresent(known -> known.start(characterId, start.questId()));
                case AnswerAction.CompleteObjective done ->
                        quests.ifPresent(known -> known.completeObjective(characterId, done.objectiveId()));
                case AnswerAction.LearnJob learn -> {
                    boolean learned = jobs.map(known -> known.learn(characterId, learn.jobId()))
                            .filter(Jobs.Learning.Learned.class::isInstance)
                            .isPresent();
                    if (!learned) {
                        return ask(player.get(), conversation.npcActorId(), JOB_REFUSED_QUESTION);
                    }
                }
            }
        }
        conversations.remove(characterId);
        return new DialogStep.Ended();
    }

    @Override
    public void leaveDialog(CharacterId characterId) {
        conversations.remove(characterId);
    }

    private DialogStep ask(OnlinePlayer player, int npcActorId, int questionId) {
        Optional<NpcQuestion> question = npcs.findQuestion(questionId);
        if (question.isEmpty()) {
            conversations.remove(player.character().id());
            return new DialogStep.Ended();
        }
        conversations.put(player.character().id(), new Conversation(npcActorId, question.get()));
        long bankCost = question.get().mentionsBankCost()
                ? banks.load(player.character().accountId()).openingCost()
                : 0;
        return new DialogStep.Question(npcActorId, questionId,
                question.get().parametersFor(player.character().name().value(), bankCost), question.get().answers());
    }

    private record Conversation(int npcActorId, NpcQuestion question) {
    }
}
