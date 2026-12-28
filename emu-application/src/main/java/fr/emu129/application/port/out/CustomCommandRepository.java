package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.chat.CustomCommand;

/** Commandes du tchat réglées en base ; relues à chaque appel, pour qu'un changement s'applique sans redémarrer. */
public interface CustomCommandRepository {

    /** Toutes les commandes bien écrites, par nom. */
    List<CustomCommand> findAll();
}
