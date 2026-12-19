package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Title;

/** Les titres que possède chaque personnage, et celui qu'il porte. */
public interface TitleRepository {

    /** Ses titres, par numéro croissant. */
    List<Title> owned(CharacterId characterId);

    /** Le titre qu'il porte ; vide s'il n'en porte aucun. */
    Optional<Title> worn(CharacterId characterId);

    /** Lui donne ce titre (ou change son paramètre s'il l'a déjà) et le lui fait porter. */
    void grantAndWear(CharacterId characterId, Title title);

    /** Lui fait porter un titre qu'il possède déjà, ou plus aucun si vide. */
    void wear(CharacterId characterId, Optional<Integer> titleId);

    /** @return faux s'il ne l'avait pas */
    boolean revoke(CharacterId characterId, int titleId);
}
