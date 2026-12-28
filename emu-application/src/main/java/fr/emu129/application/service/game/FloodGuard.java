package fr.emu129.application.service.game;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatText;

/**
 * Retient les bavards : un temps d'attente sépare deux annonces de commerce ou de recrutement, et le même message ne se
 * répète pas deux fois de suite. Un maître du jeu parle comme il veut.
 */
public final class FloodGuard {

    /** Entre deux annonces d'un même canal ; le client affiche ce délai sans le fixer. */
    static final Duration ANNOUNCEMENT_DELAY = Duration.ofSeconds(30);

    private static final Set<ChatChannel> ANNOUNCEMENTS = EnumSet.of(ChatChannel.TRADE, ChatChannel.RECRUITMENT);
    private static final Set<ChatChannel> PUBLIC = EnumSet.of(ChatChannel.MAP, ChatChannel.TRADE,
            ChatChannel.RECRUITMENT);

    private final Clock clock;
    private final Map<Voice, Said> lastWords = new ConcurrentHashMap<>();

    public FloodGuard(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Pourquoi ce message ne passe pas ; vide s'il passe, et il compte alors pour le suivant. */
    Optional<SpeakResult> hold(OnlinePlayer speaker, ChatChannel channel, ChatText text) {
        if (speaker.gameMaster() || !PUBLIC.contains(channel)) {
            return Optional.empty();
        }
        Voice voice = new Voice(speaker.character().id(), channel);
        Said last = lastWords.get(voice);
        Instant now = clock.instant();
        if (last != null && ANNOUNCEMENTS.contains(channel)) {
            Duration left = Duration.between(now, last.at().plus(ANNOUNCEMENT_DELAY));
            if (left.isPositive()) {
                return Optional.of(new SpeakResult.TooSoon((left.toMillis() + 999) / 1000));
            }
        }
        if (last != null && last.text().equals(text)) {
            return Optional.of(new SpeakResult.Repeated());
        }
        lastWords.put(voice, new Said(text, now));
        return Optional.empty();
    }

    private record Voice(CharacterId speaker, ChatChannel channel) {
    }

    private record Said(ChatText text, Instant at) {
    }
}
