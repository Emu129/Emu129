package fr.emu129.application.service.game;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.game.RollDiceResult;
import fr.emu129.application.port.in.game.RollDiceUseCase;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.Dice;

/** Lance les dés de « /roll » et montre le résultat aux joueurs du canal. */
public final class RollDiceService implements RollDiceUseCase {

    /** Temps entre deux lancers d'un même joueur. */
    static final Duration DELAY = Duration.ofSeconds(3);

    private final PresenceRegistry presence;
    private final ChatAudience audience;
    private final RandomGenerator random;
    private final Clock clock;
    private final Map<CharacterId, Instant> lastRolls = new ConcurrentHashMap<>();

    public RollDiceService(PresenceRegistry presence, ChatAudience audience, RandomGenerator random, Clock clock) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.audience = Objects.requireNonNull(audience, "audience");
        this.random = Objects.requireNonNull(random, "random");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public RollDiceResult rollDice(CharacterId roller, ChatChannel channel, int count, int faces) {
        Optional<RollDiceResult> refusal = refusal(count, faces);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        Optional<OnlinePlayer> found = presence.find(roller);
        Optional<List<OnlinePlayer>> listeners = found.flatMap(player -> audience.listeners(channel, player));
        if (listeners.isEmpty()) {
            return new RollDiceResult.Unavailable();
        }
        Instant now = clock.instant();
        Instant last = lastRolls.get(roller);
        if (last != null && last.plus(DELAY).isAfter(now)) {
            long wait = Duration.between(now, last.plus(DELAY)).toMillis();
            return new RollDiceResult.Refused(RollDiceResult.Reason.TOO_SOON, (int) Math.ceilDiv(wait, 1000L));
        }
        lastRolls.put(roller, now);
        lastRolls.values().removeIf(instant -> !instant.plus(DELAY).isAfter(now));
        Dice dice = new Dice(count, faces);
        int total = dice.roll(random);
        GameNotification result = new ChatNotification.DiceRolled(channel, found.get().character(), dice, total);
        listeners.get().forEach(listener -> listener.connection().notify(result));
        return new RollDiceResult.Rolled(total);
    }

    private static Optional<RollDiceResult> refusal(int count, int faces) {
        if (count < Dice.MIN_COUNT) {
            return refused(RollDiceResult.Reason.TOO_FEW_DICE, Dice.MIN_COUNT);
        }
        if (count > Dice.MAX_COUNT) {
            return refused(RollDiceResult.Reason.TOO_MANY_DICE, Dice.MAX_COUNT);
        }
        if (faces < Dice.MIN_FACES) {
            return refused(RollDiceResult.Reason.TOO_FEW_FACES, Dice.MIN_FACES);
        }
        if (faces > Dice.MAX_FACES) {
            return refused(RollDiceResult.Reason.TOO_MANY_FACES, Dice.MAX_FACES);
        }
        return Optional.empty();
    }

    private static Optional<RollDiceResult> refused(RollDiceResult.Reason reason, int limit) {
        return Optional.of(new RollDiceResult.Refused(reason, limit));
    }
}
