package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.guild.GuildSheet;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.Guild;

/**
 * Commandes de la console sur la guilde d'un personnage (toi par défaut, sinon par son nom) :
 * <ul>
 *   <li>GUILD CREATE : ouvrir la fenêtre de création, sans temple ni guildalogemme ;</li>
 *   <li>GUILD LEVEL &lt;niveau&gt; : porter la guilde à ce niveau ;</li>
 *   <li>GUILD FREE ou GUILD STRICT : la dispenser des 10 membres nécessaires aux percepteurs, ou plus.</li>
 * </ul>
 */
public final class GuildCommands {

    static final String SYNTAX = "GUILD CREATE | LEVEL <niveau> | FREE | STRICT [personnage]";
    private static final String USAGE = "Usage : " + SYNTAX;

    private final GuildService guilds;
    private final Progressions progressions;

    public GuildCommands(GuildService guilds, Progressions progressions) {
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    ConsoleReply guild(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return error(USAGE);
        }
        String action = arguments.getFirst().toUpperCase(Locale.ROOT);
        boolean leveling = action.equals("LEVEL");
        List<String> rest = arguments.subList(Math.min(arguments.size(), leveling ? 2 : 1), arguments.size());
        if (rest.size() > 1) {
            return error(USAGE);
        }
        Optional<PlayerCharacter> target = rest.isEmpty() ? Optional.of(admin.character())
                : progressions.findByName(rest.getFirst());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + rest.getFirst() + ".");
        }
        return switch (action) {
            case "CREATE" -> create(target.get());
            case "LEVEL" -> level(target.get(), arguments);
            case "FREE" -> waive(target.get(), true);
            case "STRICT" -> waive(target.get(), false);
            default -> error(USAGE);
        };
    }

    private ConsoleReply create(PlayerCharacter target) {
        return guilds.openCreationFreely(target.id())
                ? success("La fenêtre de création de guilde s'ouvre pour " + target.name().value() + ".")
                : error(target.name().value() + " n'est pas en jeu, ou a déjà une guilde.");
    }

    private ConsoleReply level(PlayerCharacter target, List<String> arguments) {
        Optional<Integer> level = arguments.size() < 2 ? Optional.empty()
                : number(arguments.get(1)).filter(value -> value >= Level.MIN && value <= Level.MAX);
        if (level.isEmpty()) {
            return error("Le niveau d'une guilde va de " + Level.MIN + " à " + Level.MAX + ".");
        }
        return describe(target, guilds.setLevel(target.id(), level.get()),
                sheet -> "passe au niveau " + sheet.level() + " : " + sheet.boostPoints() + " points à répartir.");
    }

    private ConsoleReply waive(PlayerCharacter target, boolean waived) {
        return describe(target, guilds.waiveSize(target.id(), waived), sheet -> waived
                ? "peut poser des percepteurs quel que soit son nombre de membres."
                : "a de nouveau besoin de " + Guild.MIN_VALID_MEMBERS + " membres pour ses percepteurs.");
    }

    private static ConsoleReply describe(PlayerCharacter target, Optional<GuildSheet> sheet,
                                         Function<GuildSheet, String> news) {
        return sheet.map(found -> success("La guilde " + found.guild().name().value() + " " + news.apply(found)))
                .orElseGet(() -> error(target.name().value() + " n'a pas de guilde."));
    }
}
