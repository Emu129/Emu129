package fr.emu129.application.port.out;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Spellbook;

/** Sorts connus des personnages. */
public interface SpellbookRepository {

    Spellbook load(CharacterId owner);

    /** Remplace tous les sorts connus du personnage. */
    void save(CharacterId owner, Spellbook spellbook);
}
