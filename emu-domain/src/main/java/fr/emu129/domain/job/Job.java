package fr.emu129.domain.job;

import java.util.Objects;
import java.util.OptionalInt;

/**
 * Un métier du client 1.29.1 (fichier lang « jobs »).
 *
 * @param baseJobId pour une spécialisation (forgemage, sculptemage, cordomage…), le métier qu'elle prolonge
 */
public record Job(int id, String name, OptionalInt baseJobId) {

    public Job {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(baseJobId, "baseJobId");
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid job id: " + id);
        }
    }

    /** Un métier de base. */
    public Job(int id, String name) {
        this(id, name, OptionalInt.empty());
    }

    public boolean isSpecialization() {
        return baseJobId.isPresent();
    }
}
