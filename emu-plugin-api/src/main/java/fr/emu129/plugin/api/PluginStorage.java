package fr.emu129.plugin.api;

import java.util.Map;

import fr.emu129.domain.character.CharacterId;

/**
 * Ce qu'un plugin retient de chaque personnage, dans la sauvegarde de ce serveur. Chaque plugin a ses propres données, qui
 * disparaissent avec le personnage. Un nom a 60 caractères au plus, une valeur 200.
 */
public interface PluginStorage {

    /** Tout ce que le plugin a retenu de ce personnage, d'après le nom. */
    Map<String, String> of(CharacterId character);

    void put(CharacterId character, String name, String value);

    void remove(CharacterId character, String name);
}
