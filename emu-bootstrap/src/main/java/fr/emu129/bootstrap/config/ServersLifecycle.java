package fr.emu129.bootstrap.config;

import org.springframework.context.SmartLifecycle;

/**
 * Démarre les serveurs une fois tout le reste prêt (base migrée, plugins installés) :
 * le jeu d'abord, puis la connexion qui y envoie les joueurs. Arrêt dans l'ordre inverse.
 */
public final class ServersLifecycle implements SmartLifecycle {

    private final NetworkConfiguration.LoginServer loginServer;
    private final NetworkConfiguration.GameServer gameServer;

    ServersLifecycle(NetworkConfiguration.LoginServer loginServer, NetworkConfiguration.GameServer gameServer) {
        this.loginServer = loginServer;
        this.gameServer = gameServer;
    }

    @Override
    public void start() {
        gameServer.server().start();
        loginServer.server().start();
    }

    @Override
    public void stop() {
        loginServer.server().stop();
        gameServer.server().stop();
    }

    @Override
    public boolean isRunning() {
        return loginServer.server().isRunning() && gameServer.server().isRunning();
    }

    public int loginPort() {
        return loginServer.server().boundPort();
    }

    public int gamePort() {
        return gameServer.server().boundPort();
    }
}
