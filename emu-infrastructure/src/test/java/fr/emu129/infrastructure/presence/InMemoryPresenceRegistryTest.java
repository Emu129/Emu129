package fr.emu129.infrastructure.presence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.Orientation;

class InMemoryPresenceRegistryTest {

    private static OnlinePlayer player(long id, String name, int mapId) {
        return new OnlinePlayer(new PlayerCharacter(new CharacterId(id), new AccountId(1), new CharacterName(name),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(mapId, 100)), Orientation.DEFAULT, notification -> { });
    }

    @Test
    void tracksPlayersPerMapInIdOrder() {
        InMemoryPresenceRegistry registry = new InMemoryPresenceRegistry();
        registry.place(player(3, "Troisieme", 10));
        registry.place(player(1, "Premier", 10));
        registry.place(player(2, "Second", 20));

        assertThat(registry.playersOn(10)).extracting(p -> p.character().id().value()).containsExactly(1L, 3L);
        assertThat(registry.remove(new CharacterId(1))).isPresent();
        assertThat(registry.find(new CharacterId(1))).isEmpty();
        assertThat(registry.playersOn(10)).hasSize(1);
    }
}
