package fr.emu129.plugin.api;

import java.util.List;
import java.util.Map;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Spellbook;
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

    /**
     * En combat, seuls servent les sorts de ces premières cases de la barre. Ceux que le plugin donne à une classe n'en
     * sortent jamais ; un nouveau sort attend hors de la barre quand elle est pleine.
     */
    void limitFightsToBar(int cells);

    /** Les sorts de ce personnage et leur place dans sa barre. */
    Spellbook spellbookOf(CharacterId character);

    /**
     * Range ces sorts, et eux seuls, dans la barre du joueur, et lui montre le résultat.
     *
     * @param spellsByCell le sort de chaque case, numérotée à partir de 1
     * @return faux, sans rien changer, s'il est en combat, incarné ou hors du jeu
     */
    boolean arrangeBar(CharacterId character, Map<Integer, Integer> spellsByCell);
}
