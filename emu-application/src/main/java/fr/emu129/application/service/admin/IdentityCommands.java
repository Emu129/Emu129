package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.character.TitleTemplate;
import fr.emu129.domain.social.Emotes;

/**
 * Commandes de la console sur ce qui s'affiche au-dessus d'un personnage (toi par défaut, sinon par son nom, en
 * jeu ou non) : ses titres et son nom.
 */
public final class IdentityCommands implements ConsoleCommands {

    static final String TITLE_USAGE = "Usage : TITLE [numéro[:texte] | OFF | DEL <numéro>] [personnage]";
    private static final String OFF = "OFF";
    private static final String DELETE = "DEL";

    private final Titles titles;
    private final Progressions progressions;
    private final KnownEmotes emotes;

    public IdentityCommands(Titles titles, Progressions progressions, KnownEmotes emotes) {
        this.titles = Objects.requireNonNull(titles, "titles");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.emotes = Objects.requireNonNull(emotes, "emotes");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("TITLE", "TITLE [numéro[:texte] | OFF | DEL <numéro>] [personnage]",
                        "liste des titres, ou donner un titre (porté aussitôt, vu au survol du personnage), ne plus en "
                        + "porter, en retirer un", this::title, "TITRE"),
                ConsoleCommand.of("TITLES", "TITLES [personnage]", "les titres d'un personnage et celui qu'il porte",
                        this::ownedTitles, "TITRES"),
                ConsoleCommand.of("EMOTE", "EMOTE <numéro> [personnage]", "apprendre une attitude (toi par défaut)",
                        this::emote, "ATTITUDE"),
                ConsoleCommand.of("RENAME", "RENAME [personnage] <nouveau nom>",
                        "renommer un personnage (toi par défaut), en jeu ou non, nom libre (ex. [Admin]Bou-Tal)",
                        this::rename, "RENOMMER"));
    }

    /**
     * TITLE : la liste des titres du client ; TITLE &lt;numéro&gt;[:texte] [personnage] : donner un titre, porté
     * aussitôt ; TITLE OFF [personnage] : ne plus en porter ; TITLE DEL &lt;numéro&gt; [personnage] : le retirer.
     */
    ConsoleReply title(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return catalog();
        }
        String first = arguments.getFirst().toUpperCase(Locale.ROOT);
        if (first.equals(OFF)) {
            return arguments.size() > 2 ? error(TITLE_USAGE) : takeOff(admin, arguments.subList(1, arguments.size()));
        }
        if (first.equals(DELETE)) {
            return revoke(admin, arguments.subList(1, arguments.size()));
        }
        if (arguments.size() > 2) {
            return error(TITLE_USAGE);
        }
        String[] parts = arguments.getFirst().split(":", 2);
        Optional<Integer> id = number(parts[0]).filter(value -> value > 0);
        if (id.isEmpty()) {
            return error(TITLE_USAGE);
        }
        Optional<TitleTemplate> template = titles.template(id.get());
        if (template.isEmpty()) {
            return error("Aucun titre numéro " + id.get() + ". Tape TITLE pour la liste.");
        }
        String parameter = parts.length > 1 ? parts[1] : "";
        Optional<String> problem = parameterProblem(template.get(), parameter);
        if (problem.isPresent()) {
            return error(problem.get());
        }
        Optional<PlayerCharacter> target = target(admin, arguments.subList(1, arguments.size()));
        if (target.isEmpty()) {
            return notFound(arguments.get(1));
        }
        titles.grant(target.get().id(), new Title(id.get(), parameter));
        return success(target.get().name().value() + " porte désormais le titre « "
                + template.get().describe(parameter) + " ».");
    }

    /** EMOTE &lt;numéro&gt; [personnage] : apprendre une attitude, celles du fichier lang « emotes » du client. */
    ConsoleReply emote(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> id = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst()).filter(value -> value > 1 && value <= Emotes.LAST_OF_CLIENT);
        if (id.isEmpty()) {
            return error("Usage : EMOTE <numéro de 2 à " + Emotes.LAST_OF_CLIENT + "> [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments.subList(1, arguments.size()));
        if (target.isEmpty()) {
            return notFound(arguments.get(1));
        }
        emotes.learn(target.get().id(), id.get());
        return success(target.get().name().value() + " connaît l'attitude " + id.get() + ".");
    }

    /** TITLES [personnage] : les titres d'un personnage, et celui qu'il porte. */
    ConsoleReply ownedTitles(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 1) {
            return error("Usage : TITLES [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments);
        if (target.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        String name = target.get().name().value();
        List<Title> owned = titles.owned(target.get().id());
        if (owned.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.info(name + " n'a aucun titre."));
        }
        Optional<Integer> worn = titles.worn(target.get().id()).map(Title::id);
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success("Titres de " + name + " :"));
        owned.forEach(title -> lines.add(ConsoleLine.info(title.id() + " : " + describe(title)
                + (worn.filter(id -> id == title.id()).isPresent() ? " (porté)" : ""))));
        return new ConsoleReply(lines, Optional.empty());
    }

    /**
     * RENAME &lt;nouveau nom&gt; ou RENAME &lt;personnage&gt; &lt;nouveau nom&gt; : nom libre, pas seulement selon les
     * règles du jeu (« [Admin]Bou-Tal »).
     */
    ConsoleReply rename(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty() || arguments.size() > 2) {
            return error("Usage : RENAME [personnage] <nouveau nom>");
        }
        Optional<PlayerCharacter> target = arguments.size() == 2
                ? progressions.findByName(arguments.getFirst())
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        return switch (titles.rename(target.get(), arguments.getLast())) {
            case Titles.Rename.Renamed renamed -> success(renamed.before().value() + " s'appelle désormais "
                    + renamed.after().value() + ".");
            case Titles.Rename.Invalid invalid -> error("Nom refusé : " + CharacterName.MIN_LENGTH + " à "
                    + CharacterName.MAX_LENGTH + " caractères, sans espace ni ; | , * < > \" ' & ~ % # : ^ \\.");
            case Titles.Rename.Taken taken -> error("Un personnage s'appelle déjà " + taken.name().value() + ".");
            case Titles.Rename.Fighting fighting -> error(target.get().name().value()
                    + " est en combat : renomme-le après.");
        };
    }

    private ConsoleReply catalog() {
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success("Titres (TITLE <numéro> [personnage], ou TITLE <numéro>:<texte> pour ceux "
                + "qui ont « %1 ») :"));
        titles.catalog().forEach(template -> lines.add(ConsoleLine.info(template.id() + " : " + template.text())));
        return new ConsoleReply(lines, Optional.empty());
    }

    private ConsoleReply takeOff(OnlinePlayer admin, List<String> arguments) {
        Optional<PlayerCharacter> target = target(admin, arguments);
        if (target.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        titles.wear(target.get().id(), Optional.empty());
        return success(target.get().name().value() + " ne porte plus de titre.");
    }

    private ConsoleReply revoke(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> id = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst());
        if (id.isEmpty()) {
            return error("Usage : TITLE DEL <numéro> [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments.subList(1, arguments.size()));
        if (target.isEmpty()) {
            return notFound(arguments.get(1));
        }
        String name = target.get().name().value();
        return titles.revoke(target.get().id(), id.get())
                ? success(name + " perd le titre " + id.get() + ".")
                : error(name + " n'a pas le titre " + id.get() + ".");
    }

    /** Pourquoi ce paramètre ne convient pas au titre ; vide s'il convient. */
    private static Optional<String> parameterProblem(TitleTemplate template, String parameter) {
        if (!template.needsParameter()) {
            return parameter.isEmpty() ? Optional.empty()
                    : Optional.of("Le titre " + template.id() + " n'attend pas de texte.");
        }
        if (parameter.isEmpty()) {
            return Optional.of("Le titre « " + template.text() + " » attend un texte à la place de %1, ex. TITLE "
                    + template.id() + (template.parameterType() == TitleTemplate.MONSTER_PARAMETER ? ":36" : ":Nom")
                    + ".");
        }
        if (template.parameterType() == TitleTemplate.MONSTER_PARAMETER && number(parameter).isEmpty()) {
            return Optional.of("Le titre " + template.id() + " attend le numéro d'un monstre.");
        }
        if (!Title.isValidParameter(parameter)) {
            return Optional.of("Texte refusé : au plus " + Title.MAX_PARAMETER_LENGTH
                    + " caractères, sans ; | , ni *.");
        }
        return Optional.empty();
    }

    private String describe(Title title) {
        return titles.template(title.id()).map(template -> template.describe(title.parameter()))
                .orElse("titre inconnu du client");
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
