package fr.emu129.application.port.in.world;

import fr.emu129.domain.character.CharacterId;

/** Lire les panneaux et les avis de recherche du décor. */
public interface ReadDocumentUseCase {

    /**
     * Ouvre le document posé sur cette cellule, si le personnage en est assez près.
     *
     * @return faux s'il n'y a rien à y lire, ou de trop loin
     */
    boolean read(CharacterId characterId, int cellId);

    /**
     * Commence la quête que propose un avis de recherche placardé près du personnage.
     *
     * @return faux si aucun avis proche ne la propose, ou s'il l'a déjà commencée
     */
    boolean acceptQuest(CharacterId characterId, int questId);
}
