package fr.emu129.application.port.out;

import java.util.Objects;

/**
 * Ce qu'il faut à un joueur pour entrer sur un serveur de jeu.
 *
 * @param port   port sur lequel ce serveur attend les joueurs
 * @param ticket à présenter en arrivant ; il ne vaut que sur ce serveur
 */
public record GameAdmission(int port, GameTicket ticket) {

    public GameAdmission {
        Objects.requireNonNull(ticket, "ticket");
    }
}
