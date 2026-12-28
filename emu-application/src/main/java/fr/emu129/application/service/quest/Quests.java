package fr.emu129.application.service.quest;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.quest.QuestJournalEntry;
import fr.emu129.application.port.in.quest.QuestJournalPage;
import fr.emu129.application.port.in.quest.QuestJournalUseCase;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.QuestNotification;
import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.deed.DeedAnnouncer;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.ItemConditions;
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
    private final Clock clock;
    private final Spellbooks spellbooks;
    private final DeedAnnouncer deeds = new DeedAnnouncer();
    private BiPredicate<OnlinePlayer, ItemConditions> conditions = (player, asked) -> true;
    private BiPredicate<CharacterId, Integer> practices = (characterId, jobId) -> true;

    public Quests(QuestRepository quests, CharacterQuestRepository progress, PresenceRegistry presence,
                  Progressions progressions, Gifts gifts, Inventories inventories, Spellbooks spellbooks) {
        this(quests, progress, presence, progressions, gifts, inventories, spellbooks, Clock.systemUTC());
    }

    /** @param clock heure à laquelle une quête se termine, pour celles qui se refont */
    public Quests(QuestRepository quests, CharacterQuestRepository progress, PresenceRegistry presence,
                  Progressions progressions, Gifts gifts, Inventories inventories, Spellbooks spellbooks, Clock clock) {
        this.quests = Objects.requireNonNull(quests, "quests");
        this.progress = Objects.requireNonNull(progress, "progress");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** @param check vrai si ce joueur remplit les conditions d'un accueil */
    public void checkConditionsWith(BiPredicate<OnlinePlayer, ItemConditions> check) {
        this.conditions = Objects.requireNonNull(check, "check");
    }

    /** @param check vrai si ce personnage exerce ce métier */
    public void checkJobsWith(BiPredicate<CharacterId, Integer> check) {
        this.practices = Objects.requireNonNull(check, "check");
    }

    /** Prévient listener de ce que font les personnages, pour leurs succès. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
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
                .flatMap(current -> questFor(characterId, questId).flatMap(quest -> quest.step(current.stepId())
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

    /** Toutes les quêtes qu'il a commencées, terminées comprises. */
    public List<QuestProgress> progressOf(CharacterId characterId) {
        return progress.load(characterId);
    }

    /** Où il en est ; vide aussi quand il peut recommencer la quête, comme s'il ne l'avait jamais faite. */
    private Optional<QuestProgress> standing(CharacterId characterId, int questId) {
        return find(characterId, questId)
                .filter(current -> current.ongoing() || quests.findQuest(questId)
                        .filter(quest -> quest.canRestart(current, clock.instant())).isEmpty());
    }

    /** La quête telle que la voit ce personnage : certains objectifs sont réservés à une classe. */
    private Optional<Quest> questFor(CharacterId characterId, int questId) {
        Optional<Quest> quest = quests.findQuest(questId);
        return presence.find(characterId)
                .map(player -> quest.map(found -> found.forBreed(player.character().breed())))
                .orElse(quest);
    }

    /** Les quêtes qu'il a en cours, que regardent certaines conditions d'objets. */
    public Set<Integer> ongoingQuestIds(CharacterId characterId) {
        return progress.load(characterId).stream()
                .filter(QuestProgress::ongoing)
                .map(QuestProgress::questId)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Commence une quête qu'il n'a jamais commencée, ou qu'il est temps de refaire.
     *
     * @return faux si la quête n'existe pas, ou s'il l'a déjà commencée ou terminée
     */
    public boolean start(CharacterId characterId, int questId) {
        Optional<Quest> quest = questFor(characterId, questId);
        if (quest.isEmpty() || standing(characterId, questId).isPresent()) {
            return false;
        }
        progress.save(characterId, QuestProgress.start(quest.get()));
        notify(characterId, new QuestNotification.QuestStarted(questId));
        return true;
    }

    /** Fait passer sa quête en cours à cette étape, au début : il a choisi un autre chemin que celui où il en était. */
    public void moveToStep(CharacterId characterId, int stepId) {
        quests.findQuestIdOfStep(stepId).flatMap(questId -> find(characterId, questId))
                .filter(QuestProgress::ongoing)
                .ifPresent(current -> {
                    progress.save(characterId, current.movedTo(stepId));
                    notify(characterId, new QuestNotification.QuestUpdated(current.questId()));
                });
    }

    /** Commence la première de ces quêtes qu'on peut lui proposer. */
    public void startNext(CharacterId characterId, List<Integer> questIds) {
        questIds.stream().filter(questId -> isAvailable(characterId, questId)).findFirst()
                .ifPresent(questId -> start(characterId, questId));
    }

    /** Vrai s'il ne l'a pas commencée, ou s'il est temps de la refaire, et s'il exerce le métier qu'elle demande. */
    private boolean isAvailable(CharacterId characterId, int questId) {
        return standing(characterId, questId).isEmpty()
                && questFor(characterId, questId)
                .filter(quest -> quest.jobId() == 0 || practices.test(characterId, quest.jobId())).isPresent();
    }

    /**
     * Remplit un objectif de l'étape où il en est.
     *
     * @return faux s'il n'a pas la quête de cet objectif en cours, ou si l'objectif ne peut pas encore être rempli
     */
    public boolean completeObjective(CharacterId characterId, int objectiveId) {
        return quests.findQuestOfObjective(objectiveId)
                .flatMap(quest -> questFor(characterId, quest.id()))
                .map(quest -> complete(characterId, quest, List.of(objectiveId)))
                .orElse(false);
    }

    /**
     * La question par laquelle ce PNJ l'accueille, d'après ses quêtes. Le PNJ prend au passage les objets que
     * l'étape en cours lui fait rapporter, s'il les a tous (accueil « objets remis »).
     *
     * @param mapId carte où se trouve le PNJ
     * @return vide pour l'accueil habituel du PNJ
     */
    public OptionalInt greetingFor(CharacterId characterId, int npcTemplateId, int mapId) {
        List<QuestGreeting> greetings = quests.findGreetings(npcTemplateId);
        Set<Integer> visited = met(characterId, npcTemplateId, greetings.stream()
                .filter(greeting -> greeting.when() == QuestGreeting.When.ITEMS_BROUGHT)
                .map(QuestGreeting::questId)
                .collect(Collectors.toUnmodifiableSet()));
        for (QuestGreeting greeting : greetings) {
            Optional<QuestProgress> current = standing(characterId, greeting.questId());
            boolean matches = concerns(greeting.audience(), characterId, current, mapId) && switch (greeting.when()) {
                case VISITED -> visited.contains(greeting.questId());
                case AVAILABLE -> isAvailable(characterId, greeting.questId());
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

    private boolean concerns(QuestGreeting.Audience audience, CharacterId characterId,
                             Optional<QuestProgress> current, int mapId) {
        if (audience.equals(QuestGreeting.Audience.EVERYONE)) {
            return true;
        }
        Optional<PlayerCharacter> character = presence.find(characterId).map(OnlinePlayer::character);
        return (audience.stepId() == 0 || current.filter(found -> found.stepId() == audience.stepId()).isPresent())
                && (audience.breedId() == 0
                || character.filter(found -> found.breed().id() == audience.breedId()).isPresent())
                && character.filter(found -> found.level().value() >= audience.minLevel()).isPresent()
                && (audience.itemTemplateId() == 0
                || inventories.of(characterId).carried(audience.itemTemplateId()) > 0)
                && (audience.mapId() == 0 || audience.mapId() == mapId)
                && (audience.finishedQuestId() == 0
                || find(characterId, audience.finishedQuestId()).filter(QuestProgress::finished).isPresent())
                && (audience.conditions().isEmpty() || presence.find(characterId)
                .filter(player -> conditions.test(player, audience.conditions())).isPresent());
    }

    /**
     * Remet au PNJ tous les objets que l'étape en cours lui fait rapporter ou montrer : rien n'est pris s'il en
     * manque un seul. Les objets rapportés quittent l'inventaire ; les objets montrés y restent.
     *
     * @return vrai si au moins un objectif a été rempli
     */
    public boolean bringItems(CharacterId characterId, int questId, int npcTemplateId) {
        Optional<Quest> quest = questFor(characterId, questId);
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
                .allMatch(entry -> inventory.carried(entry.getKey()) >= entry.getValue());
        if (!hasAll) {
            return false;
        }
        asked.stream()
                .filter(objective -> objective.type() == ObjectiveType.BRING_ITEM)
                .forEach(objective -> inventories.take(characterId, objective.itemTemplateId(), objective.quantity()));
        return complete(characterId, quest.get(), asked.stream().map(QuestObjective::id).toList());
    }

    /**
     * Donne à ce PNJ les pierres d'âme qui remplissent ses demandes : une demande de plusieurs âmes attend qu'il les
     * porte toutes, les autres se remplissent une à une.
     */
    public void handOverSouls(CharacterId characterId, int npcTemplateId) {
        forEachOngoing(characterId, (quest, current) -> {
            Inventory inventory = inventories.of(characterId);
            Map<Integer, Integer> carried = inventory.souls();
            List<QuestObjective> fulfilled = current.pendingObjectives(quest).stream()
                    .filter(objective -> objective.type() == ObjectiveType.BRING_SOULS
                            && objective.npcId() == npcTemplateId
                            && carried.getOrDefault(objective.monsterId(), 0) >= objective.quantity())
                    .toList();
            Map<Integer, Integer> wanted = fulfilled.stream().collect(Collectors.toMap(QuestObjective::monsterId,
                    QuestObjective::quantity, Math::max));
            inventories.takeItems(characterId, inventory.stonesFor(wanted));
            return fulfilled.stream().map(QuestObjective::id).toList();
        });
    }

    /**
     * Il vient d'aborder ce PNJ : le PNJ remplit d'office les objectifs « aller voir » et « retourner voir » qui le
     * désignent, sauf ceux qu'une réponse de dialogue remplit, et prend les objets qu'on lui rapporte s'ils y sont
     * tous.
     *
     * @param handingOver quêtes dont le PNJ prend les objets par un accueil « objets remis »
     * @return quêtes dont un objectif vient d'être rempli
     */
    public Set<Integer> met(CharacterId characterId, int npcTemplateId, Set<Integer> handingOver) {
        Set<Integer> advanced = new HashSet<>();
        for (QuestProgress current : progress.load(characterId)) {
            if (!current.ongoing() || handingOver.contains(current.questId())) {
                continue;
            }
            questFor(characterId, current.questId()).ifPresent(quest -> {
                if (bringItems(characterId, quest.id(), npcTemplateId)) {
                    advanced.add(quest.id());
                }
                List<Integer> visits = find(characterId, quest.id())
                        .map(now -> now.pendingObjectives(quest).stream()
                                .filter(objective -> objective.npcId() == npcTemplateId
                                        && (objective.type() == ObjectiveType.TALK_TO_NPC
                                        || objective.type() == ObjectiveType.RETURN_TO_NPC)
                                        && !quests.completedByDialog(objective.id()))
                                .map(QuestObjective::id)
                                .toList())
                        .orElse(List.of());
                if (!visits.isEmpty() && complete(characterId, quest, visits)) {
                    advanced.add(quest.id());
                }
            });
        }
        return advanced;
    }

    /**
     * Il vient d'arriver sur cette carte : les objectifs qui demandaient de la découvrir, ou sa zone, sont remplis. Si
     * l'objectif demande d'y laisser un objet, il attend que le joueur le porte. Une escorte arrive avec le joueur qui
     * porte l'objet de son protégé, et ne le quitte pas. S'il y a un objet à trouver, il le ramasse, pourvu qu'il porte
     * celui qu'il doit y laisser, une clef par exemple ; perdu, il le retrouve en revenant tant que l'étape dure.
     */
    public void mapEntered(CharacterId characterId, int mapId) {
        progress.load(characterId).stream().filter(QuestProgress::ongoing)
                .forEach(current -> questFor(characterId, current.questId())
                        .flatMap(quest -> quest.step(current.stepId()))
                        .ifPresent(step -> step.objectives().stream()
                                .filter(objective -> objective.foundItemId() > 0 && objective.mapIds().contains(mapId))
                                .filter(objective -> objective.itemTemplateId() == 0
                                        || current.completedObjectives().contains(objective.id())
                                        || inventories.of(characterId).carried(objective.itemTemplateId())
                                        >= objective.quantity())
                                .forEach(objective -> find(characterId, objective))));
        forEachOngoing(characterId, (quest, current) -> current.pendingObjectives(quest).stream()
                .filter(objective -> objective.mapIds().contains(mapId))
                .filter(objective -> objective.type() == ObjectiveType.ESCORT
                        ? inventories.of(characterId).carried(objective.itemTemplateId()) > 0
                        : objective.type().asksForDiscovery()
                        && (objective.itemTemplateId() == 0 || leaveItem(characterId, objective)))
                .map(QuestObjective::id)
                .toList());
    }

    private void find(CharacterId characterId, QuestObjective objective) {
        int missing = objective.quantity() - inventories.of(characterId).owned(objective.foundItemId());
        if (missing > 0) {
            gifts.giveItem(characterId, objective.foundItemId(), missing, false);
        }
    }

    private boolean leaveItem(CharacterId characterId, QuestObjective objective) {
        if (inventories.of(characterId).carried(objective.itemTemplateId()) < objective.quantity()) {
            return false;
        }
        inventories.take(characterId, objective.itemTemplateId(), objective.quantity());
        return true;
    }

    /**
     * Il vient de gagner un combat contre ces monstres : les objectifs qui demandaient d'en vaincre assez sont
     * remplis. Ceux qui nomment des cartes n'y comptent que là.
     *
     * @param defeated nombre de monstres vaincus de chaque espèce
     */
    public void monstersDefeated(CharacterId characterId, Map<Integer, Integer> defeated) {
        if (defeated.isEmpty()) {
            return;
        }
        int mapId = presence.find(characterId).map(OnlinePlayer::mapId).orElse(0);
        forEachOngoing(characterId, (quest, current) -> current.pendingObjectives(quest).stream()
                .filter(objective -> objective.type().asksForVictory()
                        && (objective.mapIds().isEmpty() || objective.mapIds().contains(mapId))
                        && defeated.getOrDefault(objective.monsterId(), 0) >= objective.quantity())
                .map(QuestObjective::id)
                .toList());
    }

    /** Il vient de gagner un défi contre un joueur : les objectifs qui le demandaient sont remplis. */
    public void duelWon(CharacterId characterId) {
        forEachOngoing(characterId, (quest, current) -> current.pendingObjectives(quest).stream()
                .filter(objective -> objective.type() == ObjectiveType.DUEL_PLAYER)
                .map(QuestObjective::id)
                .toList());
    }

    /**
     * Il vient de perdre un combat contre ces monstres : les objectifs qui demandaient de se laisser battre sont
     * remplis.
     */
    public void lostAgainst(CharacterId characterId, Set<Integer> monsters) {
        forEachOngoing(characterId, (quest, current) -> current.pendingObjectives(quest).stream()
                .filter(objective -> objective.type() == ObjectiveType.LOSE_FIGHT
                        && monsters.contains(objective.monsterId()))
                .map(QuestObjective::id)
                .toList());
    }

    /** Efface une quête du personnage, qui pourra la recommencer (maîtres du jeu). */
    public boolean forget(CharacterId characterId, int questId) {
        return progress.forget(characterId, questId);
    }

    /**
     * Remplit tout ce qui reste de l'étape en cours, sans rien prendre au joueur, et lui donne sa récompense (maîtres
     * du jeu).
     *
     * @return faux s'il n'a pas cette quête en cours
     */
    public boolean finishStep(CharacterId characterId, int questId) {
        return questFor(characterId, questId).flatMap(quest -> find(characterId, questId)
                        .map(current -> complete(characterId, quest, current.pendingObjectives(quest).stream()
                                .map(QuestObjective::id).toList())))
                .orElse(false);
    }

    private interface ObjectivesToComplete {
        List<Integer> of(Quest quest, QuestProgress current);
    }

    private void forEachOngoing(CharacterId characterId, ObjectivesToComplete selection) {
        for (QuestProgress current : progress.load(characterId)) {
            if (current.ongoing()) {
                questFor(characterId, current.questId()).ifPresent(quest -> {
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
        QuestProgress after = advance.get().progress();
        progress.save(characterId, after.finished() ? after.finishedOn(clock.instant()) : after);
        advance.get().finishedStep().ifPresent(step -> reward(characterId, step.reward()));
        notify(characterId, advance.get().questFinished()
                ? new QuestNotification.QuestFinished(quest.id())
                : new QuestNotification.QuestUpdated(quest.id()));
        if (advance.get().questFinished()) {
            deeds.announce(characterId, new Deed.QuestFinished(quest.id()));
        }
        return true;
    }

    /**
     * Expérience donnée par une étape de quête ou par un PNJ au détour d'un dialogue de quête. Rien si le joueur a
     * verrouillé la sienne.
     */
    public void giveExperience(CharacterId characterId, long amount) {
        if (amount > 0 && !progressions.isExperienceLocked(characterId)) {
            notify(characterId, new CharacterNotification.ExperienceGained(amount));
            progressions.gainExperience(characterId, amount);
        }
    }

    private void reward(CharacterId characterId, QuestReward promised) {
        QuestReward reward = promised.at(presence.find(characterId)
                .map(player -> player.character().level().value()).orElse(1));
        giveExperience(characterId, reward.experience());
        if (reward.kamas() > 0) {
            gifts.giveKamas(characterId, reward.kamas());
        }
        reward.items().forEach(item -> gifts.giveItem(characterId, item.templateId(), item.quantity(), false));
        learnSpells(characterId, reward.spells());
    }

    /** Apprend au joueur ceux de ces sorts qu'il ne connaît pas encore. */
    public void learnSpells(CharacterId characterId, List<Integer> spellIds) {
        Spellbook spellbook = spellbooks.load(characterId);
        List<Integer> learned = new ArrayList<>();
        for (int spellId : spellIds) {
            if (spellbook.find(spellId).isEmpty()) {
                spellbook = spellbook.teach(spellId, 1);
                learned.add(spellId);
            }
        }
        if (!learned.isEmpty()) {
            spellbooks.save(characterId, spellbook);
            notify(characterId, new CharacterNotification.SpellsChanged(
                    spellbooks.shown(characterId, spellbook)));
            learned.forEach(spellId -> notify(characterId, new CharacterNotification.SpellLearned(spellId)));
        }
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }
}
