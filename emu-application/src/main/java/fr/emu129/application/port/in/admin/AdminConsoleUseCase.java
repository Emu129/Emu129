package fr.emu129.application.port.in.admin;

import fr.emu129.domain.character.CharacterId;

/** Console des maîtres du jeu : une ligne de commande tapée, une réponse affichée. */
public interface AdminConsoleUseCase {

    ConsoleReply execute(CharacterId gameMaster, String commandLine);

    /** Clic sur la carte du monde, dans le panneau des maîtres du jeu. */
    ConsoleReply teleportOnWorldMap(CharacterId gameMaster, int x, int y);

    /**
     * Ouverture de la console depuis le tchat (« !admin »), en secours quand la touche du client ne marche pas
     * (Linux, Mac, claviers sans ²). Le client ouvre la console dès qu'il reçoit une ligne de réponse.
     *
     * @return une réponse vide si le personnage n'est pas un maître du jeu en jeu : le message reste alors un
     *         message de tchat ordinaire
     */
    ConsoleReply openConsole(CharacterId gameMaster);
}
