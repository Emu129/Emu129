package fr.emu129.bootstrap.config;

import java.util.List;

/** Les serveurs de jeu proposés au joueur, dans l'ordre de {@code emu.servers} ; un seul sans cette liste. */
public record AnnouncedServers(List<AnnouncedServer> servers) {
}
