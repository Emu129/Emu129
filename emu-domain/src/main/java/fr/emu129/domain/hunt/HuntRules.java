package fr.emu129.domain.hunt;

import java.util.Map;
import java.util.TreeMap;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;

/** Qui chasse qui, et ce que rapporte une traque. */
public final class HuntRules {

    public static final int MIN_LEVEL = 50;
    /** Écart de niveau au plus entre le chasseur et sa cible. */
    public static final int LEVEL_GAP = 20;
    public static final int HUNTER_PEVETONS = 2;
    public static final int TARGET_PEVETONS = 1;
    public static final long HUNTER_KAMAS = 2_000;

    /** Expérience d'une traque réussie, à partir de chaque niveau. */
    private static final TreeMap<Integer, Long> EXPERIENCE = new TreeMap<>(Map.ofEntries(
            Map.entry(50, 97_500L), Map.entry(60, 135_000L), Map.entry(70, 180_000L), Map.entry(80, 240_000L),
            Map.entry(90, 315_000L), Map.entry(100, 405_000L), Map.entry(110, 525_000L), Map.entry(120, 660_000L),
            Map.entry(130, 810_000L), Map.entry(140, 975_000L), Map.entry(150, 1_140_000L),
            Map.entry(155, 1_320_000L), Map.entry(160, 1_500_000L), Map.entry(165, 1_695_000L),
            Map.entry(170, 1_950_000L), Map.entry(175, 2_250_000L), Map.entry(180, 2_550_000L),
            Map.entry(185, 3_000_000L), Map.entry(190, 3_750_000L), Map.entry(195, 4_500_000L)));

    private HuntRules() {
    }

    /** Les deux cités se livrent la chasse ; ni les neutres ni les mercenaires n'y prennent part. */
    public static boolean areEnemies(Alignment hunter, Alignment target) {
        return hunter == Alignment.BONTA && target == Alignment.BRAKMAR
                || hunter == Alignment.BRAKMAR && target == Alignment.BONTA;
    }

    /** Ce joueur peut-il chasser celui-là, ailes déployées tous les deux ? */
    public static boolean canHunt(int hunterLevel, Allegiance hunter, int targetLevel, Allegiance target) {
        return areEnemies(hunter.alignment(), target.alignment()) && hunter.wingsShown() && target.wingsShown()
                && hunterLevel >= MIN_LEVEL && targetLevel >= MIN_LEVEL
                && Math.abs(hunterLevel - targetLevel) <= LEVEL_GAP;
    }

    /** Un parchemin de recherche ne vise que l'autre cité ; celui d'un mercenaire, tout joueur qui a un camp. */
    public static boolean canSearchFor(Alignment searcher, Alignment target) {
        return areEnemies(searcher, target) || searcher == Alignment.MERCENARY && target != Alignment.NEUTRAL;
    }

    /** Expérience du chasseur qui bat sa cible. */
    public static long hunterExperience(int level) {
        Map.Entry<Integer, Long> step = EXPERIENCE.floorEntry(level);
        return step == null ? 0 : step.getValue();
    }

    /** Expérience de la cible qui bat son chasseur : la moitié. */
    public static long targetExperience(int level) {
        return hunterExperience(level) / 2;
    }
}
