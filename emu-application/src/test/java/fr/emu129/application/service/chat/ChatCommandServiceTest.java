package fr.emu129.application.service.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.chat.ChatCommandService.Audience;
import fr.emu129.application.service.chat.ChatCommandService.ChatCommand;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.Orientation;

class ChatCommandServiceTest {

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final ChatCommandService commands = new ChatCommandService(presence);
    private final PlayerCharacter admin = enter("Gardien", true);
    private final PlayerCharacter player = enter("Joueur", false);

    private PlayerCharacter enter(String name, boolean gameMaster) {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100)));
        presence.place(new OnlinePlayer(character, Orientation.SOUTH_EAST, new RecordingConnection(), gameMaster));
        return character;
    }

    @Test
    void adminOpensTheConsoleForGameMastersOnly() {
        assertThat(commands.run(admin.id(), "  !Admin ").orElseThrow().lines())
                .containsExactly(Line.console("Console ouverte. Tape HELP pour la liste des commandes."));
        assertThat(commands.run(player.id(), "!admin")).as("stays a chat message").isEmpty();
    }

    @Test
    void ordinaryMessagesAndUnknownCommandsAreNotCommands() {
        assertThat(commands.run(player.id(), "Salut !")).isEmpty();
        assertThat(commands.run(player.id(), "!!!")).isEmpty();
        assertThat(commands.run(admin.id(), "!shop")).isEmpty();
    }

    @Test
    void helpListsOnlyTheCommandsTheSpeakerMayUse() {
        commands.register(new ChatCommand("SHOP", "!shop", "aller à la boutique", Audience.EVERYONE,
                (speaker, arguments) -> ChatCommandReply.of(Line.chat("En route."))));
        assertThat(commands.run(player.id(), "!help").orElseThrow().lines()).extracting(Line::text)
                .containsExactly("Commandes du tchat :", "!help : liste des commandes du tchat",
                        "!shop : aller à la boutique");
        assertThat(commands.run(admin.id(), "!commandes").orElseThrow().lines()).extracting(Line::text)
                .contains("!admin : ouvrir la console des maîtres du jeu");
        assertThat(commands.run(player.id(), "!SHOP vite").orElseThrow().lines())
                .containsExactly(Line.chat("En route."));
    }

    @Test
    void argumentsFollowTheName() {
        commands.register(new ChatCommand("ECHO", "!echo <mots>", "répéter", Audience.EVERYONE,
                (speaker, arguments) -> ChatCommandReply.of(Line.chat(String.join(",", arguments)))));
        assertThat(commands.run(player.id(), "!echo a  b").orElseThrow().lines()).extracting(Line::text)
                .isEqualTo(List.of("a,b"));
    }
}
