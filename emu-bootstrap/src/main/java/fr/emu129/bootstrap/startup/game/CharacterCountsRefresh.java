package fr.emu129.bootstrap.startup.game;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.application.service.character.CharacterCounts;

/** Avant l'ouverture du serveur de jeu : celui de connexion connaît les personnages de chaque compte. */
@Component
class CharacterCountsRefresh implements SmartInitializingSingleton {

    private final CharacterCounts counts;

    CharacterCountsRefresh(CharacterCounts counts) {
        this.counts = counts;
    }

    @Override
    public void afterSingletonsInstantiated() {
        counts.refreshAll();
    }
}
