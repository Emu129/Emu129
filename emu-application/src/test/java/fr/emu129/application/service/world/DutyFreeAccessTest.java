package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.service.character.SavePoints;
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
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** EMU129-407 : chaque serveur garde ou ferme le Duty Free. */
class DutyFreeAccessTest {

    private static final int ASTRUB = 7411;
    private static final int SHOP = 10117;
    private static final int KEPT = 10114;
    private static final int UNKNOWN = 1;
    private static final MapPosition STATUE = new MapPosition(10295, 300);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final DutyFreeAccess closed = new DutyFreeAccess(false, maps, map -> map == KEPT);

    DutyFreeAccessTest() {
        maps.saveAll(List.of(map(ASTRUB), map(SHOP), map(KEPT)));
        maps.place(ASTRUB, "Cité d'Astrub", "Astrub", "Continent Amaknien");
        maps.place(KEPT, "Zone Duty Free", "Duty Free", "Duty Free");
        maps.place(SHOP, "Zone Duty Free", "Duty Free", "Duty Free");
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479));
    }

    @Test
    void onlyTheMapsOfTheDutyFreeClose() {
        assertThat(closed.closes(SHOP)).isTrue();
        assertThat(closed.closes(KEPT)).as("kept open by a module").isFalse();
        assertThat(closed.closes(ASTRUB)).isFalse();
        assertThat(closed.closes(UNKNOWN)).isFalse();
        assertThat(new DutyFreeAccess(true, maps, map -> false).closes(SHOP)).isFalse();
    }

    @Test
    void savingInAClosedDutyFreeNoLongerCounts() {
        CharacterId player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Joueur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(0), STATUE)).id();
        SavePoints savePoints = new SavePoints(characters, breed -> STATUE, closed::closes);

        savePoints.save(player, new MapPosition(ASTRUB, 311));
        assertThat(savePoints.of(player)).isEqualTo(new MapPosition(ASTRUB, 311));

        savePoints.save(player, new MapPosition(SHOP, 239));
        assertThat(savePoints.of(player)).isEqualTo(STATUE);
    }
}
