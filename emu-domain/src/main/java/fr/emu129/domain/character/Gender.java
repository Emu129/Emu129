package fr.emu129.domain.character;

import java.util.Arrays;
import java.util.Optional;

public enum Gender {
    MALE(0),
    FEMALE(1);

    private final int id;

    Gender(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }

    public static Optional<Gender> fromId(int id) {
        return Arrays.stream(values()).filter(gender -> gender.id == id).findFirst();
    }
}
