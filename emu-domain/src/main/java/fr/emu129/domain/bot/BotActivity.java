package fr.emu129.domain.bot;

import java.util.Objects;

/** Ce qu'un bot vient faire en jeu, le temps de sa présence. */
public enum BotActivity {

    /** Se promener de carte en carte. */
    STROLL("Flâner"),
    /** Traîner près des lieux fréquentés, et y parler. */
    CHAT("Discuter"),
    /** Chercher des monstres à sa taille. */
    FIGHT("Combattre"),
    /** Récolter ce que son métier lui permet. */
    JOB("Métier"),
    /** Tenir un étal. */
    MERCHANT("Marchand");

    private final String label;

    BotActivity(String label) {
        this.label = Objects.requireNonNull(label, "label");
    }

    public String label() {
        return label;
    }
}
