package fr.emu129.domain.world;

/**
 * Prix d'un trajet en zaap, selon la distance à vol d'oiseau entre les deux cartes.
 *
 * @param kamasPerMap prix d'une carte de distance ; 0 pour des trajets gratuits
 */
public record ZaapFares(int kamasPerMap) {

    public static final ZaapFares FREE = new ZaapFares(0);

    /** Super-zone d'Incarnam, où voyagent les débutants : le quart du prix. */
    private static final String BEGINNER_SUPER_AREA = "Zone de départ";
    private static final int BEGINNER_DIVISOR = 4;

    public ZaapFares {
        if (kamasPerMap < 0) {
            throw new IllegalArgumentException("A fare cannot be negative");
        }
    }

    public int between(MapPlace from, MapPlace to) {
        MapCoordinates start = from.map().coordinates();
        MapCoordinates end = to.map().coordinates();
        double fare = kamasPerMap * Math.hypot(end.x() - start.x(), end.y() - start.y());
        return (int) (from.superArea().equals(BEGINNER_SUPER_AREA) ? fare / BEGINNER_DIVISOR : fare);
    }
}
