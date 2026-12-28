package fr.emu129.bootstrap.config.login;

import java.security.SecureRandom;
import java.time.Clock;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import fr.emu129.application.port.in.account.AuthenticateAccountUseCase;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.LoginServer;
import fr.emu129.infrastructure.link.RemoteGameServerLink;
import fr.emu129.network.login.LoginConnections;
import fr.emu129.network.login.LoginSession;
import fr.emu129.network.login.LoginSettings;
import fr.emu129.network.login.LoginUseCases;
import fr.emu129.network.transport.TcpServer;

/** Le serveur de connexion : son port TCP et le chemin vers le serveur de jeu. */
@Configuration(proxyBeanMethods = false)
class LoginNetworkConfiguration {

    /** Le serveur de jeu où ce serveur de connexion envoie les joueurs, quand il tourne dans un autre processus. */
    @Bean
    @Primary
    @ConditionalOnExpression("${emu.login.game-link-port:0} > 0")
    RemoteGameServerLink remoteGameServerLink(EmuProperties properties, Clock clock) {
        return new RemoteGameServerLink(properties.login().gameLinkPort(), properties.network().linkSecret(), clock);
    }

    @Bean
    LoginConnections loginConnections(GameServerLink gameServer) {
        return new LoginConnections(gameServer);
    }

    @Bean
    LoginServer loginServer(EmuProperties properties, GameServerLink gameServer, LoginConnections loginConnections,
                            AuthenticateAccountUseCase authenticateAccount,
                            LoginTokenUseCase loginTokens) {
        EmuProperties.Login login = properties.login();
        LoginSettings settings = new LoginSettings(login.clientVersion(), login.serverId(), login.subscriptionMillis(),
                properties.network().publicAddress(), login.encryptedAddress());
        LoginUseCases useCases = new LoginUseCases(authenticateAccount, loginTokens);
        SecureRandom random = new SecureRandom();
        return new LoginServer(new TcpServer(properties.network().listener("login", login.port()),
                sink -> new LoginSession(sink, settings, useCases, gameServer, random, loginConnections)));
    }
}
