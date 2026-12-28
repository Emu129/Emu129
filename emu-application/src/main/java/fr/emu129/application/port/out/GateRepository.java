package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.world.Gate;

/** Portes de la base monde qu'un levier ou des dalles ouvrent quelque temps. */
public interface GateRepository {

    List<Gate> findAll();
}
