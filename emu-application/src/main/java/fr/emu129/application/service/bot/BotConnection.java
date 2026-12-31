package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;
import java.util.stream.Stream;

import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.JointCraftEvent;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;

/**
 * La connexion d'un bot : personne au bout. Elle ne retient que ce qui appelle une réaction, que le bot aura à son
 * prochain battement ; ceux qui préviennent la carte n'attendent jamais après lui.
 */
final class BotConnection implements PlayerConnection {

    /** Ce à quoi un bot réagit. */
    sealed interface Request {

        /** Échange, artisanat ou guilde. */
        record Invitation() implements Request {
        }

        /** Ce joueur l'invite dans son groupe. */
        record Party(String inviterName) implements Request {
        }

        record Challenge(CharacterId challenger) implements Request {
        }

        /** Un joueur lui a écrit en privé. */
        record Whisper(CharacterId sender, String text) implements Request {
        }

        /** Un maître du jeu l'a exclu ou banni. */
        record Expulsion() implements Request {
        }
    }

    private final CharacterId bot;
    private final Consumer<FightNotification> fights;
    private final Queue<Request> requests = new ConcurrentLinkedQueue<>();

    /** @param fights qui suit ses combats */
    BotConnection(CharacterId bot, Consumer<FightNotification> fights) {
        this.bot = Objects.requireNonNull(bot, "bot");
        this.fights = Objects.requireNonNull(fights, "fights");
    }

    @Override
    public void notify(GameNotification notification) {
        if (notification instanceof FightNotification news) {
            fights.accept(news);
            return;
        }
        requestIn(notification).filter(request -> !requests.contains(request)).ifPresent(requests::add);
    }

    /** Les demandes reçues depuis la dernière fois. */
    List<Request> takeRequests() {
        return Stream.generate(requests::poll).takeWhile(Objects::nonNull).toList();
    }

    private Optional<Request> requestIn(GameNotification notification) {
        return switch (notification) {
            case ExchangeNotification.TradeRequested ignored -> Optional.of(new Request.Invitation());
            case PartyNotification.PartyInvited invited -> Optional.of(new Request.Party(invited.inviterName()));
            case AllegianceNotification.GuildChanged changed when changed.event() instanceof GuildEvent.InvitationReceived
                    -> Optional.of(new Request.Invitation());
            case JobNotification.JointCraftChanged changed when changed.event() instanceof JointCraftEvent.Requested
                    -> Optional.of(new Request.Invitation());
            case FightFlagNotification.ChallengeProposed proposed when proposed.targetId() == bot.value()
                    -> Optional.of(new Request.Challenge(new CharacterId(proposed.challengerId())));
            case ChatNotification.ChatMessageReceived message when message.channel() == ChatChannel.PRIVATE
                    && !message.speaker().id().isBot() -> Optional.of(
                            new Request.Whisper(message.speaker().id(), message.text().value()));
            case ChatNotification.Kicked ignored -> Optional.of(new Request.Expulsion());
            default -> Optional.empty();
        };
    }
}
