package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase;
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase.GuildFile;
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase.Outcome;
import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.in.guild.GuildSheet;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildRights;

/**
 * Commandes de la console sur la guilde d'un personnage (toi par défaut, sinon par son nom, en jeu ou non). Dans un nom
 * de guilde, « _ » vaut une espace.
 * <ul>
 *   <li>GUILD LIST, GUILD INFO : toutes les guildes, ou la fiche d'une seule et ses membres ;</li>
 *   <li>GUILD CREATE : ouvrir la fenêtre de création, sans temple ni guildalogemme ;</li>
 *   <li>GUILD NEW &lt;nom&gt; : fonder la guilde sans passer par la fenêtre, avec un blason choisi d'office ;</li>
 *   <li>GUILD ADD &lt;personnage&gt;, GUILD JOIN &lt;guilde&gt;, GUILD KICK : entrer sans invitation, sortir ;</li>
 *   <li>GUILD RANK &lt;rang&gt;, GUILD RIGHTS &lt;ALL|NONE&gt; : rang (1 : meneur) et droits ;</li>
 *   <li>GUILD LEVEL &lt;niveau&gt;, GUILD RENAME &lt;nom&gt;, GUILD DISBAND ;</li>
 *   <li>GUILD FREE ou GUILD STRICT : la dispenser du nombre de membres nécessaire aux percepteurs, ou plus.</li>
 * </ul>
 */
public final class GuildCommands implements ConsoleCommands {

    static final String SYNTAX = "GUILD LIST | INFO | CREATE | NEW <nom> | ADD <personnage> | JOIN <guilde> | KICK "
            + "| RANK <0 à 35> | RIGHTS <ALL|NONE> | LEVEL <niveau> | RENAME <nom> | FREE | STRICT | DISBAND [personnage]";
    private static final String USAGE = "Usage : " + SYNTAX;

    private final GuildService guilds;
    private final AdministerGuildsUseCase administration;
    private final Progressions progressions;

    public GuildCommands(GuildService guilds, AdministerGuildsUseCase administration, Progressions progressions) {
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.administration = Objects.requireNonNull(administration, "administration");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("GUILD", SYNTAX,
                        "gérer les guildes : les voir, ouvrir la création sans guildalogemme (CREATE) ou fonder d'office (NEW), "
                        + "faire entrer ou sortir, rang (1 : meneur), droits, niveau (1 à 200), nom (« _ » pour une "
                        + "espace), dispense des membres nécessaires aux percepteurs (FREE), dissolution ; toi par "
                        + "défaut, sinon [personnage] à la fin", this::guild, "GUILDE"));
    }

    ConsoleReply guild(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return error(USAGE);
        }
        String action = arguments.getFirst().toUpperCase(Locale.ROOT);
        if (action.equals("LIST")) {
            return arguments.size() == 1 ? list() : error(USAGE);
        }
        boolean valued = switch (action) {
            case "NEW", "JOIN", "RANK", "RIGHTS", "LEVEL", "RENAME" -> true;
            default -> false;
        };
        int targetPosition = valued ? 2 : 1;
        if (arguments.size() > targetPosition + 1 || arguments.size() < targetPosition) {
            return error(USAGE);
        }
        Optional<PlayerCharacter> target = arguments.size() == targetPosition ? Optional.of(admin.character())
                : progressions.findByName(arguments.get(targetPosition));
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.get(targetPosition) + ".");
        }
        String value = valued ? arguments.get(1) : "";
        return switch (action) {
            case "INFO" -> administration.guildOf(target.get().id()).map(GuildCommands::describe)
                    .orElseGet(() -> withoutGuild(target.get()));
            case "CREATE" -> create(target.get());
            case "NEW" -> found(target.get(), spaced(value));
            case "ADD" -> arguments.size() == 1 ? error(USAGE) : add(admin.character(), target.get());
            case "JOIN" -> join(target.get(), administration.findByName(spaced(value)),
                    "Aucune guilde nommée " + spaced(value) + ".");
            case "KICK" -> kick(target.get());
            case "RANK" -> rank(target.get(), value);
            case "RIGHTS" -> rights(target.get(), value);
            case "LEVEL" -> level(target.get(), value);
            case "RENAME" -> rename(target.get(), spaced(value));
            case "FREE" -> waive(target.get(), true);
            case "STRICT" -> waive(target.get(), false);
            case "DISBAND" -> disband(target.get());
            default -> error(USAGE);
        };
    }

    private static String spaced(String name) {
        return name.replace('_', ' ');
    }

    // ------------------------------------------------------------------ consulter

    private ConsoleReply list() {
        List<GuildFile> all = administration.list();
        if (all.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.info("Aucune guilde."));
        }
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success(all.size() + (all.size() > 1 ? " guildes :" : " guilde :")));
        all.forEach(file -> lines.add(ConsoleLine.info("  " + summary(file))));
        return new ConsoleReply(lines, Optional.empty());
    }

    private static ConsoleReply describe(GuildFile file) {
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success(summary(file)));
        file.members().forEach(member -> lines.add(ConsoleLine.info("  " + describe(member))));
        return new ConsoleReply(lines, Optional.empty());
    }

    private static String summary(GuildFile file) {
        return file.guild().name().value() + " : niveau " + file.level() + ", " + file.members().size()
                + (file.members().size() > 1 ? " membres" : " membre") + " sur " + file.maxMembers()
                + (file.guild().sizeWaived() ? ", dispensée du nombre de membres" : "");
    }

    private static String describe(GuildMemberSheet sheet) {
        GuildMember member = sheet.member();
        String rights = member.isLeader() ? "meneur" : "rang " + member.rank() + (
                member.rights().equals(GuildRights.EVERYTHING) ? ", tous les droits"
                        : member.rights().equals(GuildRights.NONE) ? ", aucun droit" : ", droits " + member.rights().mask());
        return sheet.character().name().value() + ", niveau " + sheet.character().level().value() + ", " + rights
                + (sheet.presence() == GuildMemberSheet.Presence.OFFLINE ? "" : ", en jeu");
    }

    // ------------------------------------------------------------------ guilde

    private ConsoleReply create(PlayerCharacter target) {
        return guilds.openCreationFreely(target.id())
                ? success("La fenêtre de création de guilde s'ouvre pour " + target.name().value() + ".")
                : error(target.name().value() + " n'est pas en jeu, ou a déjà une guilde.");
    }

    private ConsoleReply found(PlayerCharacter target, String name) {
        return reply(administration.found(name, target.id()), target,
                () -> "La guilde " + name + " est fondée, " + target.name().value() + " en est le meneur.");
    }

    private ConsoleReply level(PlayerCharacter target, String value) {
        Optional<Integer> level = number(value).filter(asked -> asked >= Level.MIN && asked <= Level.MAX);
        if (level.isEmpty()) {
            return error("Le niveau d'une guilde va de " + Level.MIN + " à " + Level.MAX + ".");
        }
        return describe(target, guilds.setLevel(target.id(), level.get()),
                sheet -> "passe au niveau " + sheet.level() + " : " + sheet.boostPoints() + " points à répartir.");
    }

    private ConsoleReply waive(PlayerCharacter target, boolean waived) {
        return describe(target, guilds.waiveSize(target.id(), waived), sheet -> waived
                ? "peut poser des percepteurs quel que soit son nombre de membres."
                : "a de nouveau besoin de " + guilds.minMembers() + " membres pour ses percepteurs.");
    }

    private static ConsoleReply describe(PlayerCharacter target, Optional<GuildSheet> sheet,
                                         Function<GuildSheet, String> news) {
        return sheet.map(found -> success("La guilde " + found.guild().name().value() + " " + news.apply(found)))
                .orElseGet(() -> withoutGuild(target));
    }

    private ConsoleReply rename(PlayerCharacter target, String name) {
        Optional<GuildFile> file = administration.guildOf(target.id());
        return file.map(found -> reply(administration.rename(found.guild().id(), name), target,
                () -> "La guilde " + found.guild().name().value() + " s'appelle maintenant " + name + "."))
                .orElseGet(() -> withoutGuild(target));
    }

    private ConsoleReply disband(PlayerCharacter target) {
        Optional<GuildFile> file = administration.guildOf(target.id());
        return file.map(found -> reply(administration.dissolve(found.guild().id()), target,
                () -> "La guilde " + found.guild().name().value() + " est dissoute."))
                .orElseGet(() -> withoutGuild(target));
    }

    // ------------------------------------------------------------------ membres

    private ConsoleReply add(PlayerCharacter admin, PlayerCharacter target) {
        return join(target, administration.guildOf(admin.id()), "Tu n'as pas de guilde.");
    }

    private ConsoleReply join(PlayerCharacter target, Optional<GuildFile> guild, String missing) {
        return guild.map(found -> reply(administration.addMember(found.guild().id(), target.id()), target,
                () -> target.name().value() + " entre dans la guilde " + found.guild().name().value() + "."))
                .orElseGet(() -> error(missing));
    }

    private ConsoleReply kick(PlayerCharacter target) {
        String guild = nameOfGuild(target.id());
        return reply(administration.removeMember(target.id()), target,
                () -> target.name().value() + " sort de la guilde " + guild + ".");
    }

    private ConsoleReply rank(PlayerCharacter target, String value) {
        return reply(administration.changeRank(target.id(), number(value).orElse(-1)), target,
                () -> target.name().value() + (number(value).orElseThrow() == GuildMember.LEADER_RANK
                        ? " est maintenant le meneur de la guilde " : " a maintenant le rang " + value
                        + " dans la guilde ") + nameOfGuild(target.id()) + ".");
    }

    private ConsoleReply rights(PlayerCharacter target, String value) {
        boolean all = value.equalsIgnoreCase("ALL");
        if (!all && !value.equalsIgnoreCase("NONE")) {
            return error("Usage : GUILD RIGHTS <ALL|NONE> [personnage]");
        }
        return reply(administration.changeRights(target.id(), all ? GuildRights.EVERYTHING : GuildRights.NONE), target,
                () -> target.name().value() + (all ? " a tous les droits" : " n'a plus aucun droit")
                        + " dans la guilde " + nameOfGuild(target.id()) + ".");
    }

    private String nameOfGuild(CharacterId id) {
        return guilds.identityOf(id).map(guild -> guild.name().value()).orElse("");
    }

    private static ConsoleReply withoutGuild(PlayerCharacter target) {
        return error(target.name().value() + " n'a pas de guilde.");
    }

    private static ConsoleReply reply(Outcome outcome, PlayerCharacter target, Supplier<String> done) {
        String name = target.name().value();
        return switch (outcome) {
            case DONE -> success(done.get());
            case GUILD_NOT_FOUND -> error("Cette guilde n'existe plus.");
            case CHARACTER_NOT_FOUND -> error("Ce personnage n'existe plus.");
            case NOT_A_MEMBER -> withoutGuild(target);
            case ALREADY_IN_GUILD -> error(name + " a déjà une guilde.");
            case INVALID_NAME -> error("Nom de guilde refusé : " + GuildName.MIN_LENGTH + " à " + GuildName.MAX_LENGTH
                    + " lettres sans accent, une majuscule au début (« _ » pour une espace).");
            case NAME_TAKEN -> error("Une guilde porte déjà ce nom.");
            case FULL -> error("Cette guilde est complète : monte d'abord son niveau.");
            case LEADER_STAYS -> error(name + " est le meneur : nomme d'abord un autre membre au rang 1.");
            case INVALID_RANK -> error("Le rang va de " + GuildMember.TRIAL_RANK + " à " + GuildMember.MAX_RANK
                    + " (1 : meneur, 2 : bras droit, 0 : à l'essai).");
            case INVALID_LEVEL -> error("Le niveau d'une guilde va de " + Level.MIN + " à " + Level.MAX + ".");
        };
    }
}
