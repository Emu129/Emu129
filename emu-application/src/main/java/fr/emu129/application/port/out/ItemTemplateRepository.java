package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemTemplate;

/** Modèles d'objets de la base monde. */
public interface ItemTemplateRepository {

    Optional<ItemTemplate> findById(int id);

    /** Étal d'un PNJ marchand, dans l'ordre ; vide si ce PNJ ne vend rien. */
    List<ItemTemplate> findSoldBy(int npcTemplateId);

    /** Panoplie par son numéro (celui du client). */
    Optional<ItemSet> findSet(int setId);

    /** Panoplies dont le nom contient ce texte, sans tenir compte des majuscules ni des accents. */
    List<ItemSet> findSetsNamed(String text);

    /** Panoplies dont fait partie ce modèle d'objet. */
    List<ItemSet> findSetsContaining(int templateId);
}
