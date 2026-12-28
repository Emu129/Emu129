package fr.emu129.domain.house;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.guild.GuildId;

class OwnedHouseTest {

    private static final AccountId OWNER = new AccountId(1);
    private static final Optional<GuildId> GUILD = Optional.of(new GuildId(10));
    private static final Optional<GuildId> OTHER_GUILD = Optional.of(new GuildId(11));
    private static final Optional<GuildId> NO_GUILD = Optional.empty();
    private static final AccessCode CODE = new AccessCode("1234");
    private static final OwnedHouse BOUGHT = OwnedHouse.boughtBy(OWNER, 42);

    private static OwnedHouse sharedWith(HouseRight... rights) {
        int mask = 0;
        for (HouseRight right : rights) {
            mask |= right.bit();
        }
        return BOUGHT.withShare(Optional.of(new GuildShare(GUILD.get(), HouseRights.granted(mask))));
    }

    @Test
    void aHouseJustBoughtIsNeitherForSaleNorLockedNorShared() {
        assertThat(BOUGHT).isEqualTo(new OwnedHouse(42, OWNER, 0, AccessCode.NONE, Optional.empty()));
        assertThat(BOUGHT.forSale()).isFalse();
        assertThat(BOUGHT.doorFor(NO_GUILD)).isEqualTo(HouseAccess.OPEN);
        assertThat(BOUGHT.isSharedWith(GUILD)).isFalse();
    }

    @Test
    void aSalePriceBetweenOneKamaAndTheMaximumPutsItOnSale() {
        assertThat(BOUGHT.withSalePrice(1).forSale()).isTrue();
        assertThat(BOUGHT.withSalePrice(OwnedHouse.MAX_SALE_PRICE).salePrice()).isEqualTo(1_000_000_000L);
        assertThat(BOUGHT.withSalePrice(500).withSalePrice(0).forSale()).isFalse();
    }

    @Test
    void aNegativeOrOversizedSalePriceIsRefused() {
        assertThatThrownBy(() -> BOUGHT.withSalePrice(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BOUGHT.withSalePrice(OwnedHouse.MAX_SALE_PRICE + 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void changingOnePartKeepsTheOthers() {
        OwnedHouse house = sharedWith(HouseRight.REST).withSalePrice(500).withCode(CODE);

        assertThat(house.houseId()).isEqualTo(42);
        assertThat(house.owner()).isEqualTo(OWNER);
        assertThat(house.salePrice()).isEqualTo(500);
        assertThat(house.code()).isEqualTo(CODE);
        assertThat(house.allows(HouseRight.REST)).isTrue();
        assertThat(house.withSalePrice(600).code()).isEqualTo(CODE);
        assertThat(house.withSalePrice(600).allows(HouseRight.REST)).isTrue();
        assertThat(house.withShare(Optional.empty()).salePrice()).isEqualTo(500);
        assertThat(house.withShare(Optional.empty()).code()).isEqualTo(CODE);
    }

    @Test
    void itIsSharedWithItsGuildOnly() {
        OwnedHouse house = sharedWith();

        assertThat(house.isSharedWith(GUILD)).isTrue();
        assertThat(house.isSharedWith(OTHER_GUILD)).isFalse();
        assertThat(house.isSharedWith(NO_GUILD)).isFalse();
    }

    @Test
    void aRightIsAllowedOnlyWhenTheShareGrantsIt() {
        assertThat(BOUGHT.allows(HouseRight.TELEPORT)).isFalse();
        assertThat(sharedWith(HouseRight.REST).allows(HouseRight.TELEPORT)).isFalse();
        assertThat(sharedWith(HouseRight.TELEPORT).allows(HouseRight.TELEPORT)).isTrue();
    }

    @Test
    void aLockedDoorStaysLockedWithoutAnyRight() {
        OwnedHouse house = sharedWith().withCode(CODE);

        assertThat(house.doorFor(GUILD)).isEqualTo(HouseAccess.LOCKED);
        assertThat(house.doorFor(OTHER_GUILD)).isEqualTo(HouseAccess.LOCKED);
        assertThat(house.withCode(AccessCode.NONE).doorFor(OTHER_GUILD)).isEqualTo(HouseAccess.OPEN);
    }

    @Test
    void guildmatesEnterWithoutTheCodeWhenTheShareSaysSo() {
        OwnedHouse house = sharedWith(HouseRight.ENTER_WITHOUT_CODE).withCode(CODE);

        assertThat(house.doorFor(GUILD)).isEqualTo(HouseAccess.OPEN);
        assertThat(house.doorFor(OTHER_GUILD)).isEqualTo(HouseAccess.LOCKED);
        assertThat(house.doorFor(NO_GUILD)).isEqualTo(HouseAccess.LOCKED);
    }

    @Test
    void othersAreKeptOutWhenTheShareSaysSoButNotGuildmates() {
        OwnedHouse house = sharedWith(HouseRight.OTHERS_KEPT_OUT);

        assertThat(house.doorFor(OTHER_GUILD)).isEqualTo(HouseAccess.FORBIDDEN);
        assertThat(house.doorFor(NO_GUILD)).isEqualTo(HouseAccess.FORBIDDEN);
        assertThat(house.doorFor(GUILD)).isEqualTo(HouseAccess.OPEN);
        assertThat(house.withCode(CODE).doorFor(GUILD)).isEqualTo(HouseAccess.LOCKED);
    }

    @Test
    void chestsFollowTheirOwnRightsAndTheirOwnCode() {
        OwnedHouse open = sharedWith(HouseRight.OPEN_CHESTS_WITHOUT_CODE);
        OwnedHouse closed = sharedWith(HouseRight.CHESTS_CLOSED_TO_OTHERS);

        assertThat(open.chestFor(GUILD, CODE)).isEqualTo(HouseAccess.OPEN);
        assertThat(open.chestFor(OTHER_GUILD, CODE)).isEqualTo(HouseAccess.LOCKED);
        assertThat(open.chestFor(OTHER_GUILD, AccessCode.NONE)).isEqualTo(HouseAccess.OPEN);
        assertThat(closed.chestFor(OTHER_GUILD, AccessCode.NONE)).isEqualTo(HouseAccess.FORBIDDEN);
        assertThat(closed.chestFor(GUILD, CODE)).isEqualTo(HouseAccess.LOCKED);
        // Les droits de la porte ne valent pas pour les coffres, et inversement.
        assertThat(sharedWith(HouseRight.ENTER_WITHOUT_CODE).chestFor(GUILD, CODE)).isEqualTo(HouseAccess.LOCKED);
        assertThat(open.withCode(CODE).doorFor(GUILD)).isEqualTo(HouseAccess.LOCKED);
        assertThat(closed.doorFor(OTHER_GUILD)).isEqualTo(HouseAccess.OPEN);
    }

    @Test
    void theEmblemShowsToTheGuildOrToOthersAccordingToTheShare() {
        OwnedHouse forGuild = sharedWith(HouseRight.EMBLEM_FOR_GUILD);
        OwnedHouse forOthers = sharedWith(HouseRight.EMBLEM_FOR_OTHERS);

        assertThat(forGuild.showsEmblemTo(GUILD)).isTrue();
        assertThat(forGuild.showsEmblemTo(OTHER_GUILD)).isFalse();
        assertThat(forOthers.showsEmblemTo(OTHER_GUILD)).isTrue();
        assertThat(forOthers.showsEmblemTo(NO_GUILD)).isTrue();
        assertThat(forOthers.showsEmblemTo(GUILD)).isFalse();
        assertThat(BOUGHT.showsEmblemTo(GUILD)).isFalse();
    }
}
