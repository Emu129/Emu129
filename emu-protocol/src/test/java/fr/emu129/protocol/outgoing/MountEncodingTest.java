package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/** Les messages des dragodindes et des enclos, tels que les découpe le client 1.29. */
class MountEncodingTest {

    private static final MountResponse.MountView TORNADO = new MountResponse.MountView(12, 10, "Tornade", 1, 500, 400,
            900, 3, true, 545, new MountResponse.Gauges(100, 200, 1000, 300, 1200, -50, 60, 7),
            new MountResponse.Breeding(false, List.of(10, 0, 20), 0, true, false, 2),
            List.of(new ItemView.Effect(125, 30, 30), new ItemView.Effect(118, 15, 15)), List.of(3, 9));
    private static final String TORNADO_TEXT = "12:10:10,,20:3,9:Tornade:1:500,400,900:3:1:545:0:100,10000:200,1000"
            + ":300,1200:-50,-10000,10000:60,10000:-1:1:7d#1e#0#0,76#f#0#0:7,240:2,20:1:-1";
    private static final MountResponse.MountView WILD = new MountResponse.MountView(13, 10, "Sauvage", 0, 0, 0, 0, 1,
            false, 500, new MountResponse.Gauges(0, 0, 0, 0, 0, 0, 0, 0),
            new MountResponse.Breeding(true, List.of(), 5, false, true, 2), List.of(), List.of());
    private static final String WILD_TEXT = "13:10:::Sauvage:0:0,0,0:1:0:500:1:0,10000:0,0:0,0:0,-10000,10000:0,10000"
            + ":5:0::0,240:-1,20:1:-1";

    @Test
    void theSheetOfAMountListsItsGaugesItsAncestorsAndItsBonuses() {
        assertThat(new MountResponse.Description(TORNADO).encode()).isEqualTo("Rd" + TORNADO_TEXT);
    }

    @Test
    void aWildPregnantCastratedMountSaysSoOnItsSheet() {
        assertThat(new MountResponse.Description(WILD).encode()).isEqualTo("Rd" + WILD_TEXT);
    }

    @Test
    void theEquippedMountComesAndGoes() {
        assertThat(new MountResponse.Equipped(TORNADO).encode()).isEqualTo("Re+" + TORNADO_TEXT);
        assertThat(new MountResponse.Unequipped().encode()).isEqualTo("Re-");
        assertThat(new MountResponse.AlreadyEquipped().encode()).isEqualTo("ReE+");
        assertThat(new MountResponse.BagNotEmpty().encode()).isEqualTo("ReE-");
        assertThat(new MountResponse.RideRefused().encode()).isEqualTo("ReEr");
        assertThat(new MountResponse.RidingChanged(true).encode()).isEqualTo("Rr+");
        assertThat(new MountResponse.RidingChanged(false).encode()).isEqualTo("Rr-");
        assertThat(new MountResponse.Renamed("Eclair").encode()).isEqualTo("RnEclair");
    }

    @Test
    void theBagOfTheMountOpensAndWeighs() {
        assertThat(new MountResponse.BagOpened().encode()).isEqualTo("ECK15");
        assertThat(new MountResponse.LoadChanged(120, 545).encode()).isEqualTo("Ew120;545");
    }

    @Test
    void aParkShowsItsOwnerItsPriceAndTheGuildThatHoldsIt() {
        assertThat(new MountResponse.ParkShown(MountResponse.ParkShown.PUBLIC, 0, 5, 2, Optional.empty()).encode())
                .isEqualTo("Rp-1;0;5;2;;");
        assertThat(new MountResponse.ParkShown(7, 3_000_000, 8, 0,
                Optional.of(new GuildBadge("Les Bouftous", 9, 255, 36, 0))).encode())
                .isEqualTo("Rp7;3000000;8;0;Les Bouftous;9,73,10,0");
        assertThat(new MountResponse.ParkSaleOpened(8747, 3_000_000).encode()).isEqualTo("RD8747|3000000");
        assertThat(new MountResponse.ParkSaleClosed().encode()).isEqualTo("Rv");
    }

    @Test
    void theStableWindowListsTheStableTheParkAndTheCertificates() {
        assertThat(new MountResponse.ParkOpened(List.of(TORNADO, WILD), List.of(), List.of(WILD)).encode())
                .isEqualTo("ECK16|" + TORNADO_TEXT + ';' + WILD_TEXT + "~~" + WILD_TEXT);
        assertThat(new MountResponse.ParkOpened(List.of(), List.of(TORNADO), List.of()).encode())
                .isEqualTo("ECK16|~" + TORNADO_TEXT + '~');
        assertThat(new MountResponse.StorageCounts(3, 100, 2, 5, 1, 4, 6).encode()).isEqualTo("Rq3,100;2,5;1,4,6,0");
    }

    @Test
    void aMountArrivesInOrLeavesEachPlaceOfTheWindow() {
        assertThat(new MountResponse.Arrived(MountResponse.Place.CERTIFICATES, WILD).encode())
                .isEqualTo("Ef0+" + WILD_TEXT);
        assertThat(new MountResponse.Arrived(MountResponse.Place.STABLE, WILD).encode()).startsWith("Ef1+13:");
        assertThat(new MountResponse.Left(MountResponse.Place.PARK, 13).encode()).isEqualTo("Ef2-13");
        assertThat(new MountResponse.Left(MountResponse.Place.EQUIPPED, 13).encode()).isEqualTo("Ef3-13");
    }

    @Test
    void breedingObjectsAreLaidUsedAndRemoved() {
        assertThat(new MountResponse.LaidObjects(List.of(new MountResponse.LaidObjects.LaidObject(150, 7606, 900, 1000),
                new MountResponse.LaidObjects.LaidObject(151, 7607, 1, 2))).encode())
                .isEqualTo("GDO+150;7606;1;900;1000|151;7607;1;1;2");
        assertThat(new MountResponse.LaidObjectRemoved(150).encode()).isEqualTo("GDO-150");
        assertThat(new MountResponse.LaidObjectUsed(150).encode()).isEqualTo("GDE|150;4");
    }
}
