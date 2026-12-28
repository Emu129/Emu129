package fr.emu129.network.game;

import fr.emu129.protocol.incoming.GameRequest;

/** Répond aux demandes d'une fonctionnalité du jeu. */
interface RequestHandler {

    /** @return false si la demande ne concerne pas cette fonctionnalité */
    boolean handle(GameRequest request);
}
