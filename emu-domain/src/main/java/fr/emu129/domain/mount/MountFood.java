package fr.emu129.domain.mount;

import java.util.Set;

import fr.emu129.domain.item.ItemTemplate;

/** Ce que mangent les dragodindes : les objets marqués « rf » dans les fichiers lang de Dofus Retro. */
public final class MountFood {

    /** Énergie que redonne un aliment. */
    public static final int ENERGY = 10;

    /** Poissons et viandes, avec leurs versions vidées et conservées. */
    private static final Set<Integer> TYPES = Set.of(41, 62, 63, 64);
    /** Feuille et fleur de kaliptus. */
    private static final Set<Integer> TEMPLATES = Set.of(7903, 7904);

    private MountFood() {
    }

    public static boolean accepts(ItemTemplate template) {
        return TYPES.contains(template.typeId()) || TEMPLATES.contains(template.id());
    }

    /** Aliments qu'il lui faut, au plus, pour retrouver toute son énergie. */
    public static int neededBy(Mount mount) {
        return Math.ceilDiv(mount.maxEnergy() - mount.gauges().energy(), mount.mealEnergy(ENERGY));
    }
}
