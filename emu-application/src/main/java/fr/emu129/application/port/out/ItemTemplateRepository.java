package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.item.ItemTemplate;

/** Modèles d'objets de la base monde. */
public interface ItemTemplateRepository {

    Optional<ItemTemplate> findById(int id);

    /** Modèles dont le nom contient ce texte, sans tenir compte des majuscules, par identifiant croissant. */
    List<ItemTemplate> findByName(String fragment, int limit);
}
