package fr.emu129.network.login;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.application.port.out.GameAdmission;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.AccountId;

/** Un serveur de jeu réduit à ce que le serveur de connexion en voit. */
final class FakeGameServerLink implements GameServerLink {

    private final Set<AccountId> playing = new HashSet<>();
    private boolean online = true;
    private boolean empty;
    private int port = 5555;

    void enter(AccountId accountId) {
        playing.add(accountId);
    }

    boolean isPlaying(AccountId accountId) {
        return playing.contains(accountId);
    }

    void goOffline() {
        online = false;
    }

    void goOnline() {
        online = true;
    }

    void listenOn(int newPort) {
        port = newPort;
    }

    void withoutCharacters() {
        empty = true;
    }

    @Override
    public boolean online() {
        return online;
    }

    @Override
    public Optional<GameAdmission> admit(AccountId accountId) {
        return online ? Optional.of(new GameAdmission(port, new GameTicket("ticket"))) : Optional.empty();
    }

    @Override
    public List<CharacterSummary> characters(AccountId accountId) {
        return empty || !online ? List.of() : List.of(new CharacterSummary("Iop", 8, 12), new CharacterSummary("Cra-Cra", 9, 1));
    }

    @Override
    public boolean disconnect(AccountId accountId) {
        return playing.remove(accountId);
    }
}
