package fr.emu129.domain.item;

import java.util.Map;
import java.util.OptionalInt;

/**
 * Hors-la-loi capturés et archimonstres évadés d'Otomaï : le prisonnier est un objet du sac, et marche derrière son
 * geôlier. Chacun a le dessin du monstre vaincu. La Phéro-Cape, elle, attire un tofu tant qu'elle est portée.
 */
public final class Followers {

    private static final Map<Integer, Integer> SPRITE_OF_TEMPLATE = Map.ofEntries(
            Map.entry(6870, 1246), // Padgref Demoël
            Map.entry(6871, 1247), // Frakacia Leukocytine
            Map.entry(6872, 50),   // Nervoes Brakdoun
            Map.entry(6873, 1243), // Qil Bil
            Map.entry(6874, 70),   // Brumen Tinctorias
            Map.entry(6875, 1249), // Fouduglen
            Map.entry(6876, 1245), // Ogivol Scarlarcin
            Map.entry(7350, 1228), // Aermyne 'Braco' Scalptaras
            Map.entry(7351, 1248), // Rok Gnorok
            Map.entry(7352, 1153), // Musha l'Oni
            Map.entry(7353, 1076), // Marzwel le Gobelin
            Map.entry(7354, 1264), // Zatoïshwan
            Map.entry(13348, 1733), // Ganos
            Map.entry(13662, 1362), // Wara l'Amer
            Map.entry(13663, 1293), // Fanjo le Pilote
            Map.entry(13664, 1153), // Onihylis le Destructeur
            Map.entry(13665, 1445), // Piradain le Pingre
            Map.entry(13666, 1026), // Dragsta le Détendu
            Map.entry(13667, 1409), // Serpistule le Purulent
            Map.entry(13668, 1481), // Rauligo le Sale
            Map.entry(13669, 1190)); // Chafmarcel le Fêtard

    /** « Quelqu'un vous suit ! » : qui suit celui qui porte cet objet. */
    private static final Map<Integer, Integer> SPRITE_WHEN_WORN = Map.of(10846, 1558); // Phéro-Cape : Tofu

    private Followers() {
    }

    public static boolean isFollower(int templateId) {
        return SPRITE_OF_TEMPLATE.containsKey(templateId);
    }

    /** Dessin du personnage que cet objet fait marcher derrière son porteur ; vide pour un objet ordinaire. */
    public static OptionalInt spriteOf(Item item) {
        int templateId = item.template().id();
        Integer sprite = item.isEquipped() ? SPRITE_WHEN_WORN.get(templateId) : SPRITE_OF_TEMPLATE.get(templateId);
        return sprite == null ? OptionalInt.empty() : OptionalInt.of(sprite);
    }
}
