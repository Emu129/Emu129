package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.character.CreateCharacterResult;
import fr.emu129.application.port.in.character.DeleteCharacterResult;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.network.transport.RecordingSink;

class GameSessionTest {

    private static final Account ADMIN = new Account(new AccountId(1), new Username("admin"), new PasswordHash("x"),
            "Admin", new SecretChallenge("", ""), 0, false);

    private final RecordingSink sink = new RecordingSink();
    private final GameSession session = new GameSession(sink, new GameSettings(1, 1000), new GameUseCases(
            ticket -> ticket.value().equals("good") ? Optional.of(ADMIN) : Optional.empty(),
            accountId -> List.of(),
            command -> new CreateCharacterResult.AccountFull(),
            command -> new DeleteCharacterResult.NotFound(),
            (accountId, characterId) -> Optional.empty(),
            () -> new CharacterName("Random")));

    @Test
    void anythingBeforeTheTicketClosesTheConnection() {
        session.onConnected();
        session.onMessage("AL");
        assertThat(sink.sent()).containsExactly("HG");
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void badTicketIsRejected() {
        session.onConnected();
        session.onMessage("ATbad");
        assertThat(sink.last()).isEqualTo("ATE");
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void mapsUseCaseResultsToResponses() {
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AL");
        session.onMessage("AP");
        session.onMessage("AAname|1|0|-1|-1|-1");
        session.onMessage("AD9|");
        session.onMessage("AS9");
        session.onMessage("AS-1");
        session.onMessage("ASnope");
        assertThat(sink.sent()).containsExactly("HG", "ATK0", "ALK1000|0", "APKRandom", "AAEf", "ADE", "ASE", "ASE");
        assertThat(sink.isClosed()).isFalse();
    }
}
