package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import fr.emu129.application.port.in.exchange.JointCraftUseCase;
import fr.emu129.application.port.in.exchange.JointForgeUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.incoming.GameRequest;

/** Le travail à deux : chaque demande du client arrive au bon cas d'usage, avec les bonnes valeurs. */
class JointCraftHandlerTest {

    private static final CharacterId PLAYER = new CharacterId(7);

    private final List<String> calls = new ArrayList<>();
    private final RecordingSink sink = new RecordingSink();
    private final Crafts crafts = new Crafts();
    private final JointCraftHandler handler = new JointCraftHandler(sink, crafts, new Forges(), PLAYER);

    @Test
    void theCrafterOptionsReachTheUseCase() {
        handler.describe();
        handler.arrived();
        handler.setPublic(true);
        handler.setPublic(false);
        handler.changeOptions(new GameRequest.JobOptionsChange(2, 5, 3));

        assertThat(calls).containsExactly("discover 7", "refresh 7", "public 7 true", "public 7 false",
                "options 7 2 5 3");
        assertThat(sink.sent()).isEmpty();
    }

    @Test
    void theListOfCraftersIsAlwaysAnswered() {
        handler.showCrafters(24);

        assertThat(calls).containsExactly("crafters 7 24");
        assertThat(sink.sent()).containsExactly("BN");
    }

    @ParameterizedTest
    @CsvSource({"UNKNOWN_TARGET,EREI", "BUSY,EREO", "TOO_FAR,ERET", "TOOL_REQUIRED,EREJ"})
    void aRefusedRequestSaysWhy(JointCraftUseCase.Request answer, String packet) {
        crafts.answer = answer;

        handler.request(new GameRequest.ExchangeRequest(GameRequest.ExchangeRequest.CRAFT_FOR_CLIENT, 9, 44));

        assertThat(calls).containsExactly("request 7 9 44 true");
        assertThat(sink.sent()).containsExactly(packet);
    }

    @Test
    void aSentRequestNeedsNoAnswerAndAClientIsNotTheCrafter() {
        crafts.answer = JointCraftUseCase.Request.SENT;

        handler.request(new GameRequest.ExchangeRequest(GameRequest.ExchangeRequest.PLAYER_TRADE, 9, 44));

        assertThat(calls).containsExactly("request 7 9 44 false");
        assertThat(sink.sent()).isEmpty();
    }

    @Test
    void theHandlerSaysWhetherThePlayerWorksWithAnother() {
        crafts.working = true;
        assertThat(handler.accept()).isTrue();
        assertThat(handler.toggleReady()).isTrue();
        assertThat(handler.setQuantity(4)).isTrue();
        assertThat(handler.stop()).isTrue();
        assertThat(handler.move(new GameRequest.ExchangeItemMove(true, 31, 2))).isTrue();
        assertThat(handler.move(new GameRequest.ExchangeItemMove(false, 32, 1))).isTrue();
        handler.sign(true);

        assertThat(calls).containsExactly("accept 7", "forgeOnce 7", "ready 7", "quantity 7 4", "stop 7",
                "offer 7 31 2", "withdraw 7 32 1", "sign 7 true");

        crafts.working = false;
        assertThat(handler.accept()).isFalse();
        assertThat(handler.toggleReady()).isFalse();
        assertThat(handler.setQuantity(4)).isFalse();
        assertThat(handler.stop()).isFalse();
        assertThat(handler.move(new GameRequest.ExchangeItemMove(true, 31, 2))).isFalse();
    }

    @Test
    void thePaymentGoesToTheRightBar() {
        handler.pay(new GameRequest.CraftPaymentItem(true, true, 31, 2));
        handler.pay(new GameRequest.CraftPaymentItem(false, false, 32, 1));
        handler.pay(new GameRequest.CraftPaymentKamas(true, 500));
        handler.pay(new GameRequest.CraftPaymentKamas(false, 60));

        assertThat(calls).containsExactly("payItem 7 ON_SUCCESS 31 2 true", "payItem 7 ALWAYS 32 1 false",
                "payKamas 7 ON_SUCCESS 500", "payKamas 7 ALWAYS 60");
    }

    @Test
    void theForgeOfAnotherIsDrivenFromTheBagAndTheBench() {
        handler.changeBag(new GameRequest.ForgeBagChange(31, 2, true));
        handler.moveOnBench(new GameRequest.ForgeBenchMove(32, 1, false));
        handler.lockBag(true);
        handler.forgeAll(true);
        handler.forgeAll(false);

        assertThat(calls).containsExactly("bag 7 31 2 true", "bench 7 32 1 false", "lock 7 true", "forgeAll 7 true",
                "forgeAll 7 false");
    }

    private final class Crafts implements JointCraftUseCase {

        private Request answer = Request.SENT;
        private boolean working;

        private boolean called(String call) {
            calls.add(call);
            return working;
        }

        @Override
        public void setPublic(CharacterId characterId, boolean enabled) {
            called("public " + characterId.value() + " " + enabled);
        }

        @Override
        public void discover(CharacterId characterId) {
            called("discover " + characterId.value());
        }

        @Override
        public void refresh(CharacterId characterId) {
            called("refresh " + characterId.value());
        }

        @Override
        public Request request(CharacterId characterId, long targetId, int skillId, boolean asCrafter) {
            called("request " + characterId.value() + " " + targetId + " " + skillId + " " + asCrafter);
            return answer;
        }

        @Override
        public boolean accept(CharacterId characterId) {
            return called("accept " + characterId.value());
        }

        @Override
        public boolean offerItem(CharacterId characterId, long itemId, int quantity) {
            return called("offer " + characterId.value() + " " + itemId + " " + quantity);
        }

        @Override
        public boolean withdrawItem(CharacterId characterId, long itemId, int quantity) {
            return called("withdraw " + characterId.value() + " " + itemId + " " + quantity);
        }

        @Override
        public boolean payWithItem(CharacterId characterId, CraftPayment payment, long itemId, int quantity,
                                   boolean added) {
            return called("payItem " + characterId.value() + " " + payment + " " + itemId + " " + quantity + " "
                    + added);
        }

        @Override
        public boolean payWithKamas(CharacterId characterId, CraftPayment payment, long amount) {
            return called("payKamas " + characterId.value() + " " + payment + " " + amount);
        }

        @Override
        public boolean setQuantity(CharacterId characterId, int quantity) {
            return called("quantity " + characterId.value() + " " + quantity);
        }

        @Override
        public void changeOptions(CharacterId characterId, int index, int conditions, int minSlots) {
            called("options " + characterId.value() + " " + index + " " + conditions + " " + minSlots);
        }

        @Override
        public void showCrafters(CharacterId characterId, int jobId) {
            called("crafters " + characterId.value() + " " + jobId);
        }

        @Override
        public boolean sign(CharacterId characterId, boolean signed) {
            return called("sign " + characterId.value() + " " + signed);
        }

        @Override
        public boolean stop(CharacterId characterId) {
            return called("stop " + characterId.value());
        }

        @Override
        public boolean toggleReady(CharacterId characterId) {
            return called("ready " + characterId.value());
        }
    }

    private final class Forges implements JointForgeUseCase {

        @Override
        public void changeBag(CharacterId characterId, long itemId, int quantity, boolean added) {
            calls.add("bag " + characterId.value() + " " + itemId + " " + quantity + " " + added);
        }

        @Override
        public void lockBag(CharacterId characterId, boolean locked) {
            calls.add("lock " + characterId.value() + " " + locked);
        }

        @Override
        public void moveOnBench(CharacterId characterId, long itemId, int quantity, boolean placed) {
            calls.add("bench " + characterId.value() + " " + itemId + " " + quantity + " " + placed);
        }

        @Override
        public void forgeOnce(CharacterId characterId) {
            calls.add("forgeOnce " + characterId.value());
        }

        @Override
        public void forgeAll(CharacterId characterId, boolean started) {
            calls.add("forgeAll " + characterId.value() + " " + started);
        }
    }
}
