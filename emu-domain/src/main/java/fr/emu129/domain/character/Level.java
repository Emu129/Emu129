package fr.emu129.domain.character;

public record Level(int value) {

    public static final int MIN = 1;
    public static final int MAX = 200;

    public Level {
        if (value < MIN || value > MAX) {
            throw new IllegalArgumentException("Level out of range: " + value);
        }
    }
}
