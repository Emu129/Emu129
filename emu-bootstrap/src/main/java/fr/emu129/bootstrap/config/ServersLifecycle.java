package fr.emu129.bootstrap.config;

import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import fr.emu129.network.transport.TcpServer;

/**
 * Démarre les serveurs de ce processus une fois tout le reste prêt (base migrée, plugins installés) :
 * le jeu d'abord, puis la connexion qui y envoie les joueurs. Arrêt dans l'ordre inverse.
 */
@Component
public final class ServersLifecycle implements SmartLifecycle {

    private final Optional<LoginServer> loginServer;
    private final Optional<GameServer> gameServer;

    ServersLifecycle(Optional<LoginServer> loginServer, Optional<GameServer> gameServer) {
        this.loginServer = loginServer;
        this.gameServer = gameServer;
    }

    @Override
    public void start() {
        gameServer.ifPresent(game -> game.server().start());
        loginServer.ifPresent(login -> login.server().start());
    }

    @Override
    public void stop() {
        loginServer.ifPresent(login -> login.server().stop());
        gameServer.ifPresent(game -> game.server().stop());
    }

    @Override
    public boolean isRunning() {
        return Stream.concat(loginServer.map(LoginServer::server).stream(), gameServer.map(GameServer::server).stream())
                .allMatch(TcpServer::isRunning);
    }

    public int loginPort() {
        return loginServer.orElseThrow().server().boundPort();
    }

    public int gamePort() {
        return gameServer.orElseThrow().server().boundPort();
    }
}
