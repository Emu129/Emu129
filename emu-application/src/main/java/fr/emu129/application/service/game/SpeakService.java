package fr.emu129.application.service.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.in.game.SpeakUseCase;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.chat.ChatMessageSending;
import fr.emu129.domain.chat.ChatText;

public final class SpeakService implements SpeakUseCase {

    private final PresenceRegistry presence;
    private final DomainEventPublisher events;

    public SpeakService(PresenceRegistry presence, DomainEventPublisher events) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public SpeakResult speak(SpeakCommand command) {
        Optional<OnlinePlayer> speaker = presence.find(command.speaker());
        if (speaker.isEmpty()) {
            return new SpeakResult.Rejected("speaker is not in game");
        }
        Optional<ChatText> text = ChatText.parse(command.text());
        if (text.isEmpty()) {
            return new SpeakResult.Rejected("empty or too long message");
        }
        ChatMessageSending sending = events.publish(
                new ChatMessageSending(speaker.get().character(), command.channel(), text.get()));
        if (sending.isVetoed()) {
            return new SpeakResult.Vetoed(sending.vetoReason());
        }
        String attachments = command.attachments().replace("<", "").replace(">", "");
        GameNotification message = new GameNotification.ChatMessageReceived(command.channel(),
                speaker.get().character(), text.get(), attachments);
        List<OnlinePlayer> listeners = presence.playersOn(speaker.get().mapId());
        listeners.forEach(listener -> listener.connection().notify(message));
        return new SpeakResult.Sent(listeners.size());
    }
}
