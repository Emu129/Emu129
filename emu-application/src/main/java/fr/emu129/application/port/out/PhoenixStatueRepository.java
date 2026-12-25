package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.world.PhoenixStatue;

/** Statues de phénix de la base monde. */
public interface PhoenixStatueRepository {

    List<PhoenixStatue> findAll();
}
