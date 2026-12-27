package fr.emu129.domain.mount;

import java.util.Objects;

import fr.emu129.domain.guild.GuildId;

/**
 * L'enclos d'une guilde : son meneur l'achète et le vend, ses membres s'en servent selon leurs droits.
 *
 * @param salePrice prix demandé ; 0 s'il n'est pas à vendre
 */
public record OwnedPark(int mapId, GuildId guildId, long salePrice) {

    /** Au-delà, un acheteur ne pourrait pas en réunir le prix. */
    public static final long MAX_SALE_PRICE = 1_000_000_000L;

    public OwnedPark {
        Objects.requireNonNull(guildId, "guildId");
        if (salePrice < 0 || salePrice > MAX_SALE_PRICE) {
            throw new IllegalArgumentException("Invalid sale price " + salePrice);
        }
    }

    public OwnedPark withSalePrice(long price) {
        return new OwnedPark(mapId, guildId, price);
    }
}
