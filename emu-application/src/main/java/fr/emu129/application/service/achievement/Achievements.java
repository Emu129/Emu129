package fr.emu129.application.service.achievement;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.achievement.AchievementOverview;
import fr.emu129.application.port.in.achievement.AchievementsUseCase;
import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.AchievementRepository;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.QuestNotification;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.achievement.AchievementJournal;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.achievement.Goal;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.quest.QuestProgress;

/**
 * Les succès : ce que fait un personnage remplit leurs objectifs. Un succès obtenu rapporte des points, et parfois une
 * récompense (expérience, objets, titre) que le joueur vient chercher dans la fenêtre des succès.
 */
public final class Achievements implements AchievementsUseCase {

    private final AchievementCatalog catalog;
    private final AchievementRepository repository;
    private final PresenceRegistry presence;
    private final Progressions progressions;
    private final Titles titles;
    private final Gifts gifts;
    private final Jobs jobs;
    private final CharacterQuestRepository quests;
    private final MapRepository maps;
    private final Clock clock;

    public Achievements(AchievementCatalog catalog, AchievementRepository repository, PresenceRegistry presence,
                        Progressions progressions, Titles titles, Gifts gifts, Jobs jobs,
                        CharacterQuestRepository quests, MapRepository maps, Clock clock) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.titles = Objects.requireNonNull(titles, "titles");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.quests = Objects.requireNonNull(quests, "quests");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Fait avancer ses succès ; le joueur en jeu voit ses objectifs avancer et ses succès obtenus. */
    public synchronized void witness(CharacterId characterId, Deed deed) {
        List<Achievement> all = catalog.all();
        AchievementJournal journal = repository.load(characterId);
        tell(characterId, all, journal, record(characterId, all, journal, deed));
    }

    private void tell(CharacterId characterId, List<Achievement> all, AchievementJournal journal,
                      AchievementJournal.Changes changes) {
        if (changes.isEmpty()) {
            return;
        }
        changes.advanced().forEach(advanced -> notify(characterId, new QuestNotification.AchievementAdvanced(
                advanced.achievementId(), advanced.objectiveId(), advanced.progress())));
        int score = journal.score(all);
        changes.completed().forEach(achievement -> journal.find(achievement.id()).ifPresent(earned ->
                notify(characterId, new QuestNotification.AchievementCompleted(achievement.id(), earned.at(),
                        !earned.claimed(), score))));
    }

    /** Il a chargé cette carte. */
    public void mapDiscovered(CharacterId characterId, int mapId) {
        maps.findById(mapId).ifPresent(map ->
                witness(characterId, new Deed.MapDiscovered(mapId, map.coordinates().subAreaId())));
    }

    /**
     * Les challenges à réussir contre ce gardien pour des succès qu'un de ces joueurs n'a pas encore.
     *
     * @return succès par numéro de challenge
     */
    public Map<Integer, Integer> trialsAgainst(int monsterId, Set<CharacterId> players) {
        Map<Integer, Integer> trials = new TreeMap<>();
        for (Achievement achievement : catalog.all()) {
            for (Achievement.Objective objective : achievement.objectives()) {
                if (objective.goal() instanceof Goal.BossInTrial trial && trial.monsters().contains(monsterId)) {
                    trials.putIfAbsent(trial.trial(), achievement.id());
                }
            }
        }
        if (trials.isEmpty()) {
            return trials;
        }
        List<AchievementJournal> journals = players.stream().map(repository::load).toList();
        trials.values().removeIf(id -> journals.stream().allMatch(journal -> journal.find(id).isPresent()));
        return trials;
    }

    @Override
    public synchronized AchievementOverview overview(CharacterId characterId) {
        List<Achievement> all = catalog.all();
        AchievementJournal journal = repository.load(characterId);
        catchUp(characterId, all, journal);
        Map<Integer, Map<Integer, Integer>> started = new HashMap<>();
        for (Achievement achievement : all) {
            if (journal.find(achievement.id()).isEmpty()) {
                Map<Integer, Integer> progress = achievement.objectives().stream()
                        .filter(objective -> journal.progressOf(objective.id()) > 0)
                        .collect(Collectors.toMap(Achievement.Objective::id,
                                objective -> journal.progressOf(objective.id())));
                if (!progress.isEmpty()) {
                    started.put(achievement.id(), progress);
                }
            }
        }
        return new AchievementOverview(journal.score(all), all.stream()
                .flatMap(achievement -> journal.find(achievement.id()).stream().map(earned ->
                        new AchievementOverview.Earned(achievement.id(), earned.at(), !earned.claimed())))
                .toList(), started);
    }

    /** Ses points de succès déjà gagnés. */
    public int scoreOf(CharacterId characterId) {
        return repository.load(characterId).score(catalog.all());
    }

    /** Ce qu'il est déjà compte, et un succès ajouté depuis à la liste peut dépendre de succès déjà obtenus. */
    private void catchUp(CharacterId characterId, List<Achievement> all, AchievementJournal journal) {
        progressions.find(characterId).ifPresent(character ->
                record(characterId, all, journal, new Deed.LevelReached(character.level().value())));
        record(characterId, all, journal, new Deed.JobsPractised(
                jobs.of(characterId).all().stream().map(CharacterJob::level).toList()));
        quests.load(characterId).stream().filter(QuestProgress::finished).forEach(quest ->
                record(characterId, all, journal, new Deed.QuestFinished(quest.questId())));
        journal.earned().keySet().forEach(earned ->
                record(characterId, all, journal, new Deed.AchievementEarned(earned)));
        record(characterId, all, journal, new Deed.PointsReached(journal.score(all)));
    }

    private AchievementJournal.Changes record(CharacterId characterId, List<Achievement> all,
                                              AchievementJournal journal, Deed deed) {
        Instant now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        return save(characterId, journal, journal.witness(all, deed, now));
    }

    private AchievementJournal.Changes save(CharacterId characterId, AchievementJournal journal,
                                            AchievementJournal.Changes changes) {
        if (!changes.isEmpty()) {
            repository.saveProgress(characterId, changes.advanced());
            changes.completed().forEach(achievement -> journal.find(achievement.id()).ifPresent(earned ->
                    repository.saveEarned(characterId, achievement.id(), earned)));
        }
        return changes;
    }

    // ------------------------------------------------------------------ maîtres du jeu

    /** Le succès de ce numéro ; vide si le client ne le connaît pas. */
    public Optional<Achievement> find(int achievementId) {
        return catalog.all().stream().filter(achievement -> achievement.id() == achievementId).findFirst();
    }

    /** Les succès dont le nom contient ce texte, sans tenir compte des majuscules : leur nom par numéro. */
    public Map<Integer, String> search(String text) {
        String wanted = text.toLowerCase(Locale.ROOT);
        Map<Integer, String> names = catalog.names();
        Map<Integer, String> found = new TreeMap<>();
        catalog.all().forEach(achievement -> Optional.ofNullable(names.get(achievement.id()))
                .filter(name -> name.toLowerCase(Locale.ROOT).contains(wanted))
                .ifPresent(name -> found.put(achievement.id(), name)));
        return found;
    }

    /** « Niveau 60 (546) », ou seulement son numéro s'il n'a pas de nom. */
    public String nameOf(int achievementId) {
        return Optional.ofNullable(catalog.names().get(achievementId)).map(name -> name + " (" + achievementId + ")")
                .orElse(String.valueOf(achievementId));
    }

    /**
     * Donne un succès à ce personnage ; sa récompense reste à réclamer.
     *
     * @return faux s'il l'a déjà
     */
    public synchronized boolean grant(CharacterId characterId, Achievement achievement) {
        List<Achievement> all = catalog.all();
        AchievementJournal journal = repository.load(characterId);
        AchievementJournal.Changes changes = save(characterId, journal,
                journal.grant(all, achievement, clock.instant().truncatedTo(ChronoUnit.MILLIS)));
        tell(characterId, all, journal, changes);
        return !changes.isEmpty();
    }

    /**
     * Retire un succès à ce personnage, qui peut le refaire. Celui qui dépend de ce qu'il est déjà (niveau, métiers,
     * quêtes finies) revient à l'ouverture de la fenêtre des succès.
     *
     * @return faux s'il ne l'a pas
     */
    public synchronized boolean forget(CharacterId characterId, Achievement achievement) {
        boolean earned = repository.load(characterId).find(achievement.id()).isPresent();
        if (earned) {
            repository.forget(characterId, achievement.id(),
                    achievement.objectives().stream().map(Achievement.Objective::id).toList());
        }
        return earned;
    }

    @Override
    public synchronized ClaimResult claim(CharacterId characterId, OptionalInt achievementId) {
        if (presence.find(characterId).filter(OnlinePlayer::fighting).isPresent()) {
            return ClaimResult.FIGHTING;
        }
        AchievementJournal journal = repository.load(characterId);
        List<Achievement> waiting = catalog.all().stream()
                .filter(achievement -> achievementId.isEmpty() || achievementId.getAsInt() == achievement.id())
                .filter(achievement -> journal.find(achievement.id()).filter(earned -> !earned.claimed()).isPresent())
                .toList();
        boolean locked = progressions.isExperienceLocked(characterId);
        ClaimResult result = ClaimResult.NOTHING;
        for (Achievement achievement : waiting) {
            if (locked && achievement.experience() > 0) {
                result = ClaimResult.EXPERIENCE_LOCKED;
            } else if (journal.claim(achievement.id())) {
                repository.saveEarned(characterId, achievement.id(), journal.find(achievement.id()).orElseThrow());
                notify(characterId, new QuestNotification.AchievementRewarded(achievement.id()));
                reward(characterId, achievement);
                result = result == ClaimResult.NOTHING ? ClaimResult.CLAIMED : result;
            }
        }
        return result;
    }

    private void reward(CharacterId characterId, Achievement achievement) {
        achievement.title().ifPresent(titleId -> titles.earn(characterId, new Title(titleId)));
        achievement.items().forEach((templateId, quantity) ->
                gifts.giveItem(characterId, templateId, quantity, false));
        if (achievement.experience() > 0) {
            notify(characterId, new CharacterNotification.ExperienceGained(achievement.experience()));
            progressions.gainExperience(characterId, achievement.experience());
        }
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }
}
