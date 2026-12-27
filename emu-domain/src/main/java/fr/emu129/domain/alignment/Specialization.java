package fr.emu129.domain.alignment;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/**
 * Une spécialisation d'alignement telle que le client la numérote : simple recrue, ou l'un des cinq rangs d'un ordre.
 *
 * @param id   numéro pour le client
 * @param rank 1 à 5 dans un ordre, 0 pour une recrue
 */
public record Specialization(int id, Optional<Order> order, int rank) {

    /** Rangs d'un ordre, et niveau d'alignement que chacun demande de plus que le précédent. */
    public static final int RANKS = 5;
    private static final int LEVELS_PER_RANK = 20;
    private static final int BONTA_RECRUIT = 1;
    private static final int BRAKMAR_RECRUIT = 18;
    private static final int MERCENARY_RECRUIT = 34;

    /** Les ordres de chaque camp. Leurs rangs portent cinq numéros qui se suivent. */
    public enum Order {
        VALIANT_HEART(2, Alignment.BONTA, 2, Set.of(Feat.WEAKENING, Feat.GUARD)),
        SAVING_SPIRIT(3, Alignment.BONTA, 7, Set.of(Feat.POTION_LORE)),
        ATTENTIVE_EYE(4, Alignment.BONTA, 13, Set.of(Feat.CAMOUFLAGE)),
        BLEEDING_HEART(6, Alignment.BRAKMAR, 19, Set.of(Feat.WEAKENING, Feat.GUARD)),
        SICKLY_SPIRIT(7, Alignment.BRAKMAR, 24, Set.of(Feat.POTION_LORE)),
        PUTRID_EYE(8, Alignment.BRAKMAR, 29, Set.of(Feat.CAMOUFLAGE)),
        SERIANE_KERM(9, Alignment.MERCENARY, 36, Set.of());

        private final int clientId;
        private final Alignment alignment;
        private final int firstId;
        private final Set<Feat> feats;

        Order(int clientId, Alignment alignment, int firstId, Set<Feat> feats) {
            this.clientId = clientId;
            this.alignment = alignment;
            this.firstId = firstId;
            this.feats = feats;
        }

        /** Numéro de l'ordre dans les textes du client. */
        public int clientId() {
            return clientId;
        }

        public Alignment alignment() {
            return alignment;
        }

        /** Numéro du client pour ce rang, de 1 à 5. */
        public int idOfRank(int rank) {
            return firstId + rank - 1;
        }

        private boolean contains(int id) {
            return id >= firstId && id < firstId + RANKS;
        }
    }

    /** Celle d'une recrue de ce camp ; 0 pour un neutre. */
    public static int recruitOf(Alignment alignment) {
        return switch (alignment) {
            case NEUTRAL -> 0;
            case BONTA -> BONTA_RECRUIT;
            case BRAKMAR -> BRAKMAR_RECRUIT;
            case MERCENARY -> MERCENARY_RECRUIT;
        };
    }

    public static Specialization of(int id) {
        return Arrays.stream(Order.values()).filter(order -> order.contains(id)).findFirst()
                .map(order -> new Specialization(id, Optional.of(order), id - order.firstId + 1))
                .orElse(new Specialization(id, Optional.empty(), 0));
    }

    /** Niveau de ce don, de 1 à 5 ; 0 s'il ne l'enseigne pas. */
    public int featLevel(Feat feat) {
        return order.filter(found -> found.feats.contains(feat)).isPresent() ? rank : 0;
    }

    /** Niveau d'alignement à partir duquel elle s'obtient. */
    public int requiredLevel() {
        return rank * LEVELS_PER_RANK;
    }
}
