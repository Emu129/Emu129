package fr.emu129.application.service.mount;

import fr.emu129.domain.character.CharacterId;

/** Partage l'expérience de combat d'un vainqueur avec la dragodinde qu'il chevauche. */
@FunctionalInterface
public interface RiderExperience {

    /** Personne ne chevauche : chacun garde toute son expérience. */
    RiderExperience NONE = (characterId, riderLevel, won) -> won;

    /** @return l'expérience que garde le personnage */
    long keep(CharacterId characterId, int riderLevel, long won);
}
