package fr.emu129.infrastructure.ticket;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.GameTicket;
import fr.emu129.application.port.out.GameTicketIssuer;
import fr.emu129.application.port.out.GameTicketRedeemer;
import fr.emu129.domain.account.AccountId;

/** Tickets gardés en mémoire, quand le serveur de connexion et le serveur de jeu vivent dans le même processus. */
public final class InMemoryGameTicketStore implements GameTicketIssuer, GameTicketRedeemer {

    private static final String LETTERS = "abcdefghijklmnopqrstuvwxyz";
    private static final int TICKET_LENGTH = 16;

    private record PendingTicket(AccountId accountId, Instant expiresAt) {
    }

    private final Map<GameTicket, PendingTicket> pending = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;
    private final Duration timeToLive;

    public InMemoryGameTicketStore(Clock clock, Duration timeToLive) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.timeToLive = Objects.requireNonNull(timeToLive, "timeToLive");
    }

    @Override
    public GameTicket issue(AccountId accountId) {
        Instant now = clock.instant();
        pending.values().removeIf(ticket -> ticket.expiresAt().isBefore(now));
        GameTicket ticket = new GameTicket(randomLetters());
        pending.put(ticket, new PendingTicket(accountId, now.plus(timeToLive)));
        return ticket;
    }

    @Override
    public Optional<AccountId> redeem(GameTicket ticket) {
        PendingTicket redeemed = pending.remove(ticket);
        if (redeemed == null || redeemed.expiresAt().isBefore(clock.instant())) {
            return Optional.empty();
        }
        return Optional.of(redeemed.accountId());
    }

    private String randomLetters() {
        StringBuilder letters = new StringBuilder(TICKET_LENGTH);
        for (int i = 0; i < TICKET_LENGTH; i++) {
            letters.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        }
        return letters.toString();
    }
}
