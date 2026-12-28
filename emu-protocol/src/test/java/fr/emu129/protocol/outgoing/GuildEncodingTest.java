package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Les messages de la guilde (création, fiche, invitations, renvois), tels que les découpe le client 1.29. */
class GuildEncodingTest {

    @Test
    void theCreationWindowOpensAnswersAndCloses() {
        assertThat(new GuildResponse.CreationOpened().encode()).isEqualTo("gn");
        assertThat(new GuildResponse.CreationClosed().encode()).isEqualTo("gV");
        assertThat(new GuildResponse.Created().encode()).isEqualTo("gCK");
        assertThat(new GuildResponse.CreationRefused(GuildResponse.CreationRefused.Reason.NAME).encode())
                .isEqualTo("gCEan");
        assertThat(new GuildResponse.CreationRefused(GuildResponse.CreationRefused.Reason.EMBLEM).encode())
                .isEqualTo("gCEae");
        assertThat(new GuildResponse.CreationRefused(GuildResponse.CreationRefused.Reason.ALREADY_IN_GUILD).encode())
                .isEqualTo("gCEa");
    }

    @Test
    void aMemberLearnsHisGuildItsEmblemAndHisRightsInBase36() {
        assertThat(new GuildResponse.Membership(new GuildBadge("Les Bouftous", 9, 255, 36, 0), 29_695).encode())
                .isEqualTo("gSLes Bouftous|9|73|10|0|mwv");
    }

    @Test
    void theGeneralTabGivesTheLevelTheExperienceAndTheNote() {
        assertThat(new GuildResponse.General(true, 12, 1000, 1500, 2000, 1_700_000_000_000L, "Alma", "Bienvenue")
                .encode()).isEqualTo("gIG1|12|1000|1500|2000|1700000000000|Alma|Bienvenue");
        assertThat(new GuildResponse.General(false, 1, 0, 0, 110, 0, "", "").encode()).isEqualTo("gIG0|1|0|0|110|0||");
        assertThat(new GuildResponse.Information(1_700_000_000_000L, "Alma", "Règles").encode())
                .isEqualTo("gII1700000000000|Alma|Règles");
    }

    @Test
    void theBoostsTabListsTheSpellsInOrder() {
        assertThat(new GuildResponse.Boosts(100, 5, 1000, 150, 20, 1, 15, Map.of(462, 1, 451, 3)).encode())
                .isEqualTo("gIB100|5|1000|150|20|1|15|451;3|462;1");
        assertThat(new GuildResponse.Boosts(100, 5, 1000, 150, 20, 1, 15, Map.of()).encode())
                .isEqualTo("gIB100|5|1000|150|20|1|15");
        assertThat(new GuildResponse.TabUnavailable(GuildResponse.TabUnavailable.Tab.BOOSTS).encode())
                .isEqualTo("gIB");
        assertThat(new GuildResponse.TabUnavailable(GuildResponse.TabUnavailable.Tab.TAX_COLLECTORS).encode())
                .isEqualTo("gITM");
    }

    @Test
    void theParksTabListsEachParkWithItsMounts() {
        GuildResponse.MountParks.ParkedMount mine = new GuildResponse.MountParks.ParkedMount(10, "Tornade", true,
                "Alma", 1);
        GuildResponse.MountParks.ParkedMount other = new GuildResponse.MountParks.ParkedMount(20, "Eclair", false,
                "Bou", 0);

        assertThat(new GuildResponse.MountParks(2, List.of(
                new GuildResponse.MountParks.Park(8747, 5, 2, 5, List.of(mine, other)),
                new GuildResponse.MountParks.Park(8748, 8, 0, 8, List.of()))).encode())
                .isEqualTo("gIF2|8747;5;2,5;10,Tornade,1,Alma,1,20,Eclair,0,Bou,0|8748;8;0,8;");
        assertThat(new GuildResponse.MountParks(0, List.of()).encode()).isEqualTo("gIF0");
    }

    @Test
    void theHousesTabListsEachHouseWithItsRights() {
        assertThat(new GuildResponse.Houses(List.of(new GuildResponse.Houses.House(42, "Alma", 4, -19, List.of(2, 13),
                136), new GuildResponse.Houses.House(43, "Bou", 5, -18, List.of(), 0))).encode())
                .isEqualTo("gIH+42;Alma;4,-19;2,13;136|43;Bou;5,-18;;0");
        assertThat(new GuildResponse.Houses(List.of()).encode()).isEqualTo("gIH+");
        assertThat(new GuildResponse.EstatesOpened(true).encode()).isEqualTo("gUF");
        assertThat(new GuildResponse.EstatesOpened(false).encode()).isEqualTo("gUT");
    }

    @Test
    void anInvitationIsSentThenAcceptedRefusedOrClosed() {
        assertThat(new GuildResponse.InvitationSent("Bou").encode()).isEqualTo("gJRBou");
        assertThat(new GuildResponse.InvitationFailed(GuildResponse.InvitationFailed.Reason.ALREADY_IN_GUILD).encode())
                .isEqualTo("gJEa");
        assertThat(new GuildResponse.InvitationFailed(GuildResponse.InvitationFailed.Reason.NOT_ALLOWED).encode())
                .isEqualTo("gJEd");
        assertThat(new GuildResponse.InvitationFailed(GuildResponse.InvitationFailed.Reason.UNKNOWN).encode())
                .isEqualTo("gJEu");
        assertThat(new GuildResponse.InvitationFailed(GuildResponse.InvitationFailed.Reason.BUSY).encode())
                .isEqualTo("gJEo");
        assertThat(new GuildResponse.InvitationRefused("Bou").encode()).isEqualTo("gJErBou");
        assertThat(new GuildResponse.InvitationClosed().encode()).isEqualTo("gJEc");
        assertThat(new GuildResponse.InvitationAccepted("Bou").encode()).isEqualTo("gJKaBou");
        assertThat(new GuildResponse.Welcomed().encode()).isEqualTo("gJKj");
    }

    @Test
    void aMemberIsDismissedOrLearnsThatHeWasBanished() {
        assertThat(new GuildResponse.Dismissed("Alma", "Bou").encode()).isEqualTo("gKKAlma|Bou");
        assertThat(new GuildResponse.Banished("Alma").encode()).isEqualTo("gKKAlma");
        assertThat(new GuildResponse.DismissalFailed(GuildResponse.DismissalFailed.Reason.NOT_ALLOWED).encode())
                .isEqualTo("gKEd");
        assertThat(new GuildResponse.DismissalFailed(GuildResponse.DismissalFailed.Reason.NOT_A_MEMBER).encode())
                .isEqualTo("gKEa");
    }
}
