package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.achievement.AchievementOverview;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.achievement.Achievements;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.character.PlayerCharacter;

/**
 * Commandes de la console sur les succès d'un personnage (toi par défaut, sinon par son nom, en jeu ou non) : voir où il
 * en est, chercher un succès, le donner ou le retirer.
 */
public final class AchievementCommands implements ConsoleCommands {

    static final String USAGE = "Usage : ACHIEVEMENT <numéro> [personnage], ou ACHIEVEMENT <mots du nom>";
    static final String REMOVE_USAGE = "Usage : UNACHIEVEMENT <numéro> [personnage]";
    private static final int MAX_LISTED = 40;

    private final Achievements achievements;
    private final Progressions progressions;

    public AchievementCommands(Achievements achievements, Progressions progressions) {
        this.achievements = Objects.requireNonNull(achievements, "achievements");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("ACHIEVEMENTS", "ACHIEVEMENTS [personnage]",
                        "les succès d'un personnage : nombre, points, récompenses à réclamer", this::known),
                ConsoleCommand.of("ACHIEVEMENT", "ACHIEVEMENT <numéro|nom> [personnage]",
                        "donner un succès par son numéro, ou chercher un succès par son nom", this::grant, "SUCCES"),
                ConsoleCommand.of("UNACHIEVEMENT", "UNACHIEVEMENT <numéro> [personnage]",
                        "retirer un succès à un personnage, qui peut le refaire", this::forget));
    }

    /** ACHIEVEMENTS [personnage] : ses points, et les succès dont la récompense attend. */
    ConsoleReply known(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 1) {
            return error("Usage : ACHIEVEMENTS [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments);
        if (target.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        AchievementOverview overview = achievements.overview(target.get().id());
        List<Integer> waiting = overview.earned().stream().filter(AchievementOverview.Earned::rewardAvailable)
                .map(AchievementOverview.Earned::achievementId).toList();
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success(target.get().name().value() + " : " + overview.earned().size() + " succès, "
                + overview.score() + " points, " + waiting.size() + " à réclamer."));
        waiting.stream().limit(MAX_LISTED)
                .forEach(id -> lines.add(ConsoleLine.info("  " + achievements.nameOf(id))));
        if (waiting.size() > MAX_LISTED) {
            lines.add(ConsoleLine.info("  … et " + (waiting.size() - MAX_LISTED) + " de plus."));
        }
        return new ConsoleReply(lines, Optional.empty());
    }

    /** ACHIEVEMENT &lt;numéro&gt; [personnage] : le donner ; ACHIEVEMENT &lt;mots&gt; : le chercher par son nom. */
    ConsoleReply grant(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return error(USAGE);
        }
        Optional<Integer> id = number(arguments.getFirst());
        if (id.isEmpty()) {
            return search(String.join(" ", arguments));
        }
        return withAchievement(admin, arguments, id.get(), USAGE, (target, achievement) ->
                achievements.grant(target.id(), achievement)
                        ? success(target.name().value() + " obtient le succès " + achievements.nameOf(id.get()) + ".")
                        : error(target.name().value() + " a déjà le succès " + achievements.nameOf(id.get()) + "."));
    }

    private ConsoleReply search(String text) {
        Map<Integer, String> found = achievements.search(text);
        if (found.isEmpty()) {
            return error("Aucun succès dont le nom contient « " + text + " ».");
        }
        List<ConsoleLine> lines = new ArrayList<>();
        found.entrySet().stream().limit(MAX_LISTED)
                .forEach(entry -> lines.add(ConsoleLine.info(entry.getKey() + " : " + entry.getValue())));
        if (found.size() > MAX_LISTED) {
            lines.add(ConsoleLine.info("… et " + (found.size() - MAX_LISTED) + " de plus : précise le nom."));
        }
        return new ConsoleReply(lines, Optional.empty());
    }

    /** UNACHIEVEMENT &lt;numéro&gt; [personnage] : le retirer. */
    ConsoleReply forget(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> id = arguments.isEmpty() ? Optional.empty() : number(arguments.getFirst());
        if (id.isEmpty()) {
            return error(REMOVE_USAGE);
        }
        return withAchievement(admin, arguments, id.get(), REMOVE_USAGE, (target, achievement) ->
                achievements.forget(target.id(), achievement)
                        ? success(target.name().value() + " n'a plus le succès " + achievements.nameOf(id.get())
                        + ". Il revient tout seul s'il dépend de son niveau, de ses métiers ou de ses quêtes finies.")
                        : error(target.name().value() + " n'a pas le succès " + achievements.nameOf(id.get()) + "."));
    }

    private interface Change {
        ConsoleReply apply(PlayerCharacter target, Achievement achievement);
    }

    private ConsoleReply withAchievement(OnlinePlayer admin, List<String> arguments, int id, String usage,
                                         Change change) {
        if (arguments.size() > 2) {
            return error(usage);
        }
        Optional<Achievement> achievement = achievements.find(id);
        if (achievement.isEmpty()) {
            return error("Aucun succès numéro " + id + ".");
        }
        List<String> rest = arguments.subList(1, arguments.size());
        return target(admin, rest).map(target -> change.apply(target, achievement.get()))
                .orElseGet(() -> notFound(rest.getFirst()));
    }

    private Optional<PlayerCharacter> target(OnlinePlayer admin, List<String> nameArgument) {
        return nameArgument.isEmpty() ? Optional.of(admin.character())
                : progressions.findByName(nameArgument.getFirst());
    }

    private static ConsoleReply notFound(String name) {
        return error("Aucun personnage nommé " + name + ".");
    }
}
