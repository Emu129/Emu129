package fr.emu129.domain.npc;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.MapPosition;

/**
 * Réponse qui fait passer le joueur ailleurs depuis une carte précise : entrée ou sortie de donjon. Elle n'est
 * proposée qu'au joueur qui a de quoi payer le passage. La même réponse, « Utiliser le trousseau de clefs », mène
 * ainsi à des donjons différents selon le gardien.
 *
 * @param toll  comment la clef est demandée
 * @param key   modèle de la clef ; vide pour un passage libre
 * @param items autres objets à avoir sur soi
 */
public record DialogPassage(int answerId, Toll toll, OptionalInt key, List<RequiredItem> items,
                            MapPosition destination) {

    public DialogPassage {
        Objects.requireNonNull(toll, "toll");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(destination, "destination");
        items = List.copyOf(items);
        if (key.isPresent() == (toll == Toll.FREE)) {
            throw new IllegalArgumentException("A key goes with a toll: answer " + answerId);
        }
    }

    /** Comment le gardien demande la clef. */
    public enum Toll {
        /** Aucune clef. */
        FREE,
        /** La clef elle-même, que le gardien garde. */
        KEY,
        /** La clef du trousseau, qui n'y revient que le lendemain. */
        KEYRING,
        /** La clef du trousseau ou, à défaut, la clef elle-même. */
        KEYRING_OR_KEY,
        /** L'une ou l'autre, seulement montrée : le gardien ne la prend pas. */
        SHOWN
    }

    /**
     * @param consumed  faux si le gardien se contente de voir l'objet
     * @param fromLevel niveau à partir duquel il est demandé au joueur
     */
    public record RequiredItem(int templateId, int quantity, boolean consumed, int fromLevel) {

        public RequiredItem(int templateId, int quantity, boolean consumed) {
            this(templateId, quantity, consumed, 1);
        }

        public RequiredItem {
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be positive: " + quantity);
            }
        }
    }
}
