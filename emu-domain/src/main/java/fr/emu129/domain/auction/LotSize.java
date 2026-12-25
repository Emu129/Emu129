package fr.emu129.domain.auction;

import java.util.Arrays;
import java.util.Optional;

/** Tailles de lot qu'un hôtel de vente accepte, dans l'ordre du client. */
public enum LotSize {

    ONE(1), TEN(10), HUNDRED(100);

    private final int quantity;

    LotSize(int quantity) {
        this.quantity = quantity;
    }

    public int quantity() {
        return quantity;
    }

    /** @param rank numéro donné par le client : 1, 2 ou 3 */
    public static Optional<LotSize> ofRank(int rank) {
        return rank >= 1 && rank <= values().length ? Optional.of(values()[rank - 1]) : Optional.empty();
    }

    public static LotSize ofQuantity(int quantity) {
        return Arrays.stream(values()).filter(size -> size.quantity == quantity).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No lot of " + quantity));
    }
}
