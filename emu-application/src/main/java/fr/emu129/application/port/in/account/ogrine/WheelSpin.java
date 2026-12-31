package fr.emu129.application.port.in.account.ogrine;

import java.time.Instant;

import fr.emu129.domain.account.ogrine.OgrineWheel;

/** Issue d'un tour de roue. */
public sealed interface WheelSpin {

    /** @param nextSpinAt quand le compte pourra rejouer */
    record Won(OgrineWheel.Prize prize, long balance, Instant nextSpinAt) implements WheelSpin {
    }

    record AlreadySpun(Instant nextSpinAt) implements WheelSpin {
    }
}
