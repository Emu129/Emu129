package fr.emu129.application.port.in.account.ogrine;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineWheel;

/** La roue du site : un tour par compte et par jour. */
public interface OgrineWheelUseCase {

    List<OgrineWheel.Prize> prizes();

    /** @return quand le compte pourra rejouer ; vide s'il lui reste son tour du jour */
    Optional<Instant> nextSpinOf(AccountId accountId);

    WheelSpin spin(AccountId accountId);
}
