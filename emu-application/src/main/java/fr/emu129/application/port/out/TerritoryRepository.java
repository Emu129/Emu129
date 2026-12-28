package fr.emu129.application.port.out;

import fr.emu129.domain.conquest.Territories;

/** Les zones à conquérir, dans la base monde. */
public interface TerritoryRepository {

    Territories load();
}
