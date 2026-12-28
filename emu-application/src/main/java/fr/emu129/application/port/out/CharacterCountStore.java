package fr.emu129.application.port.out;

import java.util.Map;

import fr.emu129.domain.account.AccountId;

/**
 * Combien de personnages chaque compte a sur chaque serveur de jeu, dans la base commune des comptes. Le serveur de
 * jeu l'écrit, celui de connexion le lit, même quand le premier est éteint.
 */
public interface CharacterCountStore {

    /** Par identifiant de serveur ; un serveur où le compte n'a personne est absent. */
    Map<Integer, Integer> findByAccount(AccountId accountId);

    void update(int serverId, AccountId accountId, int characters);

    /** Remplace tout ce qui est enregistré pour ce serveur. */
    void replaceAll(int serverId, Map<AccountId, Integer> characters);
}
