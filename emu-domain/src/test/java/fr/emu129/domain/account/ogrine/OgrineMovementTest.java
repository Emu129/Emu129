package fr.emu129.domain.account.ogrine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class OgrineMovementTest {

    @Test
    void aMovementHasAnAmountAndAShortDetail() {
        String longest = "x".repeat(OgrineMovement.MAX_DETAIL_LENGTH);
        assertThat(new OgrineMovement(Instant.EPOCH, -1, OgrineReason.VIP, longest).detail()).isEqualTo(longest);

        assertThatThrownBy(() -> new OgrineMovement(Instant.EPOCH, 0, OgrineReason.VIP, ""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OgrineMovement(Instant.EPOCH, 1, OgrineReason.VIP, longest + "x"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aPlanIsFoundByItsId() {
        assertThat(VipPlan.of("half-year")).contains(VipPlan.HALF_YEAR);
        assertThat(VipPlan.of("HALF_YEAR")).isEmpty();
        assertThat(VipPlan.HALF_YEAR.duration()).isEqualTo(Duration.ofDays(180));
        assertThat(VipPlan.WEEK.label()).isEqualTo("1 semaine");
    }
}
