package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.npc.NpcBarter;

/** Modèles d'objets de la base monde. */
public interface ItemTemplateRepository {

    Optional<ItemTemplate> findById(int id);

    /** Modèles trouvés, par identifiant ; les inconnus sont absents. */
    default Map<Integer, ItemTemplate> findByIds(Collection<Integer> ids) {
        Map<Integer, ItemTemplate> found = new HashMap<>();
        ids.forEach(id -> findById(id).ifPresent(template -> found.put(id, template)));
        return found;
    }

    /** Étal d'un PNJ marchand, dans l'ordre ; vide si ce PNJ ne vend rien. */
    List<ItemTemplate> findSoldBy(int npcTemplateId);

    /** Trocs que propose un PNJ, dans l'ordre ; vide s'il n'échange rien. */
    List<NpcBarter> findBartersOf(int npcTemplateId);

    /** Panoplie par son numéro (celui du client). */
    Optional<ItemSet> findSet(int setId);

    /** Panoplies dont le nom contient ce texte, sans tenir compte des majuscules ni des accents. */
    List<ItemSet> findSetsNamed(String text);

    /** Panoplies dont fait partie ce modèle d'objet. */
    List<ItemSet> findSetsContaining(int templateId);

    /**
     * Ce que fait le modèle quand on l'utilise, en plus de ses effets : destination d'une potion de cité, sort
     * d'un parchemin, contenu d'un cadeau, fée d'artifice. Vide pour la plupart des objets.
     */
    List<UseAction> findUseActions(int templateId);

    /** Objet d'apparat : il s'utilise pour donner son apparence à l'objet porté au même emplacement. */
    boolean isCosmetic(int templateId);

    /** Le client propose de l'utiliser sur un autre joueur (« Cibler ») : pains, potions de soin, poissons… */
    boolean isTargetable(int templateId);
}
