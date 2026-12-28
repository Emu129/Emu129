package fr.emu129.bootstrap.config.login;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.bootstrap.config.AnnouncedServer;
import fr.emu129.bootstrap.config.GameAddress;
import fr.emu129.infrastructure.link.RemoteGameServerLink;

/** Les liens vers les serveurs de jeu des autres processus, par identifiant annoncé au client. */
record RemoteGameServers(Map<Integer, GameServerLink> links, List<RemoteGameServerLink> open) implements AutoCloseable {

    /** @param addresses adresse de chaque serveur annoncé, dans le même ordre ; aucun : le jeu est dans ce processus */
    static RemoteGameServers connect(List<AnnouncedServer> servers, List<GameAddress> addresses, String secret, Clock clock,
                                     boolean separate) {
        if (addresses.isEmpty() && separate) {
            throw new IllegalStateException("emu.login.game-addresses is empty: where are the game servers?");
        }
        if (!addresses.isEmpty() && addresses.size() != servers.size()) {
            throw new IllegalStateException("emu.login.game-addresses has " + addresses.size() + " addresses for "
                    + servers.size() + " game servers");
        }
        Map<Integer, GameServerLink> links = new LinkedHashMap<>();
        List<RemoteGameServerLink> open = addresses.stream()
                .map(address -> new RemoteGameServerLink(address.host(), address.linkPort(), secret, clock))
                .toList();
        for (int index = 0; index < open.size(); index++) {
            links.put(servers.get(index).id(), open.get(index));
        }
        return new RemoteGameServers(links, open);
    }

    @Override
    public void close() {
        open.forEach(RemoteGameServerLink::close);
    }
}
