package fr.emu129.domain.bot;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Quelque chose qui cloche, qu'un bot a rencontré. La même anomalie au même endroit n'est notée qu'une fois.
 *
 * @param subject     ce qui la distingue des autres de son genre : une carte, un sort, un PNJ…
 * @param summary     en une phrase
 * @param extract     les dernières actions du bot avant qu'elle n'arrive la première fois
 * @param occurrences combien de fois elle est arrivée
 * @param ticket      celui qui la suit
 */
public record BotAnomaly(Kind kind, String subject, String summary, String extract, Instant firstSeen, Instant lastSeen,
                         long occurrences, Optional<Ticket> ticket) {

    public enum Kind {
        STUCK("Bot bloqué"),
        FROZEN_FIGHT("Combat figé"),
        ENDLESS_FIGHT("Combat sans fin"),
        SPELL_WITHOUT_EFFECT("Sort sans effet"),
        INCOHERENT_GAINS("Gains incohérents"),
        SERVER_ERROR("Erreur du serveur"),
        NO_ANSWER("PNJ, zaap ou passage sans réponse");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /**
     * @param openedByUs vrai si ce serveur l'a ouvert ; faux s'il existait déjà
     * @param reportedAt la dernière fois qu'on y a écrit
     */
    public record Ticket(String key, boolean openedByUs, Instant reportedAt) {
        public Ticket {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(reportedAt, "reportedAt");
        }
    }

    public BotAnomaly {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(summary, "summary");
        Objects.requireNonNull(extract, "extract");
        Objects.requireNonNull(firstSeen, "firstSeen");
        Objects.requireNonNull(lastSeen, "lastSeen");
        Objects.requireNonNull(ticket, "ticket");
    }

    /** Une première fois. */
    public BotAnomaly(Kind kind, String subject, String summary, String extract, Instant seenAt) {
        this(kind, subject, summary, extract, seenAt, seenAt, 1, Optional.empty());
    }

    public BotAnomaly again(Instant now) {
        return new BotAnomaly(kind, subject, summary, extract, firstSeen, now, occurrences + 1, ticket);
    }

    public BotAnomaly followedBy(Ticket tracked) {
        return new BotAnomaly(kind, subject, summary, extract, firstSeen, lastSeen, occurrences, Optional.of(tracked));
    }
}
