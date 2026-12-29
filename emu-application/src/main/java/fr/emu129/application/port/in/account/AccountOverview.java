package fr.emu129.application.port.in.account;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.domain.account.Account;

/**
 * Ce que le joueur voit de son compte sur le site.
 *
 * @param characters ses personnages par serveur de jeu, dans l'ordre de la liste des serveurs
 */
public record AccountOverview(Account account, Map<Integer, List<CharacterSummary>> characters) {

    public AccountOverview {
        Objects.requireNonNull(account, "account");
        characters = Collections.unmodifiableMap(new LinkedHashMap<>(characters));
    }
}
