package fr.emu129.protocol.incoming;

import java.util.Optional;
import java.util.OptionalInt;

/** Lecture de nombres sans exception : un client peut envoyer n'importe quoi. */
final class Numbers {

    private Numbers() {
    }

    static Optional<Integer> parseInt(String raw) {
        OptionalInt value = parseIntStrict(raw);
        return value.isPresent() ? Optional.of(value.getAsInt()) : Optional.empty();
    }

    static OptionalInt parseIntStrict(String raw) {
        try {
            return OptionalInt.of(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException invalid) {
            return OptionalInt.empty();
        }
    }

    static Optional<Long> parseLong(String raw) {
        try {
            return Optional.of(Long.parseLong(raw.trim()));
        } catch (NumberFormatException invalid) {
            return Optional.empty();
        }
    }
}
