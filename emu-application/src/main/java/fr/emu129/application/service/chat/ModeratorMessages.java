package fr.emu129.application.service.chat;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.chat.ChatCommandService.Audience;
import fr.emu129.application.service.chat.ChatCommandService.ChatCommand;
import fr.emu129.domain.chat.ChatText;

/**
 * « /wa » : un maître du jeu écrit en rouge à un joueur. Le client l'envoie au serveur sous la forme « !mp ». À la
 * différence de /w, le message parvient aussi à un joueur absent ou invisible. Comme avec /w, l'expéditeur voit son
 * message, en rouge lui aussi.
 */
public final class ModeratorMessages {

    private static final String USAGE = "/wa <personnage> <message>";
    /** Le tchat affiche du HTML : sans cela, les chevrons disparaîtraient. */
    private static final String ESCAPED_USAGE = USAGE.replace("<", "&lt;").replace(">", "&gt;");

    private final PresenceRegistry presence;

    public ModeratorMessages(PresenceRegistry presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    public ChatCommand command() {
        return new ChatCommand("MP", ESCAPED_USAGE, "écrire en rouge à un joueur, au nom de la modération",
                Audience.GAME_MASTERS, this::send);
    }

    private ChatCommandReply send(OnlinePlayer moderator, List<String> arguments) {
        Optional<ChatText> text = arguments.size() < 2 ? Optional.empty()
                : ChatText.parse(String.join(" ", arguments.subList(1, arguments.size())));
        if (text.isEmpty()) {
            return ChatCommandReply.of(Line.chat("Usage : " + ESCAPED_USAGE));
        }
        Optional<OnlinePlayer> recipient = presence.findByName(arguments.getFirst());
        if (recipient.isEmpty()) {
            String name = arguments.getFirst().replace("<", "").replace(">", "");
            return ChatCommandReply.of(Line.chat(name + " n'est pas en jeu."));
        }
        recipient.get().connection().notify(
                new ChatNotification.ModeratorMessage(moderator.character().name().value(), text.get()));
        moderator.connection().notify(
                new ChatNotification.ModeratorMessageSent(recipient.get().character().name().value(), text.get()));
        return ChatCommandReply.of();
    }
}
