package fr.emu129.application.port.in.account.ogrine;

import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/** Un maître du jeu donne ou retire des ogrines à un compte. */
public interface AdministerOgrinesUseCase {

    /** Ogrines données ou retirées d'un coup, au plus. */
    long MAX_AMOUNT = 1_000_000;

    /** @return vide si le compte n'existe pas */
    Optional<OgrineAccount> inspect(AccountId target);

    /**
     * @param gameMaster gardé dans l'historique ; l'appelant a vérifié ses droits
     * @param amount     négatif pour en retirer
     * @param motive     montré au joueur
     */
    OgrineAdjustment adjust(AccountId gameMaster, AccountId target, long amount, String motive);
}
