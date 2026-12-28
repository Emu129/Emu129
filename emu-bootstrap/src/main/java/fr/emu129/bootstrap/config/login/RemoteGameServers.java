package fr.emu129.bootstrap.config.login;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.bootstrap.config.AnnouncedServer;
import fr.emu129.infrastructure.link.RemoteGameServerLink;

/** Les liens vers les serveurs de jeu des autres processus, par identifiant annoncé au client. */
record RemoteGameServers(Map<Integer, GameServerLink> links, List<RemoteGameServerLink> open) implements AutoCloseable {

    /** @param ports port du lien de chaque serveur annoncé, dans le même ordre ; aucun : le jeu est dans ce processus */
    static RemoteGameServers connect(List<AnnouncedServer> servers, List<Integer> ports, String secret, Clock clock) {
        if (!ports.isEmpty() && ports.size() != servers.size()) {
            throw new IllegalStateException("emu.login.game-link-ports has " + ports.size() + " ports for "
                    + servers.size() + " game servers");
        }
        Map<Integer, GameServerLink> links = new LinkedHashMap<>();
        List<RemoteGameServerLink> open = ports.stream()
                .map(port -> new RemoteGameServerLink(port, secret, clock)).toList();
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
