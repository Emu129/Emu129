package fr.emu129.bootstrap.config;

import fr.emu129.network.transport.TcpServer;

/** Le serveur TCP de connexion, distingué de celui du jeu pour l'injection. */
public record LoginServer(TcpServer server) {
}
