package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSet;

/** Les ensembles d'« Équipement rapide » de chaque personnage. */
public interface EquipmentSetRepository {

    /** Ses ensembles, par numéro croissant. */
    List<EquipmentSet> load(CharacterId owner);

    /** Enregistre l'ensemble à son numéro, à la place de celui qui s'y trouvait. */
    void save(CharacterId owner, EquipmentSet set);

    void delete(CharacterId owner, int number);
}
