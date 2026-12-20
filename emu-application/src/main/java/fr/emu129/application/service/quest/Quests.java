package fr.emu129.application.service.quest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.quest.QuestJournalEntry;
import fr.emu129.application.port.in.quest.QuestJournalPage;
import fr.emu129.application.port.in.quest.QuestJournalUseCase;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestGreeting;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestProgress;
import fr.emu129.domain.quest.QuestReward;

/**
 * Les quêtes des personnages : les commencer, remplir leurs objectifs (par un dialogue, en remettant des objets à
 * un PNJ, en découvrant une carte ou en gagnant un combat), passer d'une étape à la suivante et en recevoir les
 * récompenses. Le joueur en jeu est prévenu : nouvelle quête, quête mise à jour, quête terminée.
 */
public final class Quests implements QuestJournalUseCase {

    private final QuestRepository quests;
    private final CharacterQuestRepository progress;
    private final PresenceRegistry presence;
    private final Progressions progressions;
    private final Gifts gifts;
    private final Inventories inventories;
    private final Spellbooks spellbooks;

    public Quests(QuestRepository quests, CharacterQuestRepository progress, PresenceRegistry presence,
                  Progressions progressions, Gifts gifts, Inventories inventories, Spellbooks spellbooks) {
        this.quests = Objects.requireNonNull(quests, "quests");
        this.progress = Objects.requireNonNull(progress, "progress");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
    }

    @Override
    public List<QuestJournalEntry> journal(CharacterId characterId) {
        return progress.load(characterId).stream()
                .map(found -> new QuestJournalEntry(found.questId(), found.finished()))
                .toList();
    }

    @Override
    public Optional<QuestJournalPage> page(CharacterId characterId, int questId) {
        return find(characterId, questId)
                .filter(QuestProgress::ongoing)
                .flatMap(current -> quests.findQuest(questId).flatMap(quest -> quest.step(current.stepId())
                        .map(step -> new QuestJournalPage(questId, step.id(),
                                step.objectives().stream()
                                        .map(objective -> new QuestJournalPage.Objective(objective.id(),
                                                current.completedObjectives().contains(objective.id())))
                                        .toList(),
                                quest.stepIdsBefore(step.id()), quest.stepIdsAfter(step.id())))));
    }

    public Optional<QuestProgress> find(CharacterId characterId, int questId) {
        return progress.load(characterId).stream().filter(found -> found.questId() == questId).findFirst();
    }

    /** Les quêtes qu'il a en cours, que regardent certaines conditions d'objets. */
    public Set<Integer> ongoingQuestIds(CharacterId characterId) {
        return progress.load(characterId).stream()
                .filter(QuestProgress::ongoing)
                .map(QuestProgress::questId)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Commence une quête qu'il n'a jamais commencée.
     *
     * @return faux si la quête n'existe pas, ou s'il l'a déjà commencée ou terminée
     */
    public boolean start(CharacterId characterId, int questId) {
        Optional<Quest> quest = quests.findQuest(questId);
        if (quest.isEmpty() || find(characterId, questId).isPresent()) {
            return false;
        }
        progress.save(characterId, QuestProgress.start(quest.get()));
        notify(characterId, new GameNotification.QuestStarted(questId));
        return true;
    }

    /**
     * Remplit un objectif de l'étape où il en est.
     *
     * @return faux s'il n'a pas la quête de cet objectif en cours, ou si l'objectif ne peut pas encore être rempli
     */
    public boolean completeObjective(CharacterId characterId, int objectiveId) {
        return quests.findQuestOfObjective(objectiveId)
                .map(quest -> complete(characterId, quest, List.of(objectiveId)))
                .orElse(false);
    }

    /**
     * La question par laquelle ce PNJ l'accueille, d'après ses quêtes. Le PNJ prend au passage les objets que
     * l'étape en cours lui fait rapporter, s'il les a tous (accueil « objets remis »).
     *
     * @return vide pour l'accueil habituel du PNJ
     */
    public OptionalInt greetingFor(CharacterId characterId, int npcTemplateId) {
        List<QuestGreeting> greetings = quests.findGreetings(npcTemplateId);
        met(characterId, npcTemplateId, greetings.stream()
                .filter(greeting -> greeting.when() == QuestGreeting.When.ITEMS_BROUGHT)
                .map(QuestGreeting::questId)
                .collect(Collectors.toUnmodifiableSet()));
        for (QuestGreeting greeting : greetings) {
            Optional<QuestProgress> current = find(characterId, greeting.questId());
            boolean matches = switch (greeting.when()) {
                case AVAILABLE -> current.isEmpty() && quests.findQuest(greeting.questId()).isPresent();
                case ONGOING -> current.filter(QuestProgress::ongoing).isPresent();
                case FINISHED -> current.filter(QuestProgress::finished).isPresent();
                case ITEMS_BROUGHT -> current.filter(QuestProgress::ongoing).isPresent()
                        && bringItems(characterId, greeting.questId(), npcTemplateId);
            };
            if (matches) {
                return OptionalInt.of(greeting.questionId());
            }
        }
        return OptionalInt.empty();
    }

    /**
     * Remet au PNJ tous les objets que l'étape en cours lui fait rapporter ou montrer : rien n'est pris s'il en
     * manque un seul. Les objets rapportés quittent l'inventaire ; les objets montrés y restent.
     *
     * @return vrai si au moins un objectif a été rempli
     */
    public boolean bringItems(CharacterId characterId, int questId, int npcTemplateId) {
        Optional<Quest> quest = quests.findQuest(questId);
        Optional<QuestProgress> current = find(characterId, questId);
        if (quest.isEmpty() || current.isEmpty()) {
            return false;
        }
        List<QuestObjective> asked = current.get().pendingObjectives(quest.get()).stream()
                .filter(objective -> objective.type().asksForItems() && objective.npcId() == npcTemplateId)
                .toList();
        if (asked.isEmpty()) {
            return false;
        }
        Inventory inventory = inventories.of(characterId);
        Map<Integer, Integer> needed = asked.stream().collect(Collectors.toMap(QuestObjective::itemTemplateId,
                QuestObjective::quantity, Integer::sum));
        boolean hasAll = needed.entrySet().stream()
                .allMatch(entry -> carried(inventory, entry.getKey()) >= entry.getValue());
        if (!hasAll) {
            return false;
        }
        asked.stream()
                .filter(objective -> objective.type() == ObjectiveType.BRING_ITEM)
                .forEach(objective -> take(characterId, objective.itemTemplateId(), objective.quantity()));
        return complete(characterId, quest.get(), asked.stream().map(QuestObjective::id).toList());
    }

    /**
     * Il vient d'aborder ce PNJ : le PNJ remplit d'office les objectifs « aller voir » et « retourner voir » qui le
     * désignent, sauf ceux qu'une réponse de dialogue remplit, et prend les objets qu'on lui rapporte s'ils y sont
     * tous.
     *
     * @param handingOver quêtes dont le PNJ prend les objets par un accueil « objets remis »
     */
    public void met(CharacterId characterId, int npcTemplateId, Set<Integer> handingOver) {
        for (QuestProgress current : progress.load(characterId)) {
            if (!current.ongoing() || handingOver.contains(current.questId())) {
                continue;
            }
            quests.findQuest(current.questId()).ifPresent(quest -> {
                bringItems(characterId, quest.id(), npcTemplateId);
                List<Integer> visits = find(characterId, quest.id())
                        .map(now -> now.pendingObjectives(quest).stream()
                                .filter(objective -> objective.npcId() == npcTemplateId
                                        && (objective.type() == ObjectiveType.TALK_TO_NPC
                                        || objective.type() == ObjectiveType.RETURN_TO_NPC)
                                        && !quests.completedByDialog(objective.id()))
                                .map(QuestObjective::id)
                                .toList())
                        .orElse(List.of());
                if (!visits.isEmpty()) {
                    complete(characterId, quest, visits);
                }
            });
        }
    }

    /** Il vient d'arriver sur cette carte : les objectifs qui demandaient de la découvrir sont remplis. */
    public void mapEntered(CharacterId characterId, int mapId) {
        forEachOngoing(characterId, (quest, current) -> current.pendingObjectives(quest).stream()
                .filter(objective -> objective.type() == ObjectiveType.DISCOVER_MAP && objective.mapId() == mapId)
                .map(QuestObjective::id)
                .toList());
    }

    /**
     * Il vient de gagner un combat contre ces monstres : les objectifs qui demandaient d'en vaincre assez sont
     * remplis.
     *
     * @param defeated nombre de monstres vaincus de chaque espèce
     */
    public void monstersDefeated(CharacterId characterId, Map<Integer, Integer> defeated) {
        if (defeated.isEmpty()) {
            return;
        }
        forEachOngoing(characterId, (quest, current) -> current.pendingObjectives(quest).stream()
                .filter(objective -> objective.type().asksForVictory()
                        && defeated.getOrDefault(objective.monsterId(), 0) >= objective.quantity())
                .map(QuestObjective::id)
                .toList());
    }

    /** Efface une quête du personnage, qui pourra la recommencer (maîtres du jeu). */
    public boolean forget(CharacterId characterId, int questId) {
        return progress.forget(characterId, questId);
    }

    private interface ObjectivesToComplete {
        List<Integer> of(Quest quest, QuestProgress current);
    }

    private void forEachOngoing(CharacterId characterId, ObjectivesToComplete selection) {
        for (QuestProgress current : progress.load(characterId)) {
            if (current.ongoing()) {
                quests.findQuest(current.questId()).ifPresent(quest -> {
                    List<Integer> objectives = selection.of(quest, current);
                    if (!objectives.isEmpty()) {
                        complete(characterId, quest, objectives);
                    }
                });
            }
        }
    }

    private boolean complete(CharacterId characterId, Quest quest, Collection<Integer> objectiveIds) {
        Optional<QuestProgress.Advance> advance = find(characterId, quest.id())
                .flatMap(current -> current.complete(quest, objectiveIds));
        if (advance.isEmpty()) {
            return false;
        }
        progress.save(characterId, advance.get().progress());
        advance.get().finishedStep().ifPresent(step -> reward(characterId, step.reward()));
        notify(characterId, advance.get().questFinished()
                ? new GameNotification.QuestFinished(quest.id())
                : new GameNotification.QuestUpdated(quest.id()));
        return true;
    }

    /** Expérience donnée par une étape de quête ou par un PNJ au détour d'un dialogue de quête. */
    public void giveExperience(CharacterId characterId, long amount) {
        if (amount > 0) {
            notify(characterId, new GameNotification.ExperienceGained(amount));
            progressions.gainExperience(characterId, amount);
        }
    }

    private void reward(CharacterId characterId, QuestReward reward) {
        giveExperience(characterId, reward.experience());
        if (reward.kamas() > 0) {
            gifts.giveKamas(characterId, reward.kamas());
        }
        reward.items().forEach(item -> gifts.giveItem(characterId, item.templateId(), item.quantity(), false));
        if (!reward.spells().isEmpty()) {
            Spellbook spellbook = spellbooks.load(characterId);
            List<Integer> learned = new ArrayList<>();
            for (int spellId : reward.spells()) {
                if (spellbook.find(spellId).isEmpty()) {
                    spellbook = spellbook.teach(spellId, 1);
                    learned.add(spellId);
                }
            }
            if (!learned.isEmpty()) {
                spellbooks.save(characterId, spellbook);
                notify(characterId, new GameNotification.SpellsChanged(spellbook));
                learned.forEach(spellId -> notify(characterId, new GameNotification.SpellLearned(spellId)));
            }
        }
    }

    /** Exemplaires de ce modèle dans le sac (les objets portés ne comptent pas). */
    private static int carried(Inventory inventory, int templateId) {
        return inventory.items().stream()
                .filter(item -> !item.isEquipped() && item.template().id() == templateId)
                .mapToInt(Item::quantity)
                .sum();
    }

    private void take(CharacterId characterId, int templateId, int quantity) {
        int left = quantity;
        Inventory inventory = inventories.of(characterId);
        for (Item item : inventory.items()) {
            if (left == 0) {
                break;
            }
            if (!item.isEquipped() && item.template().id() == templateId) {
                int taken = Math.min(left, item.quantity());
                inventory = inventories.apply(characterId, inventory, inventory.remove(item.id(), taken).orElseThrow());
                left -= taken;
            }
        }
        notify(characterId, new GameNotification.ItemsGiven(templateId, quantity - left));
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }
}
