package fr.emu129.domain.character;

import java.util.Objects;

/**
 * Énergie d'un personnage. Chaque défaite en coûte ; à zéro il meurt : sa tombe reste sur place, puis son âme libérée
 * erre en fantôme jusqu'à une statue de phénix.
 */
public record Energy(int points, LifeState state) {

    public static final int MAX = 10_000;
    /** Ce qui reste d'énergie à qui revient à la vie. */
    public static final int AFTER_RESURRECTION = 1_000;
    /** En dessous, le joueur est prévenu que son énergie est dangereusement basse. */
    public static final int LOW = 1_000;
    private static final int LOSS_PER_LEVEL = 10;

    public static final Energy FULL = new Energy(MAX, LifeState.ALIVE);

    public Energy {
        Objects.requireNonNull(state, "state");
        if (points < 0 || points > MAX) {
            throw new IllegalArgumentException("Energy out of range: " + points);
        }
        if ((points == 0) == (state == LifeState.ALIVE)) {
            throw new IllegalArgumentException("Impossible energy: " + points + " points while " + state);
        }
    }

    /** Vivant avec ces points, ramenés dans les limites ; mort s'il n'en reste pas. */
    public static Energy of(int points) {
        int kept = Math.clamp(points, 0, MAX);
        return new Energy(kept, kept == 0 ? LifeState.TOMB : LifeState.ALIVE);
    }

    public boolean isAlive() {
        return state == LifeState.ALIVE;
    }

    public boolean isLow() {
        return isAlive() && points <= LOW;
    }

    /** Après une défaite : dix points perdus par niveau. Un mort n'a plus rien à perdre. */
    public Energy afterDefeat(Level level) {
        return afterDefeat(level, 0);
    }

    /** @param extraLoss points perdus en plus, face à un ennemi qui a le don d'affaiblissement */
    public Energy afterDefeat(Level level, int extraLoss) {
        return isAlive() ? of(points - LOSS_PER_LEVEL * level.value() - extraLoss) : this;
    }

    /** Sans dépasser le maximum. L'énergie ne revient pas à un mort. */
    public Energy plus(long gained) {
        return isAlive() ? of((int) Math.min(MAX, points + Math.max(0, gained))) : this;
    }

    /** L'âme quitte la tombe. */
    public Energy released() {
        return state == LifeState.TOMB ? new Energy(0, LifeState.GHOST) : this;
    }

    public Energy resurrected() {
        return isAlive() ? this : of(AFTER_RESURRECTION);
    }
}
