package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.item.ItemTemplate;

/** Modèles d'objets de la base monde. */
public interface ItemTemplateRepository {

    Optional<ItemTemplate> findById(int id);

    /** Étal d'un PNJ marchand, dans l'ordre ; vide si ce PNJ ne vend rien. */
    List<ItemTemplate> findSoldBy(int npcTemplateId);
}
