package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Un client peut envoyer n'importe quoi : le serveur refuse sans erreur interne, et continue de répondre. */
@ExtendWith(OutputCaptureExtension.class)
class MalformedPacketsTest extends EndToEndTest {

    /** Paquets qui levaient une exception avant EMU129-123, et quelques voisins. */
    private static final List<String> MALFORMED = List.of(
            "ER1|0", "ER1|-1", "ER0|0", "ER4|-1", "PV0", "PV-1", "GA900-1", "GA9000", "GA901-1", "GA902-1",
            "GA906-1", "GK", "GK|", "GK||", "GK|||", "GK1|", "GKE|", "SM", "SM|", "SM0|0", "SM142|99", "SM-1|-1",
            "SR", "SR0", "SR-1", "SR99", "BATRIGGER DEL -1", "BALEARNSPELL 0", "BALEARNSPELL -1");

    @Test
    void malformedPacketsAreRefusedWithoutInternalError(CapturedOutput output) throws Exception {
        try (FakeClient game = joinGameServer()) {
            String id = createCharacter(game, "fuzzeur|8|0|-1|-1|-1");
            enterGame(game, id, "Fuzzeur");
            for (String packet : MALFORMED) {
                game.send(packet);
            }
            game.send("BD");
            assertThat(readUntilPrefix(game, "BD")).as("the server still answers").startsWith("BD");
            assertThat(output.getAll()).doesNotContain("failed to handle");
        }
    }

    @Test
    void aSpellMovedInTheBarKeepsItsPlaceUntilItIsRemoved() throws Exception {
        try (FakeClient game = joinGameServer()) {
            String id = createCharacter(game, "placeur|8|0|-1|-1|-1");
            enterGame(game, id, "Placeur");
            game.send("SM142|12");
            game.send("BD");
            readUntilPrefix(game, "BD");
            assertThat(barPosition(id, 142)).isEqualTo(12);

            game.send("SR12");
            assertThat(readUntilPrefix(game, "SR")).isEqualTo("SR12");
            assertThat(barPosition(id, 142)).as("still known, out of the bar").isZero();
        }
    }

    private int barPosition(String characterId, int spellId) {
        return database("test.db").queryForObject(
                "SELECT position FROM character_spells WHERE character_id = ? AND spell_id = ?",
                Integer.class, characterId, spellId);
    }
}
