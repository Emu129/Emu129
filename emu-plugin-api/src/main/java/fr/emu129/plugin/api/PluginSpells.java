package fr.emu129.plugin.api;

import java.util.List;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.spell.Spell;

/** Les sorts qu'un plugin apporte à ce serveur. */
public interface PluginSpells {

    /**
     * Ajoute un sort, que des monstres, des pièges ou des glyphes du plugin peuvent lancer.
     *
     * @throws IllegalArgumentException si un autre plugin a déjà pris son numéro
     */
    void add(Spell spell);

    /**
     * Ajoute ces sorts et les donne à une classe à la place des siens. Ils montent seuls avec le niveau du personnage,
     * d'après le niveau requis de chacun de leurs niveaux.
     *
     * @throws IllegalArgumentException si un autre plugin a déjà changé les sorts de cette classe
     */
    void replaceSpellsOf(Breed breed, List<Spell> spells);
}
