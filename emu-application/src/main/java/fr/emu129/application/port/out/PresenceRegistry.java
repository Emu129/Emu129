package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;

/** Qui est en jeu, et sur quelle carte. Doit supporter des appels simultanés. */
public interface PresenceRegistry {

    /** Ajoute le joueur, ou remplace l'entrée existante du même personnage. */
    void place(OnlinePlayer player);

    Optional<OnlinePlayer> remove(CharacterId characterId);

    Optional<OnlinePlayer> find(CharacterId characterId);

    /** Les joueurs visibles sur la carte : ceux qui combattent n'y sont plus pour les autres. */
    List<OnlinePlayer> playersOn(int mapId);

    /** Tous les joueurs en jeu. */
    List<OnlinePlayer> all();

    /** Le joueur en jeu qui porte ce nom, sans tenir compte des majuscules. */
    default Optional<OnlinePlayer> findByName(String name) {
        return all().stream().filter(player -> player.character().name().value().equalsIgnoreCase(name)).findFirst();
    }
}
