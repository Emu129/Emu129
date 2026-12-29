package fr.emu129.plugin.api;

import java.util.Map;

import fr.emu129.domain.character.CharacterId;

/**
 * Ce qu'un plugin retient de chaque personnage et du serveur entier, dans la sauvegarde de ce serveur. Chaque plugin a ses
 * propres données ; celles d'un personnage disparaissent avec lui. Un nom a 60 caractères au plus, une valeur 200.
 */
public interface PluginStorage {

    /** Tout ce que le plugin a retenu de ce personnage, d'après le nom. */
    Map<String, String> of(CharacterId character);

    void put(CharacterId character, String name, String value);

    void remove(CharacterId character, String name);

    /** Tout ce que le plugin a retenu pour le serveur entier, d'après le nom. */
    Map<String, String> shared();

    /** Retient une valeur pour le serveur entier. */
    void share(String name, String value);
}
