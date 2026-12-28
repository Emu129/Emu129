package fr.emu129.application.port.out;

import fr.emu129.domain.prison.PenalCode;

/** Les prisons et les peines, dans les données du monde. */
public interface PrisonRepository {

    PenalCode load();
}
