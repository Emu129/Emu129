package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTitleRepository;
import fr.emu129.application.fake.RecordingConnection;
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
import fr.emu129.domain.character.Title;
import fr.emu129.domain.character.TitleTemplate;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class TitlesTest {

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryTitleRepository titleRepository = new InMemoryTitleRepository();
    private final Titles titles = new Titles(() -> List.of(new TitleTemplate(1, "Goule de %1", 0xFFFFFF, 0),
            new TitleTemplate(2, "Vampyre", 0xFFFFFF, 0)), titleRepository, characters, presence);
    private final PlayerCharacter player;

    TitlesTest() {
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Joueur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100)));
        presence.place(new OnlinePlayer(player, Orientation.SOUTH_EAST, new RecordingConnection(), false));
    }

    private Optional<Title> shownToOthers() {
        return presence.find(player.id()).orElseThrow().title();
    }

    @Test
    void wearsAnOwnedTitleThenNone() {
        titles.grant(player.id(), new Title(1, "Bou-Tal"));
        titles.grant(player.id(), new Title(2));
        assertThat(shownToOthers()).contains(new Title(2));

        assertThat(titles.choose(player.id(), OptionalInt.of(1))).isTrue();
        assertThat(titles.worn(player.id())).contains(new Title(1, "Bou-Tal"));
        assertThat(shownToOthers()).contains(new Title(1, "Bou-Tal"));

        assertThat(titles.choose(player.id(), OptionalInt.empty())).isTrue();
        assertThat(titles.worn(player.id())).isEmpty();
        assertThat(shownToOthers()).isEmpty();
        assertThat(titles.owned(player.id())).hasSize(2);
    }

    @Test
    void theVipTitleComesAndGoesWithTheSubscription() {
        AtomicBoolean vip = new AtomicBoolean(true);
        titles.reserveForVip(new Title(3), characterId -> vip.get());
        titles.grant(player.id(), new Title(2));
        assertThat(titles.owned(player.id())).containsExactly(new Title(2), new Title(3));

        assertThat(titles.choose(player.id(), OptionalInt.of(3))).isTrue();
        assertThat(titles.worn(player.id())).contains(new Title(3));
        assertThat(shownToOthers()).contains(new Title(3));
        assertThat(titles.owned(player.id())).as("only once").containsExactly(new Title(2), new Title(3));

        vip.set(false);
        assertThat(titles.owned(player.id())).containsExactly(new Title(2));
        assertThat(titles.worn(player.id())).isEmpty();
        assertThat(titles.shown(player.id())).isEmpty();
        assertThat(titles.choose(player.id(), OptionalInt.of(3))).isFalse();
    }

    @Test
    void cannotWearATitleNotOwned() {
        assertThat(titles.choose(player.id(), OptionalInt.of(2))).isFalse();
        assertThat(shownToOthers()).isEmpty();
    }
}
