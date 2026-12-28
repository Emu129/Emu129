package fr.emu129.application.port.out;

import java.util.Optional;

import fr.emu129.domain.item.SoulVessel;

/** Objets qui se chargent de l'âme des monstres vaincus. */
public interface SoulVesselRepository {

    Optional<SoulVessel> findSoulVessel(int templateId);
}
