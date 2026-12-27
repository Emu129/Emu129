package fr.emu129.domain.guild;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.ExperienceTable;

class GuildTest {

    private static final GuildMember LEADER = GuildMember.leader(new CharacterId(1));
    private static final GuildMember MEMBER = GuildMember.newcomer(new CharacterId(2));

    private static GuildMember memberWith(int rights) {
        return new GuildMember(new CharacterId(3), 5, GuildRights.granted(rights), 0, 0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Les Bouftous", "Aux-Armes", "Abc", "A la Une", "Les Tofus-Fous-Du-Coin"})
    void acceptsTheNamesOfTheClient(String name) {
        assertThat(GuildName.parse(name)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ab", "les Bouftous", "LEs", "L-es", "Lés Bouftous", "Trst", "Aaaaa", "Aa-Bb-Cc-Dd-Ee",
            "Bouftous|Royaux", "Bouftous ", "Bouftou1", "Une guilde au nom vraiment bien long"})
    void refusesOtherNames(String name) {
        assertThat(GuildName.parse(name)).isEmpty();
    }

    @Test
    void anEmblemOnlyUsesThePicturesOfTheClient() {
        assertThat(GuildEmblem.parse(17, 0xFFFFFF, 104, 0)).isPresent();
        assertThat(GuildEmblem.parse(18, 0, 1, 0)).isEmpty();
        assertThat(GuildEmblem.parse(1, 0, 105, 0)).isEmpty();
        assertThat(GuildEmblem.parse(1, -1, 1, 0)).isEmpty();
        assertThat(GuildEmblem.parse(1, 0, 1, 0x1000000)).isEmpty();
    }

    @Test
    void levelsAskTenTimesTheExperienceOfCharacters() {
        GuildLevels levels = new GuildLevels(ExperienceTable.of(Map.of(1, 0L, 2, 110L, 3, 650L)));

        assertThat(levels.levelFor(1099)).isEqualTo(1);
        assertThat(levels.levelFor(1100)).isEqualTo(2);
        assertThat(levels.floorOf(2)).isEqualTo(1100);
        assertThat(levels.ceilingOf(2)).isEqualTo(6500);
        assertThat(levels.ceilingOf(3)).isEqualTo(-1);
    }

    /** Le membre perd toute la part promise ; la guilde en reçoit au plus le dixième. */
    @ParameterizedTest
    @CsvSource({"10,1000", "20,800", "35,600", "41,400", "80,100"})
    void theGuildReceivesLessWhenLevelsAreFarApart(int memberLevel, long received) {
        assertThat(GuildExperienceShare.of(20_000, 50, memberLevel, 10))
                .isEqualTo(new GuildExperienceShare(10_000, received));
    }

    @Test
    void boostsCostPointsUpToTheirMaximum() {
        GuildBoosts boosts = GuildBoosts.NONE.improve(GuildCharacteristic.TAX_COLLECTORS, 10).orElseThrow()
                .improve(GuildCharacteristic.PODS, 1).orElseThrow()
                .improveSpell(451, 5).orElseThrow();

        assertThat(boosts.valueOf(GuildCharacteristic.TAX_COLLECTORS)).isEqualTo(1);
        assertThat(boosts.valueOf(GuildCharacteristic.PODS)).isEqualTo(1020);
        assertThat(boosts.levelOf(451)).isEqualTo(1);
        assertThat(boosts.spent()).isEqualTo(16);
        assertThat(boosts.improve(GuildCharacteristic.TAX_COLLECTORS, 9)).as("ten points each").isEmpty();
        assertThat(boosts.improveSpell(451, 4)).isEmpty();
        assertThat(boosts.improveSpell(450, 100)).as("not a tax collector spell").isEmpty();
        assertThat(new GuildBoosts(Map.of(GuildCharacteristic.WISDOM, 400), Map.of(451, 5))
                .improve(GuildCharacteristic.WISDOM, 100)).isEmpty();
        assertThat(new GuildBoosts(Map.of(), Map.of(451, 5)).improveSpell(451, 100)).isEmpty();
    }

    @Test
    void aGuildEarnsFivePointsPerLevel() {
        Guild guild = Guild.founded(new GuildId(1), new GuildName("Bouftous"), new GuildEmblem(1, 0, 1, 0));

        assertThat(guild.boostPointsAt(1)).isZero();
        assertThat(guild.boostPointsAt(3)).isEqualTo(10);
        assertThat(guild.withBoosts(GuildBoosts.NONE.improveSpell(451, 10).orElseThrow()).boostPointsAt(3)).isEqualTo(5);
        assertThat(Guild.maxMembersAt(1)).isEqualTo(41);
        assertThat(guild.isValidWith(9, 10)).isFalse();
        assertThat(guild.isValidWith(10, 10)).isTrue();
        assertThat(guild.isValidWith(1, 1)).as("a server may ask for less").isTrue();
        assertThat(guild.withSizeWaived(true).isValidWith(1, 10)).isTrue();
    }

    @Test
    void theLeaderChangesEveryoneButKeepsHisOwnRank() {
        GuildRights rights = GuildRights.granted(GuildRight.INVITE.bit());

        assertThat(MEMBER.changedBy(LEADER, 4, 30, rights)).isEqualTo(new GuildMember(MEMBER.id(), 4, rights, 30, 0));
        assertThat(LEADER.changedBy(LEADER, 4, 30, rights))
                .isEqualTo(new GuildMember(LEADER.id(), GuildMember.LEADER_RANK, GuildRights.LEADER, 30, 0));
        assertThat(MEMBER.changedBy(LEADER, 4, 91, rights).experiencePercent()).as("90 % at most").isZero();
    }

    @Test
    void aMemberOnlyChangesWhatHisRightsAllow() {
        GuildRights wanted = GuildRights.granted(GuildRight.INVITE.bit());

        assertThat(MEMBER.changedBy(memberWith(0), 4, 30, wanted)).isEqualTo(MEMBER);
        assertThat(MEMBER.changedBy(memberWith(GuildRight.MANAGE_RANKS.bit()), 4, 30, wanted))
                .isEqualTo(new GuildMember(MEMBER.id(), 4, GuildRights.NONE, 0, 0));
        assertThat(MEMBER.changedBy(memberWith(GuildRight.MANAGE_RANKS.bit()), GuildMember.LEADER_RANK, 0, wanted)
                .rank()).as("only the leader names another one").isEqualTo(GuildMember.TRIAL_RANK);
        assertThat(MEMBER.changedBy(memberWith(GuildRight.MANAGE_RIGHTS.bit()), 4, 30, wanted).rights())
                .isEqualTo(wanted);
        assertThat(MEMBER.changedBy(memberWith(GuildRight.MANAGE_ALL_EXPERIENCE.bit()), 0, 30, wanted)
                .experiencePercent()).isEqualTo(30);
        assertThat(LEADER.changedBy(memberWith(GuildRights.EVERYTHING.mask()), 4, 30, wanted)).isEqualTo(LEADER);

        GuildMember thrifty = memberWith(GuildRight.MANAGE_OWN_EXPERIENCE.bit());
        assertThat(thrifty.changedBy(thrifty, 5, 40, GuildRights.EVERYTHING))
                .isEqualTo(new GuildMember(thrifty.id(), 5, thrifty.rights(), 40, 0));
        assertThat(MEMBER.changedBy(thrifty, 0, 40, wanted)).isEqualTo(MEMBER);
    }

    @Test
    void grantedRightsNeverMakeALeader() {
        assertThat(GuildRights.granted(-1)).isEqualTo(GuildRights.EVERYTHING);
        assertThat(GuildRights.EVERYTHING.mask() & 29694).isEqualTo(29694);
        assertThat(GuildRights.LEADER.allows(GuildRight.EDIT_NOTE)).isTrue();
        assertThat(GuildRights.granted(1).allows(GuildRight.EDIT_NOTE)).isFalse();
    }

    @Test
    void textsKeepOnlyTheTagsTheClientAnnounces() {
        assertThat(GuildText.written("<b>Donjon</b>\r<a href=\"asfunction:x\">ici</a>\n<", 100, "Moi", Instant.EPOCH)
                .text()).isEqualTo("<b>Donjon</b>\rici");
        assertThat(GuildText.written("abcdef", 3, "Moi", Instant.EPOCH).text()).isEqualTo("abc");
    }

    @Test
    void rankNamesAreShortWords() {
        assertThat(Guild.isRankName("Tueur d'élite")).isTrue();
        assertThat(Guild.isRankName("Ab")).isFalse();
        assertThat(Guild.isRankName("Rang;1|x")).isFalse();
    }
}
