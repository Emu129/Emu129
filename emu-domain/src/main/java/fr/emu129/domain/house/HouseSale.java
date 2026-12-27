package fr.emu129.domain.house;

import java.util.Objects;

/** Une vente conclue, à apprendre à celui qui n'est plus propriétaire. */
public record HouseSale(long price, String buyerName) {

    public HouseSale {
        Objects.requireNonNull(buyerName, "buyerName");
    }
}
