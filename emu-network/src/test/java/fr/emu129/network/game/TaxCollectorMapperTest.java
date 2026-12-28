package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import fr.emu129.application.port.in.guild.TaxCollectorSheet;
import fr.emu129.application.port.out.GuildEvent;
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
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.protocol.outgoing.GuildResponse;

/** Ceux qui défendent ou attaquent un percepteur, et où il se trouve, tels que le client les lit. */
class TaxCollectorMapperTest {

    private static final PlayerCharacter CRA = new PlayerCharacter(new CharacterId(9), new AccountId(1),
            new CharacterName("Archer"), Breed.CRA, Gender.MALE, new Level(42), new Progress(0, 0, 0),
            Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311));
    private static final TaxCollectorId COLLECTOR = new TaxCollectorId(3);

    @Test
    void aDefenderIsShownWithHisLookAndHisPriority() {
        assertThat(TaxCollectorMapper.toDefender(COLLECTOR, new TaxCollectorSheet.Defender(CRA, true)))
                .isEqualTo(new GuildResponse.DefenderEnrolled(3, 9, "Archer", CRA.skin(), 42, -1, -1, -1, true));
        assertThat(TaxCollectorMapper.toDefender(COLLECTOR, new TaxCollectorSheet.Defender(CRA, false)))
                .isEqualTo(new GuildResponse.DefenderEnrolled(3, 9, "Archer", CRA.skin(), 42, -1, -1, -1, false));
    }

    @Test
    void anAttackerIsShownByNameAndLevel() {
        assertThat(TaxCollectorMapper.toAttacker(COLLECTOR, CRA))
                .isEqualTo(new GuildResponse.AttackerJoined(3, 9, "Archer", 42));
    }

    @Test
    void thePlaceOfACollectorCarriesItsEncodedName() {
        assertThat(TaxCollectorMapper.toPlace(new TaxCollectorName(37, 72), new GuildEvent.TaxCollectorPlace(7411, 4, -19)))
                .isEqualTo(new GuildResponse.TaxCollectorPlace("11,20", 7411, 4, -19));
    }

    @ParameterizedTest
    @EnumSource(GuildEvent.TaxCollectorAlert.Fate.class)
    void theFateOfACollectorKeepsItsName(GuildEvent.TaxCollectorAlert.Fate fate) {
        assertThat(TaxCollectorMapper.toFate(fate).name()).isEqualTo(fate.name());
    }
}
