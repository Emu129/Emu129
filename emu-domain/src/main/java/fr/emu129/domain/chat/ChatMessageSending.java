package fr.emu129.domain.chat;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.shared.VetoableEvent;

/**
 * Publié avant la diffusion d'un message. Un plugin peut l'intercepter (veto), par exemple
 * pour transformer « .commande » en action au lieu de l'afficher.
 */
public final class ChatMessageSending extends VetoableEvent {

    private final PlayerCharacter speaker;
    private final ChatChannel channel;
    private final ChatText text;

    public ChatMessageSending(PlayerCharacter speaker, ChatChannel channel, ChatText text) {
        this.speaker = Objects.requireNonNull(speaker, "speaker");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.text = Objects.requireNonNull(text, "text");
    }

    public PlayerCharacter speaker() {
        return speaker;
    }

    public ChatChannel channel() {
        return channel;
    }

    public ChatText text() {
        return text;
    }
}
