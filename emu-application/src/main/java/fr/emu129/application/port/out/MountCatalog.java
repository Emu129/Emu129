package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.MountCrossings;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;

/** Races de dragodindes, enclos et table d'expérience des montures, dans la base monde. */
public interface MountCatalog {

    Optional<MountModel> findModel(int modelId);

    /** La race dont ce modèle d'objet est le certificat. */
    Optional<MountModel> findModelByCertificate(int templateId);

    /** L'enclos de cette carte. */
    Optional<MountPark> findPark(int mapId);

    /** L'objet d'élevage de ce modèle ; vide si ce n'en est pas un. */
    Optional<BreedingItem> findBreedingItem(int templateId);

    /** Ce qui naît du croisement des races. */
    MountCrossings crossings();

    /** Expérience minimale de chaque niveau de dragodinde, de 1 à 100. */
    ExperienceTable experience();
}
