package fr.emu129.application.port.out;

import fr.emu129.domain.character.CharacterId;

/** Personnages qui ont déjà vu l'introduction du jeu. */
public interface IntroductionRepository {

    /** @return vrai la première fois, faux si ce personnage l'avait déjà vue */
    boolean markShown(CharacterId id);
}
