package fr.emu129.server.game;

import fr.emu129.core.account.Account;
import fr.emu129.core.character.GameCharacter;
import fr.emu129.server.net.ClientSession;
import io.netty.channel.Channel;

/** Une connexion au serveur de jeu et ce qu'on sait du joueur. */
public class GameSession extends ClientSession {

    private Account account;
    private GameCharacter character;

    public GameSession(Channel channel) {
        super(channel, "jeu");
    }

    public Account account() { return account; }
    public void account(Account account) { this.account = account; }
    public boolean isAuthenticated() { return account != null; }

    public GameCharacter character() { return character; }
    public void character(GameCharacter character) { this.character = character; }
}
