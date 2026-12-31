package fr.emu129.application.port.in.shop;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Un service de la boutique sur un personnage. */
public enum CharacterService {

    NAME("Changement de nom", true, false, false),
    GENDER("Changement de sexe", false, true, false),
    COLORS("Changement de couleurs", false, false, true),
    /** Les trois d'un coup. */
    NEW_LIFE("Pack Nouvelle vie", true, true, true),
    BREED("Changement de classe", false, false, false);

    private final String label;
    private final boolean renames;
    private final boolean switchesGender;
    private final boolean recolors;

    CharacterService(String label, boolean renames, boolean switchesGender, boolean recolors) {
        this.label = label;
        this.renames = renames;
        this.switchesGender = switchesGender;
        this.recolors = recolors;
    }

    public String label() {
        return label;
    }

    public boolean renames() {
        return renames;
    }

    public boolean switchesGender() {
        return switchesGender;
    }

    public boolean recolors() {
        return recolors;
    }

    public boolean changesBreed() {
        return this == BREED;
    }

    /** Dans les adresses de l'API : « new-life ». */
    public String id() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Optional<CharacterService> of(String id) {
        return Arrays.stream(values()).filter(service -> service.id().equals(id)).findFirst();
    }
}
