package fr.emu129.domain.guild;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;

/** Un membre de guilde : les bornes de son rang et de sa part d'expérience, et la passation de pouvoir. */
class GuildMemberTest {

    private static final CharacterId ID = new CharacterId(7);
    private static final GuildMember LEADER = GuildMember.leader(new CharacterId(1));

    private static GuildMember member(int rank, int percent, long given) {
        return new GuildMember(ID, rank, GuildRights.NONE, percent, given);
    }

    @Test
    void ranksAndSharesStayWithinTheirBounds() {
        assertThat(member(GuildMember.TRIAL_RANK, 0, 0).rank()).isZero();
        assertThat(member(GuildMember.MAX_RANK, GuildMember.MAX_EXPERIENCE_PERCENT, 0).experiencePercent())
                .isEqualTo(90);
        assertThatThrownBy(() -> member(-1, 0, 0)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rank -1");
        assertThatThrownBy(() -> member(GuildMember.MAX_RANK + 1, 0, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> member(2, -1, 0)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("experience share");
        assertThatThrownBy(() -> member(2, GuildMember.MAX_EXPERIENCE_PERCENT + 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> member(2, 0, -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void onlyTheLeaderHasTheRightsOfTheLeader() {
        assertThatThrownBy(() -> new GuildMember(ID, GuildMember.LEADER_RANK, GuildRights.NONE, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GuildMember(ID, 2, GuildRights.LEADER, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(LEADER.isLeader()).isTrue();
        assertThat(LEADER.rights()).isEqualTo(GuildRights.LEADER);
        assertThat(GuildMember.newcomer(ID)).isEqualTo(member(GuildMember.TRIAL_RANK, 0, 0));
        assertThat(GuildMember.newcomer(ID).isLeader()).isFalse();
    }

    @Test
    void theLeadershipPassesAndKeepsTheExperienceGiven() {
        GuildMember veteran = new GuildMember(ID, 5, GuildRights.NONE, 20, 1500);

        GuildMember promoted = veteran.promoted();
        assertThat(promoted).isEqualTo(new GuildMember(ID, GuildMember.LEADER_RANK, GuildRights.LEADER, 20, 1500));
        assertThat(promoted.steppedDown())
                .isEqualTo(new GuildMember(ID, GuildMember.SECOND_RANK, GuildRights.EVERYTHING, 20, 1500));
    }

    @Test
    void theLeaderChangesAMemberWithinTheBounds() {
        GuildMember recruit = member(0, 0, 0);

        assertThat(recruit.changedBy(LEADER, GuildMember.MAX_RANK, GuildMember.MAX_EXPERIENCE_PERCENT,
                GuildRights.EVERYTHING)).isEqualTo(new GuildMember(ID, GuildMember.MAX_RANK, GuildRights.EVERYTHING,
                GuildMember.MAX_EXPERIENCE_PERCENT, 0));
        assertThat(member(5, 10, 0).changedBy(LEADER, GuildMember.TRIAL_RANK, 0, GuildRights.NONE))
                .isEqualTo(member(0, 0, 0));
        assertThat(member(5, 10, 0).changedBy(LEADER, GuildMember.MAX_RANK + 1, GuildMember.MAX_EXPERIENCE_PERCENT + 1,
                GuildRights.NONE)).as("out of bounds values are ignored").isEqualTo(member(5, 10, 0));
        assertThat(member(5, 10, 0).changedBy(LEADER, -1, -1, GuildRights.NONE)).isEqualTo(member(5, 10, 0));
        assertThat(member(5, 10, 0).changedBy(LEADER, GuildMember.LEADER_RANK, 10, GuildRights.NONE))
                .as("naming a leader is another matter").isEqualTo(member(5, 10, 0));
    }

    @Test
    void aMemberWithoutRightsChangesNothing() {
        GuildMember other = new GuildMember(new CharacterId(8), 3, GuildRights.NONE, 0, 0);

        assertThat(member(5, 10, 0).changedBy(other, 6, 50, GuildRights.EVERYTHING)).isEqualTo(member(5, 10, 0));
        assertThat(LEADER.changedBy(other, 6, 50, GuildRights.NONE)).isEqualTo(LEADER);
    }
}
