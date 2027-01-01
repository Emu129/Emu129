package fr.emu129.domain.bot;

import java.util.List;
import java.util.Objects;

/**
 * Une région où des bots peuvent vivre. Ils y arrivent par ses zaaps ou par les cartes qui en gardent l'entrée, et n'en
 * sortent pas à pied.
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
    OTOMAI(46, "Île d'Otomaï", 35, 200),
    ABRAKNYDES(6, "Forêt des Abraknydes", 8, 75, 2130, 2185),
    CEMETERY(25, "Champ du repos", 8, 60, 7834, 7839),
    MOON(2, "Île de Moon", 10, 55),
    WABBITS(1, "Île des Wabbits", 9, 45, 771, 808, 814, 849),
    MINOTOROR(30, "Île du Minotoror", 20, 75, 9536),
    NOWEL(42, "Île de Nowel", 15, 120, 9901),
    AKWADALA(20, "Pandala : Akwadala", 20, 45),
    TERRDALA(21, "Pandala : Terrdala", 20, 100),
    AERDALA(23, "Pandala : Aerdala", 20, 90),
    FEUDALA(22, "Pandala : Feudala", 50, 170),
    ZOTHS(47, "Village des Zoths", 80, 200);

    private final int areaId;
    private final String label;
    private final int from;
    private final int to;
    private final List<Integer> gates;

    /**
     * Les niveaux viennent de ceux des monstres qu'on y croise.
     *
     * @param gates cartes par où l'on y entre sans zaap
     */
    BotZone(int areaId, String label, int from, int to, Integer... gates) {
        this.areaId = areaId;
        this.label = Objects.requireNonNull(label, "label");
        this.from = from;
        this.to = to;
        this.gates = List.of(gates);
    }

    /** Sa zone dans la base monde. */
    public int areaId() {
        return areaId;
    }

    public String label() {
        return label;
    }

    /** Les cartes par où l'on y entre à pied ou par bateau, en plus de ses zaaps. */
    public List<Integer> gates() {
        return gates;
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
