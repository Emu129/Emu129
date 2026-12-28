package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.quest.QuestJournalEntry;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.quest.QuestProgress;

/**
 * Commandes de la console sur les quêtes d'un personnage (toi par défaut, sinon par son nom, en jeu ou non) :
 * voir ses quêtes, en commencer une, finir une étape, en effacer une pour la refaire (recette).
 */
public final class QuestCommands implements ConsoleCommands {

    static final String QUEST_USAGE = "Usage : QUEST <quête> [personnage]";
    static final String NEXT_USAGE = "Usage : QUESTNEXT <quête> [personnage]";
    static final String UNQUEST_USAGE = "Usage : UNQUEST <quête> [personnage]";

    private final Quests quests;
    private final Progressions progressions;

    public QuestCommands(Quests quests, Progressions progressions) {
        this.quests = Objects.requireNonNull(quests, "quests");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("QUESTS", "QUESTS [personnage]",
                        "les quêtes d'un personnage : étape en cours et objectifs remplis, ou terminée", this::known,
                        "QUETES"),
                ConsoleCommand.of("QUEST", "QUEST <quête> [personnage]", "commencer une quête par son numéro",
                        this::start, "QUETE"),
                ConsoleCommand.of("QUESTNEXT", "QUESTNEXT <quête> [personnage]",
                        "finir l'étape en cours d'une quête et recevoir sa récompense", this::finishStep),
                ConsoleCommand.of("UNQUEST", "UNQUEST <quête> [personnage]",
                        "effacer une quête d'un personnage, qui pourra la refaire depuis le début", this::forget));
    }

    /** QUESTS [personnage] : ses quêtes, l'étape en cours et les objectifs remplis. */
    ConsoleReply known(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 1) {
            return error("Usage : QUESTS [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments);
        if (target.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        String name = target.get().name().value();
        List<QuestJournalEntry> journal = quests.journal(target.get().id());
        if (journal.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.info(name + " n'a aucune quête."));
        }
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success("Quêtes de " + name + " :"));
        for (QuestJournalEntry entry : journal) {
            QuestProgress progress = quests.find(target.get().id(), entry.questId()).orElseThrow();
            lines.add(ConsoleLine.info(progress.finished()
                    ? "  quête " + entry.questId() + " : terminée"
                    : "  quête " + entry.questId() + " : étape " + progress.stepId() + ", objectifs remplis "
                    + (progress.completedObjectives().isEmpty() ? "aucun" : progress.completedObjectives().stream()
                    .sorted().map(String::valueOf).reduce((left, right) -> left + ", " + right).orElse(""))));
        }
        return new ConsoleReply(lines, Optional.empty());
    }

    /** QUEST &lt;quête&gt; [personnage] : la commencer, s'il ne l'a jamais commencée. */
    ConsoleReply start(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty() || arguments.size() > 2) {
            return error(QUEST_USAGE);
        }
        Optional<Integer> questId = number(arguments.getFirst());
        if (questId.isEmpty()) {
            return error(QUEST_USAGE);
        }
        List<String> rest = arguments.subList(1, arguments.size());
        Optional<PlayerCharacter> target = target(admin, rest);
        if (target.isEmpty()) {
            return notFound(rest.getFirst());
        }
        String name = target.get().name().value();
        if (quests.find(target.get().id(), questId.get()).isPresent()) {
            return error(name + " a déjà commencé la quête " + questId.get() + ". Tape UNQUEST " + questId.get()
                    + " pour l'effacer.");
        }
        return quests.start(target.get().id(), questId.get())
                ? success(name + " commence la quête " + questId.get() + ".")
                : error("Aucune quête numéro " + questId.get() + ".");
    }

    /** QUESTNEXT &lt;quête&gt; [personnage] : finir l'étape en cours et recevoir sa récompense. */
    ConsoleReply finishStep(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> questId = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst());
        if (questId.isEmpty()) {
            return error(NEXT_USAGE);
        }
        List<String> rest = arguments.subList(1, arguments.size());
        Optional<PlayerCharacter> target = target(admin, rest);
        if (target.isEmpty()) {
            return notFound(rest.getFirst());
        }
        String name = target.get().name().value();
        if (!quests.finishStep(target.get().id(), questId.get())) {
            return error(name + " n'a pas la quête " + questId.get() + " en cours.");
        }
        QuestProgress progress = quests.find(target.get().id(), questId.get()).orElseThrow();
        return success(progress.finished() ? name + " a terminé la quête " + questId.get() + "."
                : name + " passe à l'étape " + progress.stepId() + " de la quête " + questId.get() + ".");
    }

    /** UNQUEST &lt;quête&gt; [personnage] : l'effacer, pour la refaire depuis le début. */
    ConsoleReply forget(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty() || arguments.size() > 2) {
            return error(UNQUEST_USAGE);
        }
        Optional<Integer> questId = number(arguments.getFirst());
        if (questId.isEmpty()) {
            return error(UNQUEST_USAGE);
        }
        List<String> rest = arguments.subList(1, arguments.size());
        Optional<PlayerCharacter> target = target(admin, rest);
        if (target.isEmpty()) {
            return notFound(rest.getFirst());
        }
        String name = target.get().name().value();
        return quests.forget(target.get().id(), questId.get())
                ? success("La quête " + questId.get() + " est effacée : " + name + " peut la refaire.")
                : error(name + " n'a pas la quête " + questId.get() + ".");
    }

    private Optional<PlayerCharacter> target(OnlinePlayer admin, List<String> nameArgument) {
        return nameArgument.isEmpty() ? Optional.of(admin.character())
                : progressions.findByName(nameArgument.getFirst());
    }

    private static ConsoleReply notFound(String name) {
        return error("Aucun personnage nommé " + name + ".");
    }
}
