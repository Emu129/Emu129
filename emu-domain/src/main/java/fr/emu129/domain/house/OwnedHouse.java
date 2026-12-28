package fr.emu129.domain.house;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.guild.GuildId;

/**
 * La maison d'un joueur : elle appartient à son compte, donc à tous ses personnages.
 *
 * @param salePrice prix demandé ; 0 si elle n'est pas à vendre
 * @param code      code de ses portes
 * @param share     la guilde avec qui elle est partagée
 */
public record OwnedHouse(int houseId, AccountId owner, long salePrice, AccessCode code, Optional<GuildShare> share) {

    /** Au-delà, un acheteur ne pourrait pas en réunir le prix. */
    public static final long MAX_SALE_PRICE = 1_000_000_000L;

    public OwnedHouse {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(share, "share");
        if (salePrice < 0 || salePrice > MAX_SALE_PRICE) {
            throw new IllegalArgumentException("Invalid sale price " + salePrice);
        }
    }

    /** Tout juste achetée : ni à vendre, ni verrouillée, ni partagée. */
    public static OwnedHouse boughtBy(AccountId buyer, int houseId) {
        return new OwnedHouse(houseId, buyer, 0, AccessCode.NONE, Optional.empty());
    }

    public boolean forSale() {
        return salePrice > 0;
    }

    public OwnedHouse withSalePrice(long price) {
        return new OwnedHouse(houseId, owner, price, code, share);
    }

    public OwnedHouse withCode(AccessCode changed) {
        return new OwnedHouse(houseId, owner, salePrice, changed, share);
    }

    public OwnedHouse withShare(Optional<GuildShare> changed) {
        return new OwnedHouse(houseId, owner, salePrice, code, changed);
    }

    /** Partagée avec cette guilde. */
    public boolean isSharedWith(Optional<GuildId> guild) {
        return share.isPresent() && guild.filter(share.get().guildId()::equals).isPresent();
    }

    public boolean allows(HouseRight right) {
        return share.filter(shared -> shared.rights().allows(right)).isPresent();
    }

    /** Ce que trouve à la porte un visiteur de cette guilde, qui n'est pas le propriétaire. */
    public HouseAccess doorFor(Optional<GuildId> guild) {
        return access(guild, HouseRight.ENTER_WITHOUT_CODE, HouseRight.OTHERS_KEPT_OUT, code);
    }

    /** Ce qu'il trouve devant un coffre qui a ce code. */
    public HouseAccess chestFor(Optional<GuildId> guild, AccessCode chestCode) {
        return access(guild, HouseRight.OPEN_CHESTS_WITHOUT_CODE, HouseRight.CHESTS_CLOSED_TO_OTHERS, chestCode);
    }

    private HouseAccess access(Optional<GuildId> guild, HouseRight opening, HouseRight closing, AccessCode lock) {
        boolean guildmate = isSharedWith(guild);
        if (guildmate && allows(opening)) {
            return HouseAccess.OPEN;
        }
        if (!guildmate && allows(closing)) {
            return HouseAccess.FORBIDDEN;
        }
        return lock.locks() ? HouseAccess.LOCKED : HouseAccess.OPEN;
    }

    /** Le blason se voit sur sa porte pour un passant de cette guilde. */
    public boolean showsEmblemTo(Optional<GuildId> guild) {
        return allows(isSharedWith(guild) ? HouseRight.EMBLEM_FOR_GUILD : HouseRight.EMBLEM_FOR_OTHERS);
    }
}
