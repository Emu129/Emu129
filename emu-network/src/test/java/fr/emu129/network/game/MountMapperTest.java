package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.protocol.outgoing.MountResponse;

class MountMapperTest {

    private static final Mount FULGUR = new Mount(new MountId(7), new CharacterId(1),
            new MountModel(3, "Dragodinde Ebène", 7808, List.of(new ItemEffect(125, 1, 50))), "Fulgur", Gender.FEMALE,
            50, 600, MountPlace.EQUIPPED, OptionalInt.empty(), false);

    @Test
    void aChameleonMountShowsItsAbilityOnItsSheet() {
        String ordinary = new MountResponse.Equipped(MountMapper.toView(new MountSheet(FULGUR, 500, 700))).encode();
        String chameleon = new MountResponse.Equipped(
                MountMapper.toView(new MountSheet(FULGUR.withAbility(MountAbility.CHAMELEON, true), 500, 700))).encode();

        assertThat(ordinary).startsWith("Re+7:3:,,,,,,,,,,,,,::Fulgur:");
        assertThat(chameleon).startsWith("Re+7:3:,,,,,,,,,,,,,:9:Fulgur:");
    }
}
