package fr.emu129.domain.mount;

import java.util.Objects;

/** Un enclos vendu, à apprendre au meneur de la guilde qui ne l'a plus. */
public record ParkSale(long price, String buyingGuildName) {

    public ParkSale {
        Objects.requireNonNull(buyingGuildName, "buyingGuildName");
    }
}
