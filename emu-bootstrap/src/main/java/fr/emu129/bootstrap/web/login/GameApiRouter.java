package fr.emu129.bootstrap.web.login;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import fr.emu129.bootstrap.config.AnnouncedServer;
import fr.emu129.bootstrap.config.AnnouncedServers;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.bootstrap.config.GameAddress;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Le site n'a qu'une adresse, celle du serveur de connexion. Ce qui relève du jeu (personnages, guildes,
 * encyclopédie, classements) part vers le serveur de jeu : celui de ce processus, ou un autre par {@link GameApiRelay}.
 * {@code /api/servers/{id}/…} nomme le serveur de jeu ; sans ce préfixe, c'est le premier.
 */
@Component
class GameApiRouter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(GameApiRouter.class);
    private static final String ADMINISTRATION = "admin/";
    private static final Pattern GAME_PATH = Pattern.compile(
            "/api/(?:servers/(\\d{1,9})/)?((?:admin/characters|admin/guilds|encyclopedia|ladder)(?:/.*)?)");

    private final CurrentAccount currentAccount;
    private final int firstServer;
    /** Vide : le seul serveur de jeu est dans ce processus. */
    private final Map<Integer, GameApiRelay> relays;

    GameApiRouter(CurrentAccount currentAccount, AnnouncedServers announced, EmuProperties properties) {
        this.currentAccount = currentAccount;
        this.firstServer = announced.servers().getFirst().id();
        this.relays = relays(announced.servers(), properties.login().gameAddresses(),
                properties.network().linkSecret());
    }

    /** @param addresses adresse de chaque serveur, dans le même ordre ; leur nombre est vérifié au démarrage */
    private static Map<Integer, GameApiRelay> relays(List<AnnouncedServer> servers, List<GameAddress> addresses,
                                                     String secret) {
        Map<Integer, GameApiRelay> relays = new LinkedHashMap<>();
        for (int index = 0; index < Math.min(servers.size(), addresses.size()); index++) {
            relays.put(servers.get(index).id(), new GameApiRelay(addresses.get(index), secret));
        }
        return relays;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Matcher path = GAME_PATH.matcher(request.getRequestURI());
        if (!path.matches()) {
            chain.doFilter(request, response);
            return;
        }
        int server = path.group(1) == null ? firstServer : Integer.parseInt(path.group(1));
        if (relays.containsKey(server)) {
            relay(relays.get(server), request, response, path.group(2));
        } else if (!relays.isEmpty() || server != firstServer) {
            refuse(response, HttpStatus.NOT_FOUND, "unknown_server");
        } else if (path.group(1) != null) {
            request.getRequestDispatcher("/api/" + path.group(2)).forward(request, response);
        } else {
            chain.doFilter(request, response);
        }
    }

    private void relay(GameApiRelay gameServer, HttpServletRequest request, HttpServletResponse response,
                       String resource) throws IOException {
        Optional<AccountId> gameMaster = Optional.empty();
        if (resource.startsWith(ADMINISTRATION)) {
            Optional<Account> account = currentAccount.resolve(request);
            if (account.isEmpty()) {
                refuse(response, HttpStatus.UNAUTHORIZED, "not_logged_in");
                return;
            }
            if (!account.get().isGameMaster()) {
                refuse(response, HttpStatus.FORBIDDEN, "not_game_master");
                return;
            }
            gameMaster = account.map(Account::id);
        }
        try {
            gameServer.forward(request, response, "/api/" + resource, gameMaster);
        } catch (IllegalArgumentException malformed) {
            refuse(response, HttpStatus.BAD_REQUEST, "invalid_request");
        } catch (IOException unreachable) {
            LOGGER.warn("Game server did not answer {}: {}", request.getRequestURI(), unreachable.toString());
            refuse(response, HttpStatus.SERVICE_UNAVAILABLE, "game_server_offline");
        }
    }

    private static void refuse(HttpServletResponse response, HttpStatus status, String code) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"" + code + "\"}");
    }
}
