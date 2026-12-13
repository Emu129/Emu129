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

    List<OnlinePlayer> playersOn(int mapId);
}
