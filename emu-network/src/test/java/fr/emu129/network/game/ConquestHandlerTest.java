package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.conquest.WorldSheet;
import fr.emu129.application.port.out.ConquestEvent;
import fr.emu129.application.port.out.ConquestEvent.DefenceState;
import fr.emu129.application.port.out.ConquestEvent.Fate;
import fr.emu129.application.port.out.ConquestEvent.Refusal;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.incoming.GameRequest.ConquestRequest;
import fr.emu129.protocol.outgoing.ServerMessage;

class ConquestHandlerTest {

    private static final CharacterId ID = new CharacterId(7);
    private static final int ACTOR = -150_003;

    private final RecordingSink sink = new RecordingSink();
    private final List<String> asked = new ArrayList<>();
    private boolean attackStarts = true;

    private final ConquestHandler handler = new ConquestHandler(sink, new NoConquest() {
        @Override
        public Map<Integer, Alignment> enterGame(CharacterId characterId) {
            return new TreeMap<>(Map.of(53, Alignment.BRAKMAR, 43, Alignment.BONTA));
        }

        @Override
        public Bonuses bonusesOf(CharacterId characterId) {
            return new Bonuses(4, 2, 5);
        }

        @Override
        public Balance balanceOf(CharacterId characterId) {
            return new Balance(40, 60);
        }

        @Override
        public WorldSheet watchWorld(CharacterId characterId) {
            return new WorldSheet(1, 17, 1, List.of(new WorldSheet.Zone(62, Alignment.BONTA, true, 5383, true)),
                    List.of(new WorldSheet.VillageSheet(13, Alignment.BONTA, true, false)));
        }

        @Override
        public void stopWatchingWorld(CharacterId characterId) {
            asked.add("world closed");
        }

        @Override
        public void watchPrism(CharacterId characterId) {
            asked.add("prism watched");
        }

        @Override
        public void stopWatchingPrism(CharacterId characterId) {
            asked.add("prism closed");
        }

        @Override
        public void defend(CharacterId characterId) {
            asked.add("defends");
        }

        @Override
        public void stopDefending(CharacterId characterId) {
            asked.add("gives up");
        }

        @Override
        public void exchangePlaces(CharacterId characterId, CharacterId otherId) {
            asked.add("exchange with " + otherId.value());
        }

        @Override
        public boolean attack(CharacterId characterId, long actorId) {
            return attackStarts;
        }

        @Override
        public Optional<PrismMenu> openTravel(CharacterId characterId, long actorId) {
            return actorId == ACTOR ? Optional.of(new PrismMenu(5383, Map.of(6848, 120, 11197, 60), List.of(11197)))
                    : Optional.empty();
        }
    }, ID, map -> { });

    @Test
    void theWindowIsFilled() {
        handler.welcome();
        handler.handle(new ConquestRequest.BonusQuery());
        handler.handle(new ConquestRequest.BalanceQuery());
        handler.handle(new ConquestRequest.WorldWatch());

        assertThat(sink.sent()).containsExactly("al|43;1|53;2", "CB4,4,4;2,2,2;5,5,5", "Cb40;60",
                "CW1|1|17|62,1,1,5383,1|1|1|13,1,1,0");
    }

    @Test
    void everyClickReachesTheService() {
        List.of(new ConquestRequest.WorldWatchEnd(), new ConquestRequest.PrismWatch(), new ConquestRequest.Defence(),
                new ConquestRequest.PlaceExchange(12), new ConquestRequest.DefenceEnd(),
                new ConquestRequest.PrismWatchEnd()).forEach(handler::handle);

        assertThat(asked).containsExactly("world closed", "prism watched", "defends", "exchange with 12", "gives up",
                "prism closed");
        assertThat(sink.sent()).isEmpty();
    }

    @Test
    void whatCannotBeDoneFreesTheClient() {
        handler.handle(new ConquestRequest.PrismAttack(ACTOR));
        assertThat(sink.sent()).isEmpty();
        attackStarts = false;
        handler.handle(new ConquestRequest.PrismAttack(ACTOR));
        handler.handle(new ConquestRequest.PrismUse(-150_009));
        handler.handle(new ConquestRequest.PrismTravel(6848));

        assertThat(sink.sent()).containsExactly("GA;0", "GA;0");
    }

    @Test
    void theNearestPrismsComeFirst() {
        handler.handle(new ConquestRequest.PrismUse(ACTOR));
        handler.handle(new ConquestRequest.PrismListClose());

        assertThat(sink.sent()).containsExactly("Wp5383|11197;60*|6848;120", "Ww");
    }

    private static List<String> sentFor(ConquestEvent event) {
        return ConquestMapper.toMessages(event).stream().map(ServerMessage::encode).toList();
    }

    @Test
    void eventsBecomeMessages() {
        assertThat(sentFor(new ConquestEvent.Refused(Refusal.PROTECTED_PRISM)))
                .containsExactly("Im1" + Refusal.PROTECTED_PRISM.textId());
        assertThat(sentFor(new ConquestEvent.NoHonourThisTime())).containsExactly("Im0155");
        assertThat(sentFor(new ConquestEvent.ZonesChanged(62, List.of(63), Alignment.BRAKMAR, false)))
                .containsExactly("am62|2|0", "am63|2|1");
        assertThat(sentFor(new ConquestEvent.ZonesChanged(68, List.of(), Alignment.NEUTRAL, true)))
                .containsExactly("am68|-1|0", "am68|0|1");
        assertThat(sentFor(new ConquestEvent.PrismAlert(Fate.SURVIVED, 5383, 4, -19)))
                .containsExactly("CS5383|4|-19");
        Duration none = Duration.ZERO;
        assertThat(sentFor(new ConquestEvent.DefenceShown(DefenceState.RECRUITING, Duration.ofSeconds(30),
                Duration.ofSeconds(45), 7))).containsExactly("CIJ0;30000;45000;7");
        assertThat(sentFor(new ConquestEvent.DefenceShown(DefenceState.PEACEFUL, none, none, 0)))
                .containsExactly("CIJ-1");
        assertThat(sentFor(new ConquestEvent.DefenceShown(DefenceState.FIGHTING, none, none, 0)))
                .containsExactly("CIJ-2");
        assertThat(sentFor(new ConquestEvent.DefenceShown(DefenceState.NO_PRISM, none, none, 0)))
                .containsExactly("CIJ-3");
        assertThat(sentFor(new ConquestEvent.DefenderGone(40, ID))).containsExactly("CP-14|7");
        assertThat(sentFor(new ConquestEvent.AttackerGone(40, ID))).containsExactly("Cp-14|7");
    }

    @Test
    void theAttackOfAVillageIsToldWithTheTextsOfTheClient() {
        assertThat(Arrays.stream(ConquestEvent.VillageNews.values())
                .map(news -> texts(new ConquestEvent.VillageStruggle(news, 8))).toList())
                .containsExactly("Im286;8", "Im287;8", "Im288;8", "Im289;8", "Im290;8");
        assertThat(texts(new ConquestEvent.ExpelledFromVillage(false))).isEqualTo("Im0186");
        assertThat(texts(new ConquestEvent.ExpelledFromVillage(true))).isEqualTo("Im0187");
    }

    private static String texts(ConquestEvent event) {
        return ConquestMapper.toMessages(event).getFirst().encode();
    }
}
