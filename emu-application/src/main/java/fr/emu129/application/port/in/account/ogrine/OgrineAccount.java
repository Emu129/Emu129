package fr.emu129.application.port.in.account.ogrine;

import java.util.List;

import fr.emu129.domain.account.ogrine.OgrineMovement;

/** @param movements les derniers mouvements, le plus récent d'abord */
public record OgrineAccount(long balance, List<OgrineMovement> movements) {

    public OgrineAccount {
        movements = List.copyOf(movements);
    }
}
