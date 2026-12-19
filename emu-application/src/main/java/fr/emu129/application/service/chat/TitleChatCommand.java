package fr.emu129.application.service.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.chat.ChatCommandService.Audience;
import fr.emu129.application.service.chat.ChatCommandService.ChatCommand;
import fr.emu129.domain.character.Title;

/**
 * « !titre » : un joueur voit les titres qu'il possède et choisit celui qu'il porte (« !titre 8 »), ou n'en porte
 * plus (« !titre off »). Seul un maître du jeu en donne (TITLE dans la console).
 */
public final class TitleChatCommand {

    private static final String OFF = "OFF";

    private final Titles titles;

    public TitleChatCommand(Titles titles) {
        this.titles = Objects.requireNonNull(titles, "titles");
    }

    public ChatCommand command() {
        return new ChatCommand("TITRE", "!titre [numéro|off]", "voir tes titres, en porter un ou plus aucun",
                Audience.EVERYONE, this::run);
    }

    /** Alias de la commande, que !help ne liste pas. */
    public static String[] aliases() {
        return new String[] {"TITLE", "TITRES", "TITLES"};
    }

    private ChatCommandReply run(OnlinePlayer player, List<String> arguments) {
        if (arguments.isEmpty()) {
            return list(player);
        }
        if (arguments.size() > 1) {
            return ChatCommandReply.of(Line.chat("Usage : !titre [numéro|off]"));
        }
        String argument = arguments.getFirst();
        if (argument.toUpperCase(Locale.ROOT).equals(OFF)) {
            titles.wear(player.character().id(), Optional.empty());
            return ChatCommandReply.of(Line.chat("Tu ne portes plus de titre."));
        }
        Optional<Integer> id;
        try {
            id = Optional.of(Integer.parseInt(argument));
        } catch (NumberFormatException exception) {
            id = Optional.empty();
        }
        if (id.isEmpty()) {
            return ChatCommandReply.of(Line.chat("Usage : !titre [numéro|off]"));
        }
        Optional<Optional<Title>> worn = titles.wear(player.character().id(), id);
        if (worn.isEmpty()) {
            return ChatCommandReply.of(Line.chat("Tu n'as pas le titre " + id.get() + ". Tape !titre pour tes titres."));
        }
        return ChatCommandReply.of(Line.chat("Tu portes le titre « " + describe(worn.get().orElseThrow()) + " »."));
    }

    private ChatCommandReply list(OnlinePlayer player) {
        List<Title> owned = titles.owned(player.character().id());
        if (owned.isEmpty()) {
            return ChatCommandReply.of(Line.chat("Tu n'as aucun titre."));
        }
        Optional<Integer> worn = titles.worn(player.character().id()).map(Title::id);
        List<Line> lines = new ArrayList<>();
        lines.add(Line.chat("Tes titres (!titre <numéro> pour en porter un, !titre off pour aucun) :"));
        owned.forEach(title -> lines.add(Line.chat(title.id() + " : " + describe(title)
                + (worn.filter(id -> id == title.id()).isPresent() ? " (porté)" : ""))));
        return new ChatCommandReply(lines, Optional.empty());
    }

    private String describe(Title title) {
        return titles.template(title.id()).map(template -> template.describe(title.parameter()))
                .orElse("titre " + title.id());
    }
}
