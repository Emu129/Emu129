package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Amis et groupe, du paquet du client jusqu'à la base : note personnelle, suivi à la boussole, nouveau chef. */
class PartyJourneyTest extends EndToEndTest {

    @Test
    void friendsKeepANoteAndAPartyFollowsAndChangesItsLeader() throws Exception {
        try (TestPlayer leaderPlayer = newPlayer("Meneur", 8); TestPlayer friendPlayer = newPlayer("Compere", 8)) {
            FakeClient leader = leaderPlayer.client();
            FakeClient friend = friendPlayer.client();
            String leaderId = leaderPlayer.id();
            String friendId = friendPlayer.id();

            leader.send("FACompere");
            String account = readUntilPrefix(leader, "FAK").substring(3).split(";")[0];
            leader.send("FN" + account + "|bon soigneur");
            leader.send("FL");
            assertThat(readUntilPrefix(leader, "FL")).startsWith("FL|" + account + ",bon soigneur;?;Compere;?;")
                    .endsWith(";0;" + friendId);

            leader.send("PICompere");
            readUntilPrefix(friend, "PIK");
            friend.send("PA");
            assertThat(readUntilPrefix(friend, "PL")).isEqualTo("PL" + leaderId);
            friend.send("PF+" + leaderId);
            assertThat(readUntilPrefix(friend, "PFK")).isEqualTo("PFK" + leaderId);
            assertThat(readUntilPrefix(friend, "IC")).matches("IC-?\\d+\\|-?\\d+");
            friend.send("PW");
            assertThat(readUntilPrefix(friend, "IH")).contains(";2;" + leaderId + ";Meneur")
                    .contains(";2;" + friendId + ";Compere");

            leader.send("PL" + friendId);
            assertThat(readUntilPrefix(friend, "PL")).isEqualTo("PL" + friendId);
            friend.send("PV" + leaderId);
            assertThat(readUntilPrefix(leader, "PV")).startsWith("PV");
        }
    }
}
