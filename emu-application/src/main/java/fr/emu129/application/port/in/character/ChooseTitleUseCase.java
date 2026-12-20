package fr.emu129.application.port.in.character;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Title;

/**
 * La fenêtre Titres du client Dofus Retro : le joueur voit les titres qu'il possède et en porte un, ou aucun, sans
 * commande de maître du jeu.
 */
public interface ChooseTitleUseCase {

    /** Les titres qu'il possède. */
    List<Title> owned(CharacterId characterId);

    /** Celui qu'il porte ; vide s'il n'en porte aucun. */
    Optional<Title> worn(CharacterId characterId);

    /**
     * Porte un de ses titres, ou plus aucun si vide.
     *
     * @return faux s'il ne possède pas ce titre
     */
    boolean choose(CharacterId characterId, OptionalInt titleId);
}
