package fr.emu129.application.port.in.game;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;

/**
 * Un message tapé par le joueur, encore brut.
 *
 * @param recipient nom du destinataire d'un message privé ; vide pour les autres canaux
 */
public record SpeakCommand(CharacterId speaker, ChatChannel channel, String recipient, String text,
                           String attachments) {

    public SpeakCommand {
        Objects.requireNonNull(speaker, "speaker");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(attachments, "attachments");
    }

    public SpeakCommand(CharacterId speaker, ChatChannel channel, String text, String attachments) {
        this(speaker, channel, "", text, attachments);
    }

    public static SpeakCommand whisper(CharacterId speaker, String recipient, String text, String attachments) {
        return new SpeakCommand(speaker, ChatChannel.PRIVATE, recipient, text, attachments);
    }
}
