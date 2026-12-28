package fr.emu129.network.login;

import java.util.HashSet;
import java.util.Set;

import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.domain.account.AccountId;

/** Un serveur de jeu réduit à ce que le serveur de connexion en voit. */
final class FakeGameServerLink implements GameServerLink {

    private final Set<AccountId> playing = new HashSet<>();

    void enter(AccountId accountId) {
        playing.add(accountId);
    }

    boolean isPlaying(AccountId accountId) {
        return playing.contains(accountId);
    }

    @Override
    public int port() {
        return 5555;
    }

    @Override
    public int countCharacters(AccountId accountId) {
        return 2;
    }

    @Override
    public boolean disconnect(AccountId accountId) {
        return playing.remove(accountId);
    }
}
