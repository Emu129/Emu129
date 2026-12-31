package fr.emu129.domain.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.OptionalInt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BotOrderTest {

    @ParameterizedTest
    @ValueSource(strings = {"Venez !", "SUIVEZ-MOI svp", "suivez moi", "Qui vient aux bouftous ?", "qui m’aide ?",
        "j'ai besoin d'aide", "rejoignez-moi"})
    void aPlayerCallsThemInHisOwnWords(String text) {
        assertThat(BotOrder.saidToAll(text)).contains(new BotOrder(BotOrder.Kind.COME, OptionalInt.empty()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"bonjour", "viens", "vous venezuela ?", "je pars", "vends coiffe niveau 5", "rentre bien"})
    void ordinaryTalkCallsNobody(String text) {
        assertThat(BotOrder.saidToAll(text)).isEmpty();
    }

    @Test
    void heMaySayHowMany() {
        assertThat(BotOrder.saidToAll("venez 2 svp")).contains(new BotOrder(BotOrder.Kind.COME, OptionalInt.of(2)));
        assertThat(BotOrder.saidToAll("venez en -4,-32")).contains(new BotOrder(BotOrder.Kind.COME, OptionalInt.empty()));
        assertThat(BotOrder.saidToAll("venez, niveau 25")).contains(new BotOrder(BotOrder.Kind.COME, OptionalInt.empty()));
    }

    @Test
    void heSendsThemAway() {
        BotOrder leave = new BotOrder(BotOrder.Kind.LEAVE, OptionalInt.empty());
        assertThat(BotOrder.saidToAll("Partez")).contains(leave);
        assertThat(BotOrder.saidToAll("c'est fini, rentrez")).contains(leave);
        assertThat(BotOrder.whispered("laisse-moi")).contains(leave);
    }

    @Test
    void inPrivateASingleWordIsEnough() {
        assertThat(BotOrder.whispered("viens")).contains(new BotOrder(BotOrder.Kind.COME, OptionalInt.empty()));
        assertThat(BotOrder.whispered("suis-moi")).isPresent();
        assertThat(BotOrder.whispered("ça va ?")).isEmpty();
    }
}
