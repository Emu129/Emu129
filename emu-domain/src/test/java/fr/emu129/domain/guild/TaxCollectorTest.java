package fr.emu129.domain.guild;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;

class TaxCollectorTest {

    /** Le client n'a pas de prénom à ce numéro. */
    private static final int MISSING_FIRST_NAME = 114;
    private static final CharacterId OWNER = new CharacterId(7);
    private static final TaxCollector COLLECTOR = new TaxCollector(new TaxCollectorId(40), new GuildId(1),
            new TaxCollectorName(60, 193), OWNER, "Bou-Tal", new MapPosition(7411, 224), Instant.EPOCH, 0, 0);

    @Test
    void hisActorNeverLooksLikeAMonsterOrAPlayer() {
        assertThat(COLLECTOR.id().actorId()).isEqualTo(-200_040);
        assertThat(TaxCollectorId.ofActor(-200_040)).contains(COLLECTOR.id());
        assertThat(TaxCollectorId.ofActor(-1)).isEmpty();
        assertThat(TaxCollectorId.ofActor(40)).isEmpty();
    }

    @Test
    void hisNameIsDrawnAmongThoseOfTheClient() {
        SplittableRandom random = new SplittableRandom(1);
        for (int i = 0; i < 5_000; i++) {
            TaxCollectorName name = TaxCollectorName.draw(random);
            assertThat(name.first()).isBetween(1, 129).isNotEqualTo(MISSING_FIRST_NAME);
            assertThat(name.last()).isBetween(1, 227);
        }
        assertThat(COLLECTOR.name().encoded()).isEqualTo("1o,5d");
    }

    @Test
    void someMayOnlyCollectTheirOwn() {
        GuildRights own = GuildRights.granted(GuildRight.COLLECT_OWN.bit());
        GuildRights every = GuildRights.granted(GuildRight.COLLECT.bit());

        assertThat(COLLECTOR.canBeCollectedBy(new GuildMember(OWNER, 5, own, 0, 0))).isTrue();
        assertThat(COLLECTOR.canBeCollectedBy(new GuildMember(new CharacterId(8), 5, own, 0, 0))).isFalse();
        assertThat(COLLECTOR.canBeCollectedBy(new GuildMember(new CharacterId(8), 5, every, 0, 0))).isTrue();
        assertThat(COLLECTOR.canBeCollectedBy(GuildMember.newcomer(OWNER))).isFalse();
    }

    @Test
    void aStrongerGuildWaitsLonger() {
        assertThat(TaxCollector.restAfter(11)).isEqualTo(Duration.ofMinutes(110));
        assertThat(TaxCollector.experienceKeptOf(105)).isEqualTo(10);
    }
}
