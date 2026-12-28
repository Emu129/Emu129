package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

/** Les messages des percepteurs, tels que les découpe le client 1.29. */
class TaxCollectorEncodingTest {

    private static final GuildResponse.TaxCollectorCount COUNT = new GuildResponse.TaxCollectorCount(1, 2, 1110);
    private static final GuildResponse.TaxCollectorPlace PLACE = new GuildResponse.TaxCollectorPlace("1o,5d", 7411,
            4, -19);

    @Test
    void theListWritesIdentifiersAndMapsInBase36() {
        GuildResponse.TaxCollectorView view = new GuildResponse.TaxCollectorView(40, "1o,5d", "Bou-Tal", 7, 1000, 7411,
                1, 30_000, 45_000, 7);

        assertThat(new GuildResponse.TaxCollectors(COUNT, List.of(view)).encode())
                .isEqualTo("gITM+1;2;1110|14;1o,5d,Bou-Tal,1000,,-1,1000,7;5pv;1;30000;45000;7");
        assertThat(new GuildResponse.TaxCollectorUnlisted(COUNT, 40).encode()).isEqualTo("gITM-1;2;1110|14");
    }

    @Test
    void theWindowFollowsDefendersAndAttackers() {
        assertThat(new GuildResponse.DefenderEnrolled(40, 41, "Alma", 80, 12, 36, -1, 0, true).encode())
                .isEqualTo("gITP+14|15;Alma;80;12;10;-1;0;1");
        assertThat(new GuildResponse.DefenderGone(40, 41).encode()).isEqualTo("gITP-14|15");
        assertThat(new GuildResponse.AttackerJoined(40, 41, "Alma", 12).encode()).isEqualTo("gITp+14|15;Alma;12");
        assertThat(new GuildResponse.AttackerGone(40, 41).encode()).isEqualTo("gITp-14|15");
    }

    @Test
    void theGuildChannelTellsWhatHappens() {
        assertThat(new GuildResponse.TaxCollectorHired().encode()).isEqualTo("gHK");
        assertThat(new GuildResponse.TaxCollectorRefused(GuildResponse.TaxCollectorRefused.Reason.MAP_TAKEN).encode())
                .isEqualTo("gHEa");
        assertThat(new GuildResponse.TaxCollectorAlert(GuildResponse.TaxCollectorAlert.Fate.ATTACKED, PLACE).encode())
                .isEqualTo("gAA1o,5d|7411|4|-19");
        assertThat(new GuildResponse.TaxCollectorAlert(GuildResponse.TaxCollectorAlert.Fate.SURVIVED, PLACE).encode())
                .startsWith("gAS");
        assertThat(new GuildResponse.TaxCollectorAlert(GuildResponse.TaxCollectorAlert.Fate.DIED, PLACE).encode())
                .startsWith("gAD");
        assertThat(new GuildResponse.TaxCollectorMoved(true, PLACE, "Alma").encode())
                .isEqualTo("gTS1o,5d|7411|4|-19|Alma");
        assertThat(new GuildResponse.TaxCollectorMoved(false, PLACE, "Alma").encode()).startsWith("gTR");
        assertThat(new GuildResponse.TaxCollectorCollected(PLACE, "Alma", 50, Map.of(500, 2, 287, 1), 30).encode())
                .isEqualTo("gTG1o,5d|7411|4|-19|Alma|50;287,1;500,2|30");
    }

    @Test
    void heStandsOnTheMapWithTheEmblemOfHisGuild() {
        ActorView onMap = new TaxCollectorView(224, 1, -200_040, "1o,5d", 6000, 100, 11,
                new GuildBadge("Les Bouftous", 9, 255, 36, 0));
        ActorView inFight = new TaxCollectorFighterView(224, 1, -200_040, "1o,5d", 6000, 100, 11,
                new FighterStats(1100, 6, 5, 1, 2, 3, 4, 5, 6, 7, 1, FighterStats.FixedResistances.NONE));

        assertThat(new MapResponse.ActorsAdded(List.of(onMap)).encode())
                .isEqualTo("GM|+224;1;0;-200040;1o,5d;-6;6000^100;11;Les Bouftous;9,73,10,0");
        assertThat(new MapResponse.ActorsAdded(List.of(inFight)).encode())
                .isEqualTo("GM|+224;1;0;-200040;1o,5d;-6;6000^100;11;1100;6;5;1;2;3;4;5;6;7;1");
        assertThat(new ExchangeResponse.TaxCollectorChestOpened(-200_040).encode()).isEqualTo("ECK8|-200040");
        assertThat(new FightFlagResponse.DefendedActorAttacked(7, -200_040).encode()).isEqualTo("GA;909;7;-200040");
        assertThat(new FightFlagResponse.FightFlagShown(5, 1, List.of(new FightFlagResponse.FightFlagShown.Flag(-200_040,
                224, FightFlagResponse.FightFlagShown.Side.TAX_COLLECTOR,
                        OptionalInt.empty()))).encode()).contains("-200040;224;3;");
    }

    @Test
    void hisHarvestEndsTheResultsOfTheFight() {
        FightResponse.FightEnded.FightResultLine harvest = new FightResponse.FightEnded.FightResultLine(true,
                -200_040, "1o,5d", 11, false, 0, 0, 0, 30, 0, "287~2", 45, 6000, false);

        assertThat(new FightResponse.FightEnded(5000, 0, 3, 7, List.of(), Optional.of(harvest)).encode())
                .isEqualTo("GE5000;0;3|7|0|5;-200040;1o,5d;11;0;0;0;0;30;;;287~2;45;6000;1;0|");
    }
}
