package fr.emu129.bootstrap.config;

import fr.emu129.network.transport.TcpServer;

/** Le serveur TCP du jeu, distingué de celui de connexion pour l'injection. */
public record GameServer(TcpServer server) {
}
