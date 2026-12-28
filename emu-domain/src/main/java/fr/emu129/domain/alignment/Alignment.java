package fr.emu129.domain.alignment;

import java.util.Arrays;
import java.util.Optional;

/** Camp d'un personnage, tel que le client le numérote. */
public enum Alignment {
    NEUTRAL(0),
    BONTA(1),
    BRAKMAR(2),
    MERCENARY(3);

    private final int id;

    Alignment(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }

    public static Optional<Alignment> fromId(int id) {
        return Arrays.stream(values()).filter(alignment -> alignment.id == id).findFirst();
    }

    /** Bonta et Brâkmar se disputent les prismes et leurs zones ; ni les neutres, ni les mercenaires. */
    public boolean isCity() {
        return this == BONTA || this == BRAKMAR;
    }

    /** La cité ennemie ; vide pour qui n'est d'aucune cité. */
    public Optional<Alignment> enemyCity() {
        return switch (this) {
            case BONTA -> Optional.of(BRAKMAR);
            case BRAKMAR -> Optional.of(BONTA);
            case NEUTRAL, MERCENARY -> Optional.empty();
        };
    }

    /** Bonta, Brâkmar et les mercenaires ont des grades et des ailes ; pas les neutres. */
    public boolean hasGrades() {
        return this != NEUTRAL;
    }

    /** Qui il peut agresser, comme le client l'autorise : un neutre n'agresse personne, un mercenaire tout le monde. */
    public boolean canAttack(Alignment other) {
        return switch (this) {
            case NEUTRAL -> false;
            case BONTA, BRAKMAR -> this != other;
            case MERCENARY -> true;
        };
    }

    /** À qui il peut prêter main-forte dans une agression, comme le client l'autorise. */
    public boolean canHelp(Alignment leader) {
        return this == MERCENARY || leader == this || leader == NEUTRAL || leader == MERCENARY && this != NEUTRAL;
    }
}
