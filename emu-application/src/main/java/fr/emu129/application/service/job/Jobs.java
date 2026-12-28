package fr.emu129.application.service.job;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiConsumer;

import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.achievement.DeedAnnouncer;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.job.Job;
import fr.emu129.domain.job.JobExperienceTable;
import fr.emu129.domain.job.JobOptions;
import fr.emu129.domain.job.JobProgress;
import fr.emu129.domain.job.JobSkill;

/**
 * Les métiers des personnages : apprendre (chez un maître de métier ou par un maître du jeu), oublier, gagner de
 * l'expérience et monter de niveau. Le joueur en jeu voit aussitôt son livre des métiers et ses pods changer.
 */
public final class Jobs {

    private final JobCatalog catalog;
    private final CharacterJobRepository repository;
    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final double experienceRate;
    private final DeedAnnouncer deeds = new DeedAnnouncer();

    /**
     * @param experienceRate multiplicateur de l'expérience de métier gagnée (1 : celle de la 1.29)
     */
    public Jobs(JobCatalog catalog, CharacterJobRepository repository, PresenceRegistry presence,
                Inventories inventories, double experienceRate) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        if (experienceRate < 0) {
            throw new IllegalArgumentException("Negative job experience rate: " + experienceRate);
        }
        this.experienceRate = experienceRate;
        inventories.onWeaponChanged(this::showCurrentJob);
    }

    /** Prévient listener de ce que font les personnages, pour leurs succès. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
    }

    public JobCatalog catalog() {
        return catalog;
    }

    public CharacterJobs of(CharacterId characterId) {
        return new CharacterJobs(repository.load(characterId));
    }

    /** Le livre des métiers du personnage : niveau, expérience et compétences connues de chacun. */
    public List<JobProgress> bookOf(CharacterId characterId) {
        JobExperienceTable table = catalog.experience();
        return of(characterId).all().stream()
                .map(job -> new JobProgress(job, table.floorOf(job.level()), table.ceilingOf(job.level()),
                        catalog.skillsOf(job.jobId()).stream().filter(skill -> skill.knownAt(job.level())).toList()))
                .toList();
    }

    /**
     * Le métier qu'il exerce en ce moment : celui dont il porte l'outil, s'il l'a appris. Une arme qui sert
     * d'outil à plusieurs métiers fait exercer le premier appris.
     */
    public OptionalInt currentJob(CharacterId characterId) {
        return inventories.of(characterId).equippedIn(EquipmentSlot.WEAPON)
                .flatMap(weapon -> of(characterId).all().stream()
                        .filter(job -> catalog.isTool(job.jobId(), weapon.template().id()))
                        .findFirst())
                .map(job -> OptionalInt.of(job.jobId()))
                .orElse(OptionalInt.empty());
    }

    /** Dit au joueur en jeu quel métier il exerce, pour que le client propose ses compétences. */
    public void showCurrentJob(CharacterId characterId) {
        notify(characterId, new JobNotification.CurrentJobChanged(currentJob(characterId)));
    }

    /** Issue d'un apprentissage. */
    public sealed interface Learning {
        record Learned(Job job) implements Learning {
        }

        record Refused(Job job, CharacterJobs.Refusal refusal) implements Learning {
        }

        record UnknownJob(int jobId) implements Learning {
        }
    }

    /** Apprend un métier au niveau 1, selon les règles de la 1.29 ; le joueur en jeu est prévenu du refus. */
    public Learning learn(CharacterId characterId, int jobId) {
        Optional<Job> job = catalog.job(jobId);
        if (job.isEmpty()) {
            return new Learning.UnknownJob(jobId);
        }
        Optional<CharacterJobs.Refusal> refusal = of(characterId).refusalToLearn(job.get(), catalog::job);
        if (refusal.isPresent()) {
            notify(characterId, new JobNotification.JobLearningRefused(refusal.get(), jobId));
            return new Learning.Refused(job.get(), refusal.get());
        }
        repository.save(characterId, CharacterJob.learned(jobId));
        notify(characterId, new JobNotification.JobLearned(jobId));
        showBook(characterId);
        showCurrentJob(characterId);
        announceLevels(characterId);
        return new Learning.Learned(job.get());
    }

    /**
     * Met un métier à ce niveau, en l'apprenant d'abord s'il ne l'exerce pas (maîtres du jeu).
     *
     * @return l'apprentissage, refusé si le personnage ne peut pas apprendre ce métier
     */
    public Learning setLevel(CharacterId characterId, int jobId, int level) {
        Learning learning = of(characterId).find(jobId).isPresent()
                ? new Learning.Learned(catalog.job(jobId).orElseThrow())
                : learn(characterId, jobId);
        if (learning instanceof Learning.Learned) {
            CharacterJob current = of(characterId).find(jobId).orElseThrow();
            int clamped = Math.clamp(level, 1, catalog.experience().maxLevel());
            repository.save(characterId, current.atLevel(clamped, catalog.experience()));
            if (clamped > current.level()) {
                notify(characterId, new JobNotification.JobLevelReached(jobId, clamped));
            }
            showBook(characterId);
            announceLevels(characterId);
        }
        return learning;
    }

    /** Change les conditions d'artisan du métier à cette place dans le livre ; rien si la place est vide. */
    public void changeOptions(CharacterId characterId, int index, JobOptions options) {
        List<CharacterJob> known = of(characterId).all();
        if (index < 0 || index >= known.size()) {
            return;
        }
        repository.save(characterId, known.get(index).offering(options));
        showBook(characterId);
    }

    /** @return faux s'il n'exerçait pas ce métier */
    public boolean forget(CharacterId characterId, int jobId) {
        boolean forgotten = repository.forget(characterId, jobId);
        if (forgotten) {
            notify(characterId, new JobNotification.JobForgotten(jobId));
            inventories.showPods(characterId);
            showCurrentJob(characterId);
        }
        return forgotten;
    }

    /**
     * Oublie tous ses métiers (maîtres du jeu).
     *
     * @return le nombre de métiers oubliés
     */
    public int forgetAll(CharacterId characterId) {
        return (int) of(characterId).all().stream().filter(job -> forget(characterId, job.jobId())).count();
    }

    /**
     * Ajoute de l'expérience à un métier exercé, multipliée par le taux du serveur ; le joueur voit son
     * expérience, et son nouveau niveau s'il en passe un.
     *
     * @return le métier après le gain ; vide s'il ne l'exerce pas
     */
    public Optional<CharacterJob> gainExperience(CharacterId characterId, int jobId, long experience) {
        return addExperience(characterId, jobId, Math.round(experience * experienceRate));
    }

    /** Il a fini une récolte : il gagne l'expérience de la compétence. */
    public void harvested(CharacterId characterId, JobSkill skill) {
        gainExperience(characterId, skill.jobId(), skill.experience());
        deeds.announce(characterId, new Deed.ResourceHarvested());
    }

    /**
     * Donne de l'expérience à un métier exercé, telle quelle, sans le taux du serveur (maîtres du jeu).
     *
     * @return le métier après le gain ; vide s'il ne l'exerce pas
     */
    public Optional<CharacterJob> giveExperience(CharacterId characterId, int jobId, long experience) {
        return addExperience(characterId, jobId, experience);
    }

    private Optional<CharacterJob> addExperience(CharacterId characterId, int jobId, long experience) {
        Optional<CharacterJob> current = of(characterId).find(jobId);
        if (current.isEmpty()) {
            return Optional.empty();
        }
        CharacterJob after = current.get().gain(experience, catalog.experience());
        if (after.equals(current.get())) {
            return current;
        }
        repository.save(characterId, after);
        if (after.level() > current.get().level()) {
            notify(characterId, new JobNotification.JobLevelReached(jobId, after.level()));
            showBook(characterId);
            announceLevels(characterId);
        } else {
            notify(characterId, new JobNotification.JobExperienceChanged(bookOf(characterId)));
        }
        return Optional.of(after);
    }

    private void announceLevels(CharacterId characterId) {
        deeds.announce(characterId, new Deed.JobsPractised(
                of(characterId).all().stream().map(CharacterJob::level).toList()));
    }

    /** Envoie au joueur en jeu tout son livre des métiers, puis ses pods. */
    public void showBook(CharacterId characterId) {
        notify(characterId, new JobNotification.JobsShown(bookOf(characterId)));
        inventories.showPods(characterId);
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }
}
