package fr.emu129.application.service.community;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class CountPlayersServiceTest {

    private final InMemoryPresence presence = new InMemoryPresence();
    private final CountPlayersService count = new CountPlayersService(presence, () -> false);

    @Test
    void countsThePlayersInGameWithoutTheGameMasters() {
        assertThat(count.players()).isZero();
        enter(1, false);
        enter(2, false);
        enter(3, true);
        assertThat(count.players()).isEqualTo(2);
        presence.remove(new CharacterId(1));
        assertThat(count.players()).isEqualTo(1);
    }

    @Test
    void botsCountOnlyIfTheAdministratorWantsThem() {
        enter(1, false);
        enter(CharacterId.FIRST_BOT, false);
        assertThat(count.players()).isEqualTo(1);
        assertThat(new CountPlayersService(presence, () -> true).players()).isEqualTo(2);
    }

    private void enter(long id, boolean gameMaster) {
        presence.place(new OnlinePlayer(new CharacterDraft(new AccountId(id), new CharacterName("Joueur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311)).withId(new CharacterId(id)), Orientation.DEFAULT, message -> { },
                gameMaster));
    }
}
