package fr.emu129.protocol.incoming;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LoginMessageParserTest {

    private final LoginMessageParser parser = new LoginMessageParser();

    @Test
    void parsesServerMessages() {
        assertThat(parser.parse("Af")).isEqualTo(new LoginRequest.QueueStatus());
        assertThat(parser.parse("Ax")).isEqualTo(new LoginRequest.ServerCharacterCounts());
        assertThat(parser.parse("AX1")).isEqualTo(new LoginRequest.ServerSelection(1));
        assertThat(parser.parse("AXz")).isInstanceOf(ClientMessage.Malformed.class);
        assertThat(parser.parse("Zz")).isEqualTo(new ClientMessage.Unknown("Zz"));
    }
}
