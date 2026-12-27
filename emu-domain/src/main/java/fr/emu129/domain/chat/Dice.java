package fr.emu129.domain.chat;

import java.util.random.RandomGenerator;

/** Dés lancés dans la discussion : leur nombre et leur nombre de faces (« /roll 2d6 »). */
public record Dice(int count, int faces) {

    public static final int MIN_COUNT = 1;
    public static final int MAX_COUNT = 10;
    public static final int MIN_FACES = 2;
    public static final int MAX_FACES = 1000;

    public Dice {
        if (count < MIN_COUNT || count > MAX_COUNT || faces < MIN_FACES || faces > MAX_FACES) {
            throw new IllegalArgumentException("Invalid dice: " + count + "d" + faces);
        }
    }

    /** La somme des dés. */
    public int roll(RandomGenerator random) {
        int total = 0;
        for (int die = 0; die < count; die++) {
            total += random.nextInt(1, faces + 1);
        }
        return total;
    }
}
