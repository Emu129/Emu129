package fr.emu129.application.service.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class ModeratorMessagesTest {

    private static final String USAGE = "Usage : /wa &lt;personnage&gt; &lt;message&gt;";

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final RecordingConnection inbox = new RecordingConnection();
    private final RecordingConnection sent = new RecordingConnection();
    private final ChatCommandService commands = new ChatCommandService(presence);
    private final PlayerCharacter moderator = enter("Gardien", sent, true);
    private final PlayerCharacter player = enter("Joueur", inbox, false);

    private PlayerCharacter enter(String name, RecordingConnection connection, boolean gameMaster) {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100)));
        presence.place(new OnlinePlayer(character, Orientation.SOUTH_EAST, connection, gameMaster));
        return character;
    }

    @BeforeEach
    void registerTheCommand() {
        commands.register(new ModeratorMessages(presence).command());
    }

    private List<String> say(PlayerCharacter speaker, String text) {
        return commands.run(speaker.id(), text).orElseThrow().lines().stream().map(Line::text).toList();
    }

    @Test
    void theNamedPlayerAndTheSenderSeeTheMessage() {
        assertThat(say(moderator, "!mp Joueur Viens me voir")).as("no turquoise line").isEmpty();

        assertThat(inbox.received()).containsExactly(
                new ChatNotification.ModeratorMessage("Gardien", new ChatText("Viens me voir")));
        assertThat(sent.received()).containsExactly(
                new ChatNotification.ModeratorMessageSent("Joueur", new ChatText("Viens me voir")));
    }

    @Test
    void theHelpNamesTheCommandOfTheClient() {
        assertThat(say(moderator, "!help")).contains("/wa &lt;personnage&gt; &lt;message&gt; : "
                + "écrire en rouge à un joueur, au nom de la modération");
    }

    @Test
    void aPlayerCannotWriteInTheNameOfTheModeration() {
        assertThat(commands.run(player.id(), "!mp Joueur Bonjour")).as("stays a chat message").isEmpty();
        assertThat(say(player, "!help")).noneMatch(line -> line.contains("/wa"));
        assertThat(inbox.received()).isEmpty();
    }

    @Test
    void aNameAndAReadableMessageAreNeeded() {
        assertThat(say(moderator, "!mp")).containsExactly(USAGE);
        assertThat(say(moderator, "!mp Joueur")).containsExactly(USAGE);
        assertThat(say(moderator, "!mp Joueur <>")).containsExactly(USAGE);
        assertThat(say(moderator, "!mp <b>Personne Bonjour")).containsExactly("bPersonne n'est pas en jeu.");
        assertThat(inbox.received()).isEmpty();
        assertThat(sent.received()).isEmpty();
    }
}
