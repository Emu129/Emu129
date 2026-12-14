package fr.emu129.application.service.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.in.game.SpeakUseCase;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatMessageSending;
import fr.emu129.domain.chat.ChatText;

/**
 * Diffuse un message selon son canal. Les canaux de guilde, d'équipe et d'alignement attendent que ces notions
 * existent : ils sont refusés pour l'instant.
 */
public final class SpeakService implements SpeakUseCase {

    private final PresenceRegistry presence;
    private final DomainEventPublisher events;

    private final Function<CharacterId, List<CharacterId>> partyOf;

    public SpeakService(PresenceRegistry presence, DomainEventPublisher events) {
        this(presence, events, id -> List.of());
    }

    /** @param partyOf les membres du groupe d'un joueur, lui compris ; vide s'il n'a pas de groupe */
    public SpeakService(PresenceRegistry presence, DomainEventPublisher events,
                        Function<CharacterId, List<CharacterId>> partyOf) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.events = Objects.requireNonNull(events, "events");
        this.partyOf = Objects.requireNonNull(partyOf, "partyOf");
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
        if (command.channel() == ChatChannel.ADMIN && !speaker.gameMaster()) {
            return new SpeakResult.Unavailable("not a game master");
        }
        Optional<OnlinePlayer> recipient = Optional.empty();
        if (command.channel() == ChatChannel.PRIVATE) {
            recipient = presence.findByName(command.recipient());
            if (recipient.isEmpty()) {
                return new SpeakResult.RecipientNotFound(command.recipient());
            }
        }
        Optional<List<OnlinePlayer>> listeners = listeners(command.channel(), speaker, recipient);
        if (listeners.isEmpty()) {
            return new SpeakResult.Unavailable(command.channel() + " channel is not available yet");
        }
        ChatMessageSending sending = events.publish(
                new ChatMessageSending(speaker.character(), command.channel(), text.get()));
        if (sending.isVetoed()) {
            return new SpeakResult.Vetoed(sending.vetoReason());
        }
        String attachments = command.attachments().replace("<", "").replace(">", "");
        GameNotification message = new GameNotification.ChatMessageReceived(command.channel(),
                speaker.character(), text.get(), attachments);
        listeners.get().forEach(listener -> listener.connection().notify(message));
        if (recipient.isPresent()) {
            return new SpeakResult.Whispered(recipient.get().character(), text.get(), attachments);
        }
        return new SpeakResult.Sent(listeners.get().size());
    }

    private Optional<List<OnlinePlayer>> listeners(ChatChannel channel, OnlinePlayer speaker,
                                                   Optional<OnlinePlayer> recipient) {
        return switch (channel) {
            case MAP -> Optional.of(presence.playersOn(speaker.mapId()));
            case TRADE, RECRUITMENT -> Optional.of(presence.all());
            case ADMIN -> Optional.of(presence.all().stream().filter(OnlinePlayer::gameMaster).toList());
            case PRIVATE -> recipient.map(List::of);
            case PARTY -> Optional.of(partyOf.apply(speaker.character().id()).stream()
                    .flatMap(member -> presence.find(member).stream()).toList())
                    .filter(members -> !members.isEmpty());
            case ALIGNMENT, GUILD, TEAM -> Optional.empty();
        };
    }
}
