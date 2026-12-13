package fr.emu129.domain.chat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ChatTextTest {

    @Test
    void stripsAngleBracketsLikeTheOriginalServer() {
        assertThat(ChatText.parse("<font>coucou</font>")).contains(new ChatText("fontcoucou/font"));
    }

    @Test
    void rejectsEmptyOrOversizedMessages() {
        assertThat(ChatText.parse("   ")).isEmpty();
        assertThat(ChatText.parse("<>")).isEmpty();
        assertThat(ChatText.parse(null)).isEmpty();
        assertThat(ChatText.parse("a".repeat(ChatText.MAX_LENGTH + 1))).isEmpty();
    }
}
