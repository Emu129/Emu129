package fr.emu129.domain.bot;

import java.util.Objects;

/**
 * Une région où des bots peuvent vivre. Ils y arrivent par ses zaaps, et n'en sortent pas à pied.
 */
public enum BotZone {

    INCARNAM(45, "Incarnam", 1, 15),
    ASTRUB(18, "Astrub", 1, 25),
    TAINELA(4, "Tainéla", 1, 25),
    AMAKNA(0, "Amakna", 8, 60),
    BONTA(7, "Bonta", 20, 100),
    BRAKMAR(11, "Brâkmar", 20, 100),
    CANIA(8, "Plaine de Cania", 15, 80),
    SIDIMOTE(12, "Lande de Sidimote", 10, 60),
    PANDALA(19, "Pandala", 20, 110),
    KOALAK(28, "Montagne des Koalaks", 25, 110),
    OTOMAI(46, "Île d'Otomaï", 35, 200);

    private final int areaId;
    private final String label;
    private final int from;
    private final int to;

    /** Les niveaux viennent de ceux des monstres qu'on y croise autour des zaaps. */
    BotZone(int areaId, String label, int from, int to) {
        this.areaId = areaId;
        this.label = Objects.requireNonNull(label, "label");
        this.from = from;
        this.to = to;
    }

    /** Sa zone dans la base monde. */
    public int areaId() {
        return areaId;
    }

    public String label() {
        return label;
    }

    /**
     * De combien de niveaux il en est loin : zéro s'il y est à sa place. On ne se bat qu'à son niveau, mais on flâne, on
     * vend et on récolte aussi là où tout est devenu facile ; seul Incarnam ne revoit pas ceux qui l'ont quitté.
     */
    public int distanceFrom(int level, boolean toFight) {
        boolean outgrown = level > to && (toFight || this == INCARNAM);
        return outgrown ? level - to : Math.max(0, from - level);
    }
}
