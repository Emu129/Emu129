package fr.emu129.application.port.in.game;

import fr.emu129.domain.character.CharacterId;

/** Les demandes du client que le serveur ne connaît pas, mais qu'un module de gameplay a réservées. */
public interface ExtensionPacketUseCase {

    /** @return faux si aucun module n'attend cette demande, ou si le personnage n'est pas en jeu */
    boolean receive(CharacterId senderId, String packet);
}
