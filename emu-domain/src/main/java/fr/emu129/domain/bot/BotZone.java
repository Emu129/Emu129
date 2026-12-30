package fr.emu129.domain.bot;

import java.util.Objects;

/**
 * Une région où des bots peuvent vivre. Ils y arrivent par ses zaaps, et n'en sortent pas à pied.
 */
public enum BotZone {

    INCARNAM(45, "Incarnam"),
    ASTRUB(18, "Astrub"),
    AMAKNA(0, "Amakna"),
    BONTA(7, "Bonta"),
    BRAKMAR(11, "Brâkmar"),
    CANIA(8, "Plaine de Cania"),
    SIDIMOTE(12, "Lande de Sidimote"),
    PANDALA(19, "Pandala"),
    KOALAK(28, "Montagne des Koalaks"),
    OTOMAI(46, "Île d'Otomaï");

    /** Personne ne reste à Incarnam passé ce niveau. */
    private static final int LAST_BEGINNER_LEVEL = 25;

    private final int areaId;
    private final String label;

    BotZone(int areaId, String label) {
        this.areaId = areaId;
        this.label = Objects.requireNonNull(label, "label");
    }

    /** Sa zone dans la base monde. */
    public int areaId() {
        return areaId;
    }

    public String label() {
        return label;
    }

    /** Le plus haut niveau qu'on y croise. */
    public int highestLevel(int wanted) {
        return this == INCARNAM ? Math.min(wanted, LAST_BEGINNER_LEVEL) : wanted;
    }
}
