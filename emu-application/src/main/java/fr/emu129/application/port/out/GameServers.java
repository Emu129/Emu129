package fr.emu129.application.port.out;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.account.AccountId;

/** Les serveurs de jeu où un compte peut aller, par identifiant annoncé au client, dans l'ordre de la liste. */
public final class GameServers {

    private final Map<Integer, GameServerLink> links;

    public GameServers(Map<Integer, GameServerLink> links) {
        if (links.isEmpty()) {
            throw new IllegalArgumentException("At least one game server is required");
        }
        this.links = Collections.unmodifiableMap(new LinkedHashMap<>(links));
    }

    public static GameServers only(int id, GameServerLink link) {
        return new GameServers(Map.of(id, link));
    }

    public Map<Integer, GameServerLink> byId() {
        return links;
    }

    public Optional<GameServerLink> find(int id) {
        return Optional.ofNullable(links.get(id));
    }

    /** Personnages du compte sur tous les serveurs qui répondent. */
    public List<CharacterSummary> characters(AccountId accountId) {
        return links.values().stream().flatMap(link -> link.characters(accountId).stream()).toList();
    }

    /** Personnages du compte sur chaque serveur ; aucun sur celui qui ne répond pas. */
    public Map<Integer, List<CharacterSummary>> charactersByServer(AccountId accountId) {
        Map<Integer, List<CharacterSummary>> characters = new LinkedHashMap<>();
        links.forEach((id, link) -> characters.put(id, link.characters(accountId)));
        return characters;
    }

    /** Ferme la partie du compte sur chaque serveur, même sur ceux qui semblent hors ligne. */
    public void disconnect(AccountId accountId) {
        Objects.requireNonNull(accountId, "accountId");
        links.values().forEach(link -> link.disconnect(accountId));
    }

    /** Ferme la partie du compte où qu'elle soit. Renvoie {@code true} s'il en avait une. */
    public boolean disconnectWhereOnline(AccountId accountId) {
        // Pas de anyMatch, qui s'arrêterait au premier serveur.
        return links.values().stream().filter(GameServerLink::online)
                .filter(link -> link.disconnect(accountId)).count() > 0;
    }
}
