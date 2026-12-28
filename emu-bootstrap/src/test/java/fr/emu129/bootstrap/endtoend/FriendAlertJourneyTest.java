package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Un ami qui revient en jeu est annoncé à qui l'a dans sa liste. */
class FriendAlertJourneyTest extends EndToEndTest {

    private static final int IOP = 8;

    @Test
    void aFriendWhoComesBackIsAnnounced() throws Exception {
        try (TestPlayer waiting = newPlayer("Patiente", IOP)) {
            String friendId;
            try (TestPlayer friend = newPlayer("Revenante", IOP)) {
                waiting.client().send("FA%Revenante");
                assertThat(readUntilPrefix(waiting.client(), "FA")).startsWith("FAK");
                friendId = friend.id();
            }
            try (FakeClient back = joinGameServer("revenante")) {
                back.send("AS" + friendId, "GC1");
                readUntilPrefix(back, "GCK");
                assertThat(readUntilPrefix(waiting.client(), "Im0143")).contains(">Revenante</a>");
            }
        }
    }
}
