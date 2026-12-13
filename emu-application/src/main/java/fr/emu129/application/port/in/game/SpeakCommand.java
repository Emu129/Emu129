package fr.emu129.application.port.in.game;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;

/** Un message tapé par le joueur, encore brut. */
public record SpeakCommand(CharacterId speaker, ChatChannel channel, String text, String attachments) {

    public SpeakCommand {
        Objects.requireNonNull(speaker, "speaker");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(attachments, "attachments");
    }
}
