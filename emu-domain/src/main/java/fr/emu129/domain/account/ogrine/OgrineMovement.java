package fr.emu129.domain.account.ogrine;

import java.time.Instant;
import java.util.Objects;

/**
 * Une ligne de l'historique des ogrines d'un compte.
 *
 * @param amount ogrines gagnées, ou dépensées si négatif ; jamais 0
 * @param detail ce qui a été acheté ou le motif, tel qu'on le montre au joueur
 * @param author nom de compte du maître du jeu qui l'a décidé ; vide si le compte a agi lui-même
 */
public record OgrineMovement(Instant at, long amount, OgrineReason reason, String detail, String author) {

    public static final int MAX_DETAIL_LENGTH = 100;

    public OgrineMovement {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(detail, "detail");
        Objects.requireNonNull(author, "author");
        if (amount == 0) {
            throw new IllegalArgumentException("A movement changes the balance");
        }
        if (detail.length() > MAX_DETAIL_LENGTH) {
            throw new IllegalArgumentException("Detail too long: " + detail.length());
        }
    }

    /** Un mouvement que le compte a provoqué lui-même. */
    public OgrineMovement(Instant at, long amount, OgrineReason reason, String detail) {
        this(at, amount, reason, detail, "");
    }
}
