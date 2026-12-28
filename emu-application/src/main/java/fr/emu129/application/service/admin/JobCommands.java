package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.job.Job;

/**
 * Commandes de la console sur les métiers d'un personnage (toi par défaut, sinon par son nom, en jeu ou non) :
 * apprendre un métier à un niveau, monter tous ses métiers, donner de l'expérience, oublier un métier ou tous,
 * voir ses métiers. Les règles de la 1.29 s'appliquent (trois
 * métiers, niveau 30 pour en apprendre un autre, niveau 65 pour une spécialisation).
 */
public final class JobCommands implements ConsoleCommands {

    static final String JOB_USAGE = "Usage : JOB <métier> [niveau|MAX] [personnage]";
    static final String JOBUP_USAGE = "Usage : JOBUP [niveau|MAX] [personnage]";
    static final String JOBXP_USAGE = "Usage : JOBXP <métier> <expérience> [personnage]";
    static final String UNJOB_USAGE = "Usage : UNJOB <métier|TOUS> [personnage]";

    private final Jobs jobs;
    private final Progressions progressions;

    public JobCommands(Jobs jobs, Progressions progressions) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("JOB", "JOB [métier [niveau|MAX] [personnage]]",
                        "liste des métiers, ou apprendre un métier (par son numéro ou son nom) à un niveau (1 par défaut), "
                        + "ou changer son niveau", this::job, "METIER"),
                ConsoleCommand.of("JOBUP", "JOBUP [niveau|MAX] [personnage]",
                        "passer tous les métiers d'un personnage à un niveau (100 par défaut)", this::levelUpAll,
                        "METIERSMAX"),
                ConsoleCommand.of("JOBXP", "JOBXP <métier> <expérience> [personnage]",
                        "donner de l'expérience dans un métier exercé (sans le taux du serveur)", this::experience,
                        "XPMETIER"),
                ConsoleCommand.of("UNJOB", "UNJOB <métier|TOUS> [personnage]", "oublier un métier, ou tous",
                        this::forget, "OUBLIER"),
                ConsoleCommand.of("JOBS", "JOBS [personnage]", "les métiers d'un personnage, niveau et expérience",
                        this::known, "METIERS"));
    }

    /**
     * JOB : la liste des métiers ; JOB &lt;métier&gt; [niveau|MAX] [personnage] : l'apprendre, ou changer son
     * niveau. Sans niveau, un métier déjà exercé garde le sien.
     */
    ConsoleReply job(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return catalog();
        }
        if (arguments.size() > 3) {
            return error(JOB_USAGE);
        }
        Optional<Job> job = find(arguments.getFirst());
        if (job.isEmpty()) {
            return error("Aucun métier « " + arguments.getFirst() + " ». Tape JOB pour la liste.");
        }
        List<String> rest = arguments.subList(1, arguments.size());
        Optional<Integer> level = rest.isEmpty() ? Optional.empty() : level(rest.getFirst());
        if (level.isPresent()) {
            rest = rest.subList(1, rest.size());
            if (outOfRange(level.get())) {
                return levelRangeError();
            }
        }
        if (rest.size() > 1) {
            return error(JOB_USAGE);
        }
        Optional<PlayerCharacter> target = target(admin, rest);
        if (target.isEmpty()) {
            return notFound(rest.getFirst());
        }
        String name = target.get().name().value();
        Optional<CharacterJob> known = jobs.of(target.get().id()).find(job.get().id());
        if (level.isEmpty() && known.isPresent()) {
            return error(name + " exerce déjà " + job.get().name() + " au niveau " + known.get().level()
                    + ". Tape JOB <métier> <niveau> pour le changer.");
        }
        Jobs.Learning learning = jobs.setLevel(target.get().id(), job.get().id(), level.orElse(1));
        return switch (learning) {
            case Jobs.Learning.Learned learned -> success(name + " exerce " + job.get().name() + " au niveau "
                    + jobs.of(target.get().id()).find(job.get().id()).map(CharacterJob::level).orElse(1) + ".");
            case Jobs.Learning.Refused refused -> error(name + " ne peut pas apprendre " + job.get().name() + " : "
                    + explain(refused.refusal()));
            case Jobs.Learning.UnknownJob unknown -> error("Aucun métier numéro " + unknown.jobId() + ".");
        };
    }

    /** JOBUP [niveau|MAX] [personnage] : tous ses métiers à ce niveau (100 par défaut). */
    ConsoleReply levelUpAll(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 2) {
            return error(JOBUP_USAGE);
        }
        List<String> rest = arguments;
        Optional<Integer> level = rest.isEmpty() ? Optional.empty() : level(rest.getFirst());
        if (level.isPresent()) {
            rest = rest.subList(1, rest.size());
            if (outOfRange(level.get())) {
                return levelRangeError();
            }
        }
        if (rest.size() > 1) {
            return error(JOBUP_USAGE);
        }
        Optional<PlayerCharacter> target = target(admin, rest);
        if (target.isEmpty()) {
            return notFound(rest.getFirst());
        }
        String name = target.get().name().value();
        List<CharacterJob> known = jobs.of(target.get().id()).all();
        if (known.isEmpty()) {
            return error(name + " n'exerce aucun métier. Tape JOB <métier> MAX pour lui en apprendre un.");
        }
        int wanted = level.orElse(CharacterJob.MAX_LEVEL);
        known.forEach(job -> jobs.setLevel(target.get().id(), job.jobId(), wanted));
        return success(name + " passe " + (known.size() == 1 ? "son métier" : "ses " + known.size() + " métiers")
                + " au niveau " + wanted + ".");
    }

    /** JOBXP &lt;métier&gt; &lt;expérience&gt; [personnage] : de l'expérience dans un métier exercé, sans le taux. */
    ConsoleReply experience(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() < 2 || arguments.size() > 3) {
            return error(JOBXP_USAGE);
        }
        Optional<Job> job = find(arguments.getFirst());
        if (job.isEmpty()) {
            return error("Aucun métier « " + arguments.getFirst() + " ». Tape JOB pour la liste.");
        }
        Optional<Integer> experience = number(arguments.get(1)).filter(amount -> amount > 0);
        if (experience.isEmpty()) {
            return error(JOBXP_USAGE + " (expérience positive)");
        }
        Optional<PlayerCharacter> target = target(admin, arguments.subList(2, arguments.size()));
        if (target.isEmpty()) {
            return notFound(arguments.get(2));
        }
        String name = target.get().name().value();
        Optional<CharacterJob> before = jobs.of(target.get().id()).find(job.get().id());
        if (before.isEmpty()) {
            return error(name + " n'exerce pas le métier " + job.get().name() + ".");
        }
        if (before.get().level() >= CharacterJob.MAX_LEVEL) {
            return error(name + " est déjà au niveau " + CharacterJob.MAX_LEVEL + " en " + job.get().name() + ".");
        }
        CharacterJob after = jobs.giveExperience(target.get().id(), job.get().id(), experience.get())
                .orElseThrow();
        return success(name + " gagne " + (after.experience() - before.get().experience()) + " XP en "
                + job.get().name() + " : niveau " + after.level() + " (" + after.experience() + " XP).");
    }

    /** UNJOB &lt;métier|TOUS&gt; [personnage] : oublier un métier, ou tous. */
    ConsoleReply forget(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty() || arguments.size() > 2) {
            return error(UNJOB_USAGE);
        }
        if (isAll(arguments.getFirst())) {
            return forgetAll(admin, arguments.subList(1, arguments.size()));
        }
        Optional<Job> job = find(arguments.getFirst());
        if (job.isEmpty()) {
            return error("Aucun métier « " + arguments.getFirst() + " ». Tape JOB pour la liste.");
        }
        Optional<PlayerCharacter> target = target(admin, arguments.subList(1, arguments.size()));
        if (target.isEmpty()) {
            return notFound(arguments.get(1));
        }
        String name = target.get().name().value();
        return jobs.forget(target.get().id(), job.get().id())
                ? success(name + " oublie le métier " + job.get().name() + ".")
                : error(name + " n'exerce pas le métier " + job.get().name() + ".");
    }

    /** JOBS [personnage] : les métiers d'un personnage, avec leur niveau et leur expérience. */
    ConsoleReply known(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 1) {
            return error("Usage : JOBS [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments);
        if (target.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        String name = target.get().name().value();
        CharacterJobs known = jobs.of(target.get().id());
        if (known.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.info(name + " n'exerce aucun métier."));
        }
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success("Métiers de " + name + " :"));
        known.all().forEach(job -> lines.add(ConsoleLine.info(jobs.catalog().job(job.jobId()).map(Job::name)
                .orElse("métier " + job.jobId()) + " : niveau " + job.level() + " (" + job.experience() + " XP)")));
        return new ConsoleReply(lines, Optional.empty());
    }

    private ConsoleReply forgetAll(OnlinePlayer admin, List<String> nameArgument) {
        Optional<PlayerCharacter> target = target(admin, nameArgument);
        if (target.isEmpty()) {
            return notFound(nameArgument.getFirst());
        }
        String name = target.get().name().value();
        int forgotten = jobs.forgetAll(target.get().id());
        return forgotten == 0 ? error(name + " n'exerce aucun métier.")
                : success(name + " oublie " + (forgotten == 1 ? "son métier." : "ses " + forgotten + " métiers."));
    }

    private ConsoleReply catalog() {
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success("Métiers (JOB <numéro|nom> [niveau] [personnage]) :"));
        jobs.catalog().jobs().forEach(job -> lines.add(ConsoleLine.info(job.id() + " : " + job.name()
                + job.baseJobId().stream().mapToObj(base -> " (spécialisation de "
                        + jobs.catalog().job(base).map(Job::name).orElse("?") + ")").findFirst().orElse(""))));
        return new ConsoleReply(lines, Optional.empty());
    }

    /** Un métier par son numéro, ou par son nom (sans accents ni majuscules, « _ » pour les espaces). */
    private Optional<Job> find(String argument) {
        Optional<Integer> id = number(argument);
        if (id.isPresent()) {
            return jobs.catalog().job(id.get());
        }
        String wanted = simplify(argument.replace('_', ' '));
        List<Job> all = jobs.catalog().jobs();
        return all.stream().filter(job -> simplify(job.name()).equals(wanted)).findFirst()
                .or(() -> all.stream().filter(job -> simplify(job.name()).startsWith(wanted)).findFirst());
    }

    /** Un niveau de métier : un nombre, ou MAX pour le niveau 100. */
    private static Optional<Integer> level(String argument) {
        return argument.equalsIgnoreCase("MAX") ? Optional.of(CharacterJob.MAX_LEVEL) : number(argument);
    }

    private static boolean outOfRange(int level) {
        return level < 1 || level > CharacterJob.MAX_LEVEL;
    }

    private static ConsoleReply levelRangeError() {
        return error("Le niveau d'un métier va de 1 à " + CharacterJob.MAX_LEVEL + ".");
    }

    private static boolean isAll(String argument) {
        return argument.equalsIgnoreCase("TOUS") || argument.equalsIgnoreCase("ALL");
    }

    private static String simplify(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static String explain(CharacterJobs.Refusal refusal) {
        return switch (refusal) {
            case ALREADY_KNOWN -> "il l'exerce déjà.";
            case OTHER_JOBS_TOO_LOW -> "tous ses métiers doivent être au niveau "
                    + CharacterJobs.LEVEL_FOR_ANOTHER_JOB + " (JOB <métier> 30 pour les monter).";
            case BASE_JOB_TOO_LOW -> "son métier de base doit être au niveau "
                    + CharacterJobs.LEVEL_FOR_SPECIALIZATION + ".";
        };
    }

    /** Toi sans argument, sinon le personnage nommé (en jeu ou non). */
    private Optional<PlayerCharacter> target(OnlinePlayer admin, List<String> nameArgument) {
        return nameArgument.isEmpty() ? Optional.of(admin.character())
                : progressions.findByName(nameArgument.getFirst());
    }

    private static ConsoleReply notFound(String name) {
        return error("Aucun personnage nommé " + name + ".");
    }
}
