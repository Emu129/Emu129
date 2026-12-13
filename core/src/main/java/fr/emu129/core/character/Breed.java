package fr.emu129.core.character;

import java.util.Arrays;
import java.util.Optional;

/** Les 12 classes jouables de la 1.29, avec l'identifiant utilisé par le client. */
public enum Breed {
    FECA(1, "Féca"),
    OSAMODAS(2, "Osamodas"),
    ENUTROF(3, "Enutrof"),
    SRAM(4, "Sram"),
    XELOR(5, "Xélor"),
    ECAFLIP(6, "Écaflip"),
    ENIRIPSA(7, "Eniripsa"),
    IOP(8, "Iop"),
    CRA(9, "Crâ"),
    SADIDA(10, "Sadida"),
    SACRIEUR(11, "Sacrieur"),
    PANDAWA(12, "Pandawa");

    private final int id;
    private final String displayName;

    Breed(int id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public int id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    /** Apparence par défaut côté client : classe × 10 + sexe (0 mâle, 1 femelle). */
    public int defaultGfx(int sex) {
        return id * 10 + sex;
    }

    public static Optional<Breed> fromId(int id) {
        return Arrays.stream(values()).filter(b -> b.id == id).findFirst();
    }
}
