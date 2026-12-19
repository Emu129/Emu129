package fr.emu129.application.service.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTitleRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Titles;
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
import fr.emu129.domain.character.Title;
import fr.emu129.domain.character.TitleTemplate;
import fr.emu129.domain.world.Orientation;

class TitleChatCommandTest {

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryTitleRepository titleRepository = new InMemoryTitleRepository();
    private final Titles titles = new Titles(() -> List.of(new TitleTemplate(1, "Goule de %1", 0xFFFFFF, 0),
            new TitleTemplate(2, "Vampyre", 0xFFFFFF, 0)), titleRepository, characters, presence);
    private final ChatCommandService commands = new ChatCommandService(presence);
    private final PlayerCharacter player;

    TitleChatCommandTest() {
        commands.register(new TitleChatCommand(titles).command(), TitleChatCommand.aliases());
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Joueur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100)));
        presence.place(new OnlinePlayer(player, Orientation.SOUTH_EAST, new RecordingConnection(), false));
    }

    private List<Line> run(String text) {
        return commands.run(player.id(), text).map(ChatCommandReply::lines).orElseThrow();
    }

    @Test
    void listsOwnedTitlesAndWearsOne() {
        assertThat(run("!titre")).containsExactly(Line.chat("Tu n'as aucun titre."));
        titles.grant(player.id(), new Title(1, "Bou-Tal"));
        titles.grant(player.id(), new Title(2));

        assertThat(run("!titre")).containsExactly(
                Line.chat("Tes titres (!titre <numéro> pour en porter un, !titre off pour aucun) :"),
                Line.chat("1 : Goule de Bou-Tal"), Line.chat("2 : Vampyre (porté)"));

        assertThat(run("!title 1")).containsExactly(Line.chat("Tu portes le titre « Goule de Bou-Tal »."));
        assertThat(presence.find(player.id()).orElseThrow().title()).contains(new Title(1, "Bou-Tal"));

        assertThat(run("!titre off")).containsExactly(Line.chat("Tu ne portes plus de titre."));
        assertThat(presence.find(player.id()).orElseThrow().title()).isEmpty();
    }

    @Test
    void cannotWearATitleNotOwned() {
        assertThat(run("!titre 2")).containsExactly(
                Line.chat("Tu n'as pas le titre 2. Tape !titre pour tes titres."));
        assertThat(presence.find(player.id()).orElseThrow().title()).isEmpty();
    }

    @Test
    void helpListsTheCommandForEveryone() {
        assertThat(run("!help")).contains(Line.chat("!titre [numéro|off] : voir tes titres, en porter un ou plus aucun"));
    }
}
