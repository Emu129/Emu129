package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Les paquets de la conquête, tels que les lit le client 1.29. */
class ConquestEncodingTest {

    @Test
    void zonesTellTheirSide() {
        assertThat(new ConquestResponse.Zones(List.of(new ConquestResponse.Zones.Owner(43, 1),
                new ConquestResponse.Zones.Owner(53, 2))).encode()).isEqualTo("al|43;1|53;2");
        assertThat(new ConquestResponse.ZoneChanged(68, 1, false).encode()).isEqualTo("am68|1|0");
        assertThat(new ConquestResponse.ZoneChanged(68, ConquestResponse.ZoneChanged.PRISM_DESTROYED, true).encode())
                .isEqualTo("am68|-1|1");
    }

    @Test
    void theWindowReadsBonusesBalanceAndWorld() {
        assertThat(new ConquestResponse.Bonuses(4, 2, 5).encode()).isEqualTo("CB4,4,4;2,2,2;5,5,5");
        assertThat(new ConquestResponse.Balance(40, 60).encode()).isEqualTo("Cb40;60");
        assertThat(new ConquestResponse.World(1, 17,
                List.of(new ConquestResponse.World.Zone(62, 1, true, 5383, true),
                        new ConquestResponse.World.Zone(68, 0, false, 0, false)),
                1, List.of(new ConquestResponse.World.Village(13, 1, true, false))).encode())
                .isEqualTo("CW1|2|17|62,1,1,5383,1;68,0,0,0,0|1|1|13,1,1,0");
    }

    @Test
    void theDefenceTabFollowsTheFight() {
        assertThat(new ConquestResponse.DefenceOpened(30_000, 45_000, 7).encode()).isEqualTo("CIJ0;30000;45000;7");
        assertThat(new ConquestResponse.DefenceUnavailable(ConquestResponse.DefenceUnavailable.Reason.NOT_ATTACKED)
                .encode()).isEqualTo("CIJ-1");
        assertThat(new ConquestResponse.DefenceUnavailable(
                ConquestResponse.DefenceUnavailable.Reason.ALREADY_FIGHTING).encode()).isEqualTo("CIJ-2");
        assertThat(new ConquestResponse.DefenceUnavailable(ConquestResponse.DefenceUnavailable.Reason.NO_PRISM)
                .encode()).isEqualTo("CIJ-3");
        assertThat(new ConquestResponse.DefenderEnrolled(40, 41, "Alma", 80, 12, 36, -1, 0, true).encode())
                .isEqualTo("CP+14|15;Alma;80;12;10;-1;0;1");
        assertThat(new ConquestResponse.DefenderGone(40, 41).encode()).isEqualTo("CP-14|15");
        assertThat(new ConquestResponse.AttackerJoined(40, 41, "Alma", 12).encode()).isEqualTo("Cp+14|15;Alma;12");
        assertThat(new ConquestResponse.AttackerGone(40, 41).encode()).isEqualTo("Cp-14|15");
    }

    @Test
    void alertsNameThePlace() {
        assertThat(new ConquestResponse.PrismAlert(ConquestResponse.PrismAlert.Fate.ATTACKED, 5383, 4, -19).encode())
                .isEqualTo("CA5383|4|-19");
        assertThat(new ConquestResponse.PrismAlert(ConquestResponse.PrismAlert.Fate.SURVIVED, 5383, 4, -19).encode())
                .startsWith("CS");
        assertThat(new ConquestResponse.PrismAlert(ConquestResponse.PrismAlert.Fate.DIED, 5383, 4, -19).encode())
                .startsWith("CD");
    }

    @Test
    void theListOfPrismsMarksThoseUnderAttack() {
        assertThat(new ConquestResponse.PrismList(5383, List.of(
                new ConquestResponse.PrismList.Destination(6848, 120, false),
                new ConquestResponse.PrismList.Destination(11197, 300, true))).encode())
                .isEqualTo("Wp5383|6848;120|11197;300*");
        assertThat(new ConquestResponse.PrismListClosed().encode()).isEqualTo("Ww");
    }

    @Test
    void aPrismStandsOnTheMap() {
        StringBuilder entry = new StringBuilder();
        new PrismView(239, -150_003, 1111, 8101, 100, 2, 2, 1).appendTo(entry);

        assertThat(entry).hasToString("239;1;0;-150003;1111;-10;8101^100;2;2;1");
    }
}
