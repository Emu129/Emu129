package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.TitleTemplate;

/** Les titres que le client sait afficher (fichier lang « titles »). */
public interface TitleCatalog {

    /** Tous les titres, par numéro croissant. */
    List<TitleTemplate> all();

    default Optional<TitleTemplate> find(int id) {
        return all().stream().filter(template -> template.id() == id).findFirst();
    }
}
