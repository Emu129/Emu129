package fr.emu129.domain.alignment;

/** Paliers d'honneur des dix grades, ceux que le client affiche sur la jauge de l'onglet Alignement. */
public final class HonourGrades {

    private static final int[] FLOORS = {0, 500, 1500, 3000, 5000, 7500, 10000, 12500, 15000, 17500};

    public static final int MAX_GRADE = FLOORS.length;
    public static final int MAX_HONOUR = 18000;
    public static final int MAX_DISGRACE = 500;

    private HonourGrades() {
    }

    public static int gradeOf(int honour) {
        int grade = 1;
        while (grade < MAX_GRADE && honour >= FLOORS[grade]) {
            grade++;
        }
        return grade;
    }

    /** Honneur auquel commence ce grade. */
    public static int floorOf(int grade) {
        return FLOORS[grade - 1];
    }

    /** Honneur auquel commence le grade suivant ; au dernier grade, l'honneur le plus haut possible. */
    public static int ceilingOf(int grade) {
        return grade >= MAX_GRADE ? MAX_HONOUR : FLOORS[grade];
    }
}
