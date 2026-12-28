package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.item.Incarnation;

/** Les armes qui transforment leur porteur, dans les données du monde. */
public interface IncarnationRepository {

    List<Incarnation> findAll();
}
