package fr.emu129.domain.guild;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

class GuildRulesTest {

    private static final GuildId ID = new GuildId(1);
    private static final GuildName NAME = new GuildName("Les Bouftous");
    private static final GuildEmblem EMBLEM = new GuildEmblem(1, 0, 1, 0xFFFFFF);
    private static final Guild FOUNDED = Guild.founded(ID, NAME, EMBLEM);
    private static final GuildText NOTE = new GuildText("note", "Iop", Instant.EPOCH);
    private static final GuildText INFORMATION = new GuildText("infos", "Iop", Instant.EPOCH);
    private static final GuildBoosts ONE_SPELL = new GuildBoosts(Map.of(), Map.of(451, 1));
    private static final Guild FULL = FOUNDED.withExperience(500).withBoosts(ONE_SPELL).withNote(NOTE)
            .withInformation(INFORMATION).withRankNames(Map.of(2, "Bras droit")).withSizeWaived(true);

    @Test
    void aNewGuildStartsWithNothing() {
        assertThat(FOUNDED).isEqualTo(new Guild(ID, NAME, EMBLEM, 0, GuildBoosts.NONE, GuildText.EMPTY,
                GuildText.EMPTY, Map.of(), false));
        assertThat(FOUNDED.identity()).isEqualTo(new GuildIdentity(ID, NAME, EMBLEM));
    }

    @Test
    void theLimitsGrowWithTheLevel() {
        assertThat(Guild.maxMembersAt(1)).isEqualTo(41);
        assertThat(Guild.maxMembersAt(50)).isEqualTo(90);
        assertThat(Guild.maxParksAt(9)).isZero();
        assertThat(Guild.maxParksAt(10)).isEqualTo(1);
        assertThat(Guild.maxParksAt(35)).isEqualTo(3);
        assertThat(Guild.maxHousesAt(19)).isEqualTo(1);
        assertThat(Guild.maxHousesAt(20)).isEqualTo(2);
        assertThat(Guild.hireCostAt(1)).isEqualTo(1010);
        assertThat(Guild.hireCostAt(30)).isEqualTo(1300);
    }

    @Test
    void aRankNameHasThreeToTwentyLettersSpacesQuotesOrDashes() {
        assertThat(Guild.isRankName("Bras droit")).isTrue();
        assertThat(Guild.isRankName("Maître-d'armes")).isTrue();
        assertThat(Guild.isRankName("ab")).isFalse();
        assertThat(Guild.isRankName("a".repeat(21))).isFalse();
        assertThat(Guild.isRankName("Rang 2")).isFalse();
    }

    @Test
    void aGuildNeedsEnoughMembersUnlessItsSizeIsWaived() {
        assertThat(FOUNDED.isValidWith(10, 10)).isTrue();
        assertThat(FOUNDED.isValidWith(9, 10)).isFalse();
        assertThat(FOUNDED.withSizeWaived(true).isValidWith(1, 10)).isTrue();
    }

    @Test
    void eachLevelAfterTheFirstGivesFivePointsLessTheOnesSpent() {
        assertThat(FOUNDED.boostPointsAt(1)).isZero();
        assertThat(FOUNDED.boostPointsAt(3)).isEqualTo(10);
        assertThat(FOUNDED.withBoosts(ONE_SPELL).boostPointsAt(3)).isEqualTo(5);
        assertThat(FOUNDED.withBoosts(ONE_SPELL).boostPointsAt(1)).isZero();
    }

    @Test
    void changingOnePartKeepsAllTheOthers() {
        GuildName renamed = new GuildName("Les Tofus");

        assertThat(FULL).isEqualTo(new Guild(ID, NAME, EMBLEM, 500, ONE_SPELL, NOTE, INFORMATION,
                Map.of(2, "Bras droit"), true));
        assertThat(FULL.withName(renamed)).isEqualTo(new Guild(ID, renamed, EMBLEM, 500, ONE_SPELL, NOTE,
                INFORMATION, Map.of(2, "Bras droit"), true));
        assertThat(FULL.withExperience(600).withExperience(500)).isEqualTo(FULL);
        assertThat(FULL.withBoosts(GuildBoosts.NONE).withBoosts(ONE_SPELL)).isEqualTo(FULL);
        assertThat(FULL.withNote(GuildText.EMPTY).withNote(NOTE)).isEqualTo(FULL);
        assertThat(FULL.withInformation(GuildText.EMPTY).withInformation(INFORMATION)).isEqualTo(FULL);
        assertThat(FULL.withSizeWaived(false).withSizeWaived(true)).isEqualTo(FULL);
        assertThat(FULL.withRankNames(Map.of())).isEqualTo(FULL);
    }

    @Test
    void anEmptyRankNameGivesTheRankItsOrdinaryNameBack() {
        Guild renamed = FULL.withRankNames(Map.of(2, "", 3, "Trésorier"));

        assertThat(renamed.rankNames()).isEqualTo(Map.of(3, "Trésorier"));
        assertThat(renamed.withRankNames(Map.of(3, "Garde")).rankNames()).isEqualTo(Map.of(3, "Garde"));
    }
}
