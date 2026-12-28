package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.hunt.Hunt;

/** Contrats de traque, dans la sauvegarde : le dernier de chaque chasseur sur chaque cible. */
public interface HuntRepository {

    /** Les contrats de ce chasseur, du plus récent au plus ancien. */
    List<Hunt> findByHunter(CharacterId hunterId);

    /** Enregistre ce contrat ; il remplace le précédent du même chasseur sur la même cible. */
    void save(Hunt hunt);

    /** Oublie tous les contrats de ce chasseur. */
    void forget(CharacterId hunterId);
}
