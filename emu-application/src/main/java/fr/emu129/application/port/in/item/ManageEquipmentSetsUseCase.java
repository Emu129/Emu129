package fr.emu129.application.port.in.item;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSet;

/** « Équipement rapide » : le joueur enregistre ce qu'il porte sous un nom, puis le rééquipe d'un coup. */
public interface ManageEquipmentSetsUseCase {

    /** Ses ensembles, par numéro croissant. */
    List<EquipmentSet> sets(CharacterId characterId);

    /**
     * Donne ce nom et cette icône à l'ensemble ; s'il n'existe pas encore, le crée avec ce que le personnage porte.
     *
     * @return faux si le numéro, l'icône ou le nom ne va pas
     */
    boolean edit(CharacterId characterId, int number, int icon, String name);

    /**
     * Remplace le contenu de l'ensemble par ce que le personnage porte.
     *
     * @return faux si cet ensemble n'existe pas
     */
    boolean saveWorn(CharacterId characterId, int number);

    void delete(CharacterId characterId, int number);

    /** Fait porter au personnage cet ensemble, et rien d'autre. */
    Result equip(CharacterId characterId, int number);

    /** Issue de « Tout équiper ». */
    sealed interface Result {

        /** @param missingTemplates modèles des objets qu'il n'a plus ou ne peut pas porter */
        record Equipped(List<Integer> missingTemplates) implements Result {
            public Equipped {
                missingTemplates = List.copyOf(missingTemplates);
            }
        }

        record Refused(Reason reason) implements Result {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }

        enum Reason {
            NOT_IN_GAME,
            FIGHTING,
            UNKNOWN_SET
        }
    }
}
