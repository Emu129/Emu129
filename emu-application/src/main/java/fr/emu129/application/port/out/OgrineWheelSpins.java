package fr.emu129.application.port.out;

import java.time.LocalDate;

import fr.emu129.domain.account.AccountId;

/** Les tours de roue de chaque compte, un par jour au plus. */
public interface OgrineWheelSpins {

    boolean hasSpun(AccountId accountId, LocalDate day);

    /** @return faux si le compte a déjà joué ce jour-là : rien n'est gardé */
    boolean claim(AccountId accountId, LocalDate day, long ogrines);
}
