package fr.emu129.application.service.game;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;

import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.in.game.SpeakUseCase;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatMessageSending;
import fr.emu129.domain.chat.ChatText;

/** Diffuse un message selon son canal. */
public final class SpeakService implements SpeakUseCase {

    private final PresenceRegistry presence;
    private final DomainEventPublisher events;
    private final ChatAudience audience;
    private final BiPredicate<OnlinePlayer, OnlinePlayer> reaches;
    private final FloodGuard flood;

    public SpeakService(PresenceRegistry presence, DomainEventPublisher events, ChatAudience audience) {
        this(presence, events, audience, (speaker, recipient) -> true);
    }

    public SpeakService(PresenceRegistry presence, DomainEventPublisher events, ChatAudience audience,
                        BiPredicate<OnlinePlayer, OnlinePlayer> reaches) {
        this(presence, events, audience, reaches, new FloodGuard(Clock.systemUTC()));
    }

    /**
     * @param reaches si un message privé du premier parvient au second, qui peut être absent ou invisible
     * @param flood   retient les bavards
     */
    public SpeakService(PresenceRegistry presence, DomainEventPublisher events, ChatAudience audience,
                        BiPredicate<OnlinePlayer, OnlinePlayer> reaches, FloodGuard flood) {
        this.flood = Objects.requireNonNull(flood, "flood");
        this.reaches = Objects.requireNonNull(reaches, "reaches");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.events = Objects.requireNonNull(events, "events");
        this.audience = Objects.requireNonNull(audience, "audience");
    }

    @Override
    public SpeakResult speak(SpeakCommand command) {
        Optional<OnlinePlayer> found = presence.find(command.speaker());
        if (found.isEmpty()) {
            return new SpeakResult.Rejected("speaker is not in game");
        }
        OnlinePlayer speaker = found.get();
        Optional<ChatText> text = ChatText.parse(command.text());
        if (text.isEmpty()) {
            return new SpeakResult.Rejected("empty or too long message");
        }
        Optional<OnlinePlayer> recipient = Optional.empty();
        if (command.channel() == ChatChannel.PRIVATE) {
            recipient = presence.findByName(command.recipient());
            if (recipient.isEmpty()) {
                return new SpeakResult.RecipientNotFound(command.recipient());
            }
            if (!reaches.test(speaker, recipient.get())) {
                return new SpeakResult.RecipientUnreachable(recipient.get().character().name().value());
            }
        }
        Optional<List<OnlinePlayer>> listeners = recipient.isPresent()
                ? recipient.map(List::of)
                : audience.listeners(command.channel(), speaker);
        if (listeners.isEmpty()) {
            return new SpeakResult.Unavailable(command.channel() + " channel is not available yet");
        }
        Optional<SpeakResult> held = flood.hold(speaker, command.channel(), text.get());
        if (held.isPresent()) {
            return held.get();
        }
        ChatMessageSending sending = events.publish(
                new ChatMessageSending(speaker.character(), command.channel(), text.get()));
        if (sending.isVetoed()) {
            return new SpeakResult.Vetoed(sending.vetoReason());
        }
        String attachments = command.attachments().replace("<", "").replace(">", "");
        GameNotification message = new ChatNotification.ChatMessageReceived(command.channel(),
                speaker.character(), text.get(), attachments);
        listeners.get().forEach(listener -> listener.connection().notify(message));
        if (recipient.isPresent()) {
            return new SpeakResult.Whispered(recipient.get().character(), text.get(), attachments);
        }
        return new SpeakResult.Sent(listeners.get().size());
    }
}
