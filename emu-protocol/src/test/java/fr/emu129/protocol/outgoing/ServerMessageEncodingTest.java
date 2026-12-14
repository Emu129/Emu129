package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.protocol.codec.PathCodec;

/** Le format exact attendu par le client 1.29.1 (vérifié contre les sources d'iCore). */
class ServerMessageEncodingTest {

    private static final CharacterSummary BOU_TAL = new CharacterSummary(3, "Bou-Tal", 1, 81, 8, 1, 0xFF0000, -1, 0xFF);

    @Test
    void encodesLoginResponses() {
        assertThat(new LoginResponse.ServerList(List.of(new ServerStatus(1, ServerStatus.State.ONLINE, 110, true)))
                .encode()).isEqualTo("AH1;1;110;1");
        assertThat(new LoginResponse.SecretQuestion("Quelle couleur ?").encode()).isEqualTo("AQQuelle+couleur+?");
        assertThat(new LoginResponse.ServerCharacterCounts(31536000000L, 1, 0).encode()).isEqualTo("AxK31536000000");
        assertThat(new LoginResponse.ServerCharacterCounts(31536000000L, 1, 2).encode()).isEqualTo("AxK31536000000|1,2");
        assertThat(new LoginResponse.EncryptedGameServerAddress("127.0.0.1", 5555, "tic").encode())
                .isEqualTo("AXK7?000001bwZtic");
        assertThat(new LoginResponse.PlainGameServerAddress("127.0.0.1", 5555, "tic").encode())
                .isEqualTo("AYK127.0.0.1:5555;tic");
    }

    @Test
    void encodesCharacterList() {
        assertThat(new GameResponse.CharacterList(31536000000L, 1, List.of()).encode()).isEqualTo("ALK31536000000|0");
        assertThat(new GameResponse.CharacterList(31536000000L, 1, List.of(BOU_TAL)).encode())
                .isEqualTo("ALK31536000000|1|3;Bou-Tal;1;81;ff0000;-1;ff;,,,,;0;1;;;");
    }

    @Test
    void encodesCharacterSelection() {
        assertThat(new GameResponse.CharacterSelected(BOU_TAL).encode())
                .isEqualTo("ASK|3|Bou-Tal|1|8|1|81|ff0000|-1|ff|");
    }

    @Test
    void encodesCreationFailures() {
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.NAME_REJECTED)
                .encode()).isEqualTo("AAEa");
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.ACCOUNT_FULL)
                .encode()).isEqualTo("AAEf");
    }

    @Test
    void encodesGameEntry() {
        assertThat(new InGameResponse.SpellList(List.of(new InGameResponse.SpellList.Spell(161, 1, 1),
                new InGameResponse.SpellList.Spell(169, 1, 2), new InGameResponse.SpellList.Spell(1, 5, 0)))
                .encode()).isEqualTo("SL161~1~b;169~1~c;1~5~_;");
        assertThat(new InGameResponse.EmoteList(7667711, 0).encode()).isEqualTo("eL7667711|0");
        assertThat(new InGameResponse.Pods(0, 1000).encode()).isEqualTo("Ow0|1000");
        assertThat(new InGameResponse.GameContextCreated("Bou-Tal").encode()).isEqualTo("GCK|1|Bou-Tal");
        assertThat(new InGameResponse.MapData(7411, "0711291819", "6b6579").encode())
                .isEqualTo("GDM|7411|0711291819|6b6579");
        assertThat(new ChatResponse.ChannelsEnabled("*#%!pi$:?^").encode()).isEqualTo("cC+*#%!pi$:?^");
        assertThat(new ChatResponse.InfoMessage("189", "").encode()).isEqualTo("Im189");
        assertThat(new ChatResponse.InfoMessage("0153", "127.0.0.1").encode()).isEqualTo("Im0153;127.0.0.1");
    }

    @Test
    void encodesCharacteristicsInTheClientOrder() {
        String sheet = new InGameResponse.Characteristics(new CharacteristicsSheet(110, 110, 650, 42, 5, 1, 55, 55,
                10000, 10000, 1, 100, 6, 3, 1)).encode();

        assertThat(sheet).startsWith("As110,110,650|42|5|1|0~0,0,0,0,0,0|55,55|10000,10000|1|100|6,0,0,0,6|3,0,0,0,3|");
        String[] fields = sheet.split("\\|", -1);
        assertThat(fields).hasSize(52);
        assertThat(fields[18]).as("invocations").isEqualTo("1,0,0,0");
        assertThat(fields[21]).as("maîtrise").isEqualTo("0,0,0,0");
        assertThat(fields[50]).as("dernière résistance").isEqualTo("0,0,0,0,0");
        assertThat(fields[51]).isEmpty();
    }

    @Test
    void encodesActorsAndChat() {
        ActorView cra = new PlayerView(311, 1, 3, "Bou-Tal", 9, 90, 100, 0, 0, 120, 0xFF0000, -1, 0xFF);
        assertThat(new InGameResponse.ActorsAdded(List.of(cra)).encode())
                .isEqualTo("GM|+311;1;0;3;Bou-Tal;9;90^100;0;0,0,0,123;ff0000;-1;ff;,,,,;1;;;;;0;;;");
        assertThat(new InGameResponse.ActorRemoved(3).encode()).isEqualTo("GM|-3");
        assertThat(new ChatResponse.ChatMessage("", 3, "Bou-Tal", "Salut", "").encode())
                .isEqualTo("cMK|3|Bou-Tal|Salut|");
    }

    @Test
    void encodesNpcsAndMonsterGroups() {
        ActorView npc = new NpcView(262, 1, -1, 772, 9048, 100, 100, 0, 0x1ED8A8, -1, 0xA0A18E, "0,1a6c,2e8,0,0",
                -1, 0);
        ActorView tall = new NpcView(100, 3, -2, 5, 40, 80, 120, 1, -1, -1, -1, "0,0,0,0", 4, 1076);
        ActorView larvae = new MonsterGroupView(200, 5, 0, -3, List.of(
                new MonsterGroupView.Member(31, 1563, 100, 2, "-1,-1,-1"),
                new MonsterGroupView.Member(34, 1568, 100, 6, "ffebcd,-1,ffebcd")));

        assertThat(new InGameResponse.ActorsAdded(List.of(npc, tall, larvae)).encode()).isEqualTo("GM"
                + "|+262;1;0;-1;772;-4;9048^100;0;1ed8a8;-1;a0a18e;0,1a6c,2e8,0,0;;0"
                + "|+100;3;0;-2;5;-4;40^80x120;1;-1;-1;-1;0,0,0,0;4;1076"
                + "|+200;5;0;-3;31,34;-3;1563^100,1568^100;2,6;-1,-1,-1;0,0,0,0;ffebcd,-1,ffebcd;0,0,0,0;");
    }

    @Test
    void encodesMovement() {
        assertThat(new InGameResponse.MovementStarted(0, 3, 311, List.of(new PathCodec.Segment(1, 337))).encode())
                .isEqualTo("GA0;1;3;ae3bfr");
        assertThat(PathCodec.decode("bfr")).contains(List.of(new PathCodec.Segment(1, 337)));
        assertThat(new InGameResponse.ActionRefused().encode()).isEqualTo("GA;0");
        assertThat(new InGameResponse.MapChangeStarted(3).encode()).isEqualTo("GA;2;3;");
    }
}
