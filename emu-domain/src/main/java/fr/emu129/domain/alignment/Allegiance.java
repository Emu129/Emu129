package fr.emu129.domain.alignment;

import java.util.Objects;

/**
 * Ce qui lie un personnage à son camp.
 *
 * @param level          niveau d'alignement, gagné par les quêtes de sa cité (0 pour un neutre)
 * @param honour         points d'honneur, qui font son grade
 * @param disgrace       points de déshonneur, gagnés en attaquant un neutre, qui ferment des services
 * @param wingsShown     ses ailes sont visibles : son grade compte et ses combats rapportent de l'honneur
 * @param specialization sa place dans sa cité, telle que le client la numérote (0 pour un neutre)
 */
public record Allegiance(Alignment alignment, int level, int honour, int disgrace, boolean wingsShown,
                         int specialization) {

    public static final Allegiance NEUTRAL = new Allegiance(Alignment.NEUTRAL, 0, 0, 0, false, 0);

    public static final int MAX_LEVEL = 100;

    /** Grade qui ouvre le canal d'alignement. */
    private static final int CHANNEL_GRADE = 3;
    /** Les ailes se rangent au prix de cette part de l'honneur. */
    private static final int WINGS_LOSS_PERCENT = 5;

    public Allegiance {
        Objects.requireNonNull(alignment, "alignment");
        if (level < 0 || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Alignment level out of range: " + level);
        }
        if (honour < 0 || honour > HonourGrades.MAX_HONOUR) {
            throw new IllegalArgumentException("Honour out of range: " + honour);
        }
        if (disgrace < 0 || disgrace > HonourGrades.MAX_DISGRACE) {
            throw new IllegalArgumentException("Disgrace out of range: " + disgrace);
        }
    }

    /** Il rejoint un camp : il y repart de zéro, ailes déployées. Redevenir neutre lui fait tout perdre. */
    public static Allegiance joining(Alignment alignment) {
        return alignment == Alignment.NEUTRAL ? NEUTRAL : new Allegiance(alignment, 1, 0, 0, true,
                Specialization.recruitOf(alignment));
    }

    /** Grade, de 1 à 10 ; 0 pour un neutre. */
    public int grade() {
        return alignment.hasGrades() ? HonourGrades.gradeOf(honour) : 0;
    }

    /** Grade que les autres voient : 0 tant que ses ailes sont rangées. */
    public int shownGrade() {
        return wingsShown ? grade() : 0;
    }

    /** Le canal d'alignement s'ouvre au troisième grade, ailes déployées, ou à qui est entré dans un ordre. */
    public boolean mayUseAlignmentChannel() {
        return !Sanction.ALIGNMENT_CHANNEL.appliesTo(this)
                && (shownGrade() >= CHANNEL_GRADE || Specialization.of(specialization).order().isPresent());
    }

    public boolean isDisgraced() {
        return disgrace > 0;
    }

    /** Honneur que lui coûterait de ranger ses ailes. */
    public int wingsLoss() {
        return honour * WINGS_LOSS_PERCENT / 100;
    }

    public Allegiance showingWings() {
        return wingsShown || !alignment.hasGrades() ? this
                : new Allegiance(alignment, level, honour, disgrace, true, specialization);
    }

    /** Ailes rangées, au prix d'une part de l'honneur. */
    public Allegiance hidingWings() {
        return wingsShown ? new Allegiance(alignment, level, honour - wingsLoss(), disgrace, false, specialization)
                : this;
    }

    /** Honneur en plus ou en moins, sans sortir des bornes ; un neutre n'en a pas. */
    public Allegiance gainingHonour(int points) {
        return alignment.hasGrades() ? new Allegiance(alignment, level,
                (int) Math.clamp((long) honour + points, 0, HonourGrades.MAX_HONOUR), disgrace, wingsShown,
                specialization) : this;
    }

    /** Déshonneur en plus ou en moins, sans sortir des bornes ; un neutre n'en a pas. */
    public Allegiance gainingDisgrace(int points) {
        return alignment.hasGrades() ? new Allegiance(alignment, level, honour,
                (int) Math.clamp((long) disgrace + points, 0, HonourGrades.MAX_DISGRACE), wingsShown,
                specialization) : this;
    }

    /** Porte son niveau d'alignement à celui-ci s'il est plus bas ; un neutre n'en a pas. */
    public Allegiance reachingLevel(int newLevel) {
        return alignment.hasGrades() && newLevel > level
                ? new Allegiance(alignment, Math.min(newLevel, MAX_LEVEL), honour, disgrace, wingsShown,
                specialization) : this;
    }

    /** Quitte son ordre : il redevient une simple recrue de sa cité, sans rien perdre de son niveau. */
    public Allegiance leavingOrder() {
        return specializing(Specialization.recruitOf(alignment));
    }

    /** Change de place dans sa cité : entre dans un ordre, ou y monte d'un rang. */
    public Allegiance specializing(int newSpecialization) {
        return alignment.hasGrades()
                ? new Allegiance(alignment, level, honour, disgrace, wingsShown, newSpecialization) : this;
    }
}
