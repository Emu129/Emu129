package fr.emu129.domain.character;

import java.util.Arrays;
import java.util.Optional;

/** Les 12 classes jouables de la 1.29, avec l'identifiant utilisé par le client. */
public enum Breed {
    FECA(1),
    OSAMODAS(2),
    ENUTROF(3),
    SRAM(4),
    XELOR(5),
    ECAFLIP(6),
    ENIRIPSA(7),
    IOP(8),
    CRA(9),
    SADIDA(10),
    SACRIER(11),
    PANDAWA(12);

    private final int id;

    Breed(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }

    /** Apparence par défaut côté client : classe × 10 + genre. */
    public int skinFor(Gender gender) {
        return id * 10 + gender.id();
    }

    /** « Invocation de Dopeul » : le sort que le temple de la classe apprend contre un doploon, propre à chaque classe. */
    public int doppleSpellId() {
        return 1900 + id;
    }

    public static Optional<Breed> fromId(int id) {
        return Arrays.stream(values()).filter(breed -> breed.id == id).findFirst();
    }
}
