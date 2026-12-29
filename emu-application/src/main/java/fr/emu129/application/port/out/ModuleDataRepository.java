package fr.emu129.application.port.out;

import java.util.Map;

import fr.emu129.domain.character.CharacterId;

/** Ce que les modules de gameplay retiennent de chaque personnage : des valeurs que seul leur module comprend. */
public interface ModuleDataRepository {

    /** Les valeurs de ce module pour ce personnage, d'après leur nom. */
    Map<String, String> find(CharacterId owner, String module);

    /** Remplace la valeur de ce nom, ou l'ajoute. */
    void save(CharacterId owner, String module, String name, String value);

    void delete(CharacterId owner, String module, String name);
}
