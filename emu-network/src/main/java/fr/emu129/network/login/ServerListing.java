package fr.emu129.network.login;

import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameServers;
import fr.emu129.protocol.outgoing.LoginResponse;
import fr.emu129.protocol.outgoing.ServerStatus;

/** La liste des serveurs de jeu telle que le client l'affiche, avec leur état de l'instant. */
final class ServerListing {

    private static final int COMPLETION = 110;

    private ServerListing() {
    }

    static LoginResponse.ServerList of(GameServers servers) {
        return new LoginResponse.ServerList(servers.byId().entrySet().stream()
                .map(server -> new ServerStatus(server.getKey(), stateOf(server.getValue()), COMPLETION, true))
                .toList());
    }

    private static ServerStatus.State stateOf(GameServerLink server) {
        return server.online() ? ServerStatus.State.ONLINE : ServerStatus.State.OFFLINE;
    }
}
